package com.wand.lighter.update

import com.wand.lighter.community.CommunityApi
import com.wand.lighter.community.KeyValueStore
import com.wand.lighter.community.LatestFetch

/** Hourly check (at most) for a newer app release, stored in the same key-value store as the catalog. */
class UpdateCheck(private val kv: KeyValueStore) {
    fun load(): AppRelease? = kv.getString(KEY_JSON)?.let { AppReleaseJson.parse(it) }

    fun isDue(nowMillis: Long): Boolean {
        val at = kv.getLong(KEY_FETCHED_AT) ?: return true
        // A fetch time in the future means the clock was set back since; refresh rather than wait.
        return nowMillis < at || nowMillis - at >= REFRESH_MS
    }

    /** True when the last check got an answer from the server (a release, no change, or none published). */
    fun checkedOk(): Boolean = kv.getLong(KEY_LAST_OK) == 1L

    /** Blocking (network); returns the stored release after applying the fetch result. */
    fun refresh(api: CommunityApi, nowMillis: Long): AppRelease? {
        when (val r = api.fetchLatest(kv.getString(KEY_ETAG))) {
            is LatestFetch.Updated -> {
                // A body that does not parse means no usable release: drop the old one too.
                val valid = AppReleaseJson.parse(r.body) != null
                kv.putString(KEY_JSON, if (valid) r.body else null)
                kv.putString(KEY_ETAG, if (valid) r.etag else null)
                kv.putLong(KEY_FETCHED_AT, nowMillis)
                kv.putLong(KEY_LAST_OK, 1)
            }
            LatestFetch.NotModified -> {
                kv.putLong(KEY_FETCHED_AT, nowMillis)
                kv.putLong(KEY_LAST_OK, 1)
            }
            LatestFetch.None -> {
                kv.putString(KEY_JSON, null)
                kv.putString(KEY_ETAG, null)
                kv.putLong(KEY_FETCHED_AT, nowMillis)
                kv.putLong(KEY_LAST_OK, 1)
            }
            LatestFetch.Failed -> kv.putLong(KEY_LAST_OK, 0)
        }
        return load()
    }

    fun offer(installedCode: Int): AppRelease? = load()?.takeIf { it.versionCode > installedCode }

    fun hiddenCode(): Int? = kv.getLong(KEY_HIDDEN_CODE)?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()

    fun hide(code: Int) = kv.putLong(KEY_HIDDEN_CODE, code.toLong())

    private companion object {
        const val KEY_JSON = "update_json"
        const val KEY_ETAG = "update_etag"
        const val KEY_FETCHED_AT = "update_fetched_at"
        const val KEY_LAST_OK = "update_last_ok"
        const val KEY_HIDDEN_CODE = "update_hidden_code"
        const val REFRESH_MS = 60 * 60 * 1000L
    }
}
