package com.wand.lighter.community

import com.wand.lighter.spells.SpellMetadata
import org.json.JSONException
import org.json.JSONObject

data class CommunityEffect(
    val hi: Int,
    val lo: Int,
    val name: String,
    val description: String?,
    val color: String?,
    val pattern: String?,
    val vibrates: Boolean?,
    val wandCount: Int,
    val nameEn: String? = null,
    val descriptionEn: String? = null,
)

data class CommunityCatalog(val version: Int, val effects: List<CommunityEffect>) {
    fun find(hi: Int, lo: Int): CommunityEffect? = effects.firstOrNull { it.hi == hi && it.lo == lo }

    /** `name` and `description` in the app's language; a missing one falls back to the other language. */
    fun localized(spanish: Boolean): CommunityCatalog = copy(
        effects = effects.map {
            if (spanish) it.copy(description = it.description ?: it.descriptionEn)
            else it.copy(name = it.nameEn ?: it.name, description = it.descriptionEn ?: it.description)
        },
    )

    /** This catalog's entries win on the same (hi, lo); [bundled] fills in the rest. */
    fun plus(bundled: CommunityCatalog?): CommunityCatalog =
        copy(effects = effects + bundled?.effects.orEmpty().filter { find(it.hi, it.lo) == null })
}

object CommunityCatalogJson {
    private const val MAX_NAME = 60
    private const val MAX_DESCRIPTION = 500

    /** Null only when [json] is not a JSON object with an `effects` array; bad entries are skipped. */
    fun parse(json: String): CommunityCatalog? {
        return try {
            val root = JSONObject(json)
            val arr = root.optJSONArray("effects") ?: return null
            val effects = (0 until arr.length()).mapNotNull { effect(arr.optJSONObject(it)) }
            CommunityCatalog(root.optInt("version", 0), effects)
        } catch (_: JSONException) {
            null
        }
    }

    private fun effect(o: JSONObject?): CommunityEffect? {
        o ?: return null
        val hi = byte(o, "hi") ?: return null
        val lo = byte(o, "lo") ?: return null
        val name = o.stringOrNull("name") ?: return null
        if (name.isBlank() || name.length > MAX_NAME) return null
        val wandCount = o.optInt("wandCount", -1)
        if (wandCount < 0) return null
        val color = o.stringOrNull("color")?.takeIf { it in SpellMetadata.colorIds }
        val pattern = o.stringOrNull("pattern")?.takeIf { it in SpellMetadata.patternIds }
        return CommunityEffect(
            hi = hi,
            lo = lo,
            name = name,
            description = o.stringOrNull("description")?.takeIf { it.isNotEmpty() }?.take(MAX_DESCRIPTION),
            color = color,
            pattern = pattern,
            vibrates = if (o.has("vibrates") && !o.isNull("vibrates")) o.optBoolean("vibrates") else null,
            wandCount = wandCount,
            nameEn = o.stringOrNull("nameEn")?.takeIf { it.isNotBlank() && it.length <= MAX_NAME },
            descriptionEn = o.stringOrNull("descriptionEn")?.takeIf { it.isNotEmpty() }?.take(MAX_DESCRIPTION),
        )
    }

    // Android's optString turns JSON null into the text "null" and numbers into text, so read by type.
    private fun JSONObject.stringOrNull(key: String): String? = opt(key) as? String

    private fun byte(o: JSONObject, key: String): Int? =
        if (o.has(key)) o.optInt(key, -1).takeIf { it in 0..255 } else null
}

class CatalogCache(private val kv: KeyValueStore) {
    fun load(): CommunityCatalog? = kv.getString(KEY_JSON)?.let { CommunityCatalogJson.parse(it) }

    fun isDue(nowMillis: Long): Boolean {
        val at = kv.getLong(KEY_FETCHED_AT) ?: return true
        // A fetch time in the future means the clock was set back since; refresh rather than wait.
        return nowMillis < at || nowMillis - at >= REFRESH_MS
    }

    /** Blocking (network); returns the catalog to show after applying the fetch result. */
    fun refresh(api: CommunityApi, nowMillis: Long): CommunityCatalog? {
        when (val r = api.fetchCatalog(kv.getString(KEY_ETAG))) {
            is CatalogFetch.Updated -> if (CommunityCatalogJson.parse(r.body) != null) {
                kv.putString(KEY_JSON, r.body)
                kv.putString(KEY_ETAG, r.etag)
                kv.putLong(KEY_FETCHED_AT, nowMillis)
            }
            CatalogFetch.NotModified -> kv.putLong(KEY_FETCHED_AT, nowMillis)
            CatalogFetch.Failed -> Unit
        }
        return load()
    }

    private companion object {
        const val KEY_JSON = "catalog_json"
        const val KEY_ETAG = "catalog_etag"
        const val KEY_FETCHED_AT = "catalog_fetched_at"
        const val REFRESH_MS = 12 * 60 * 60 * 1000L
    }
}
