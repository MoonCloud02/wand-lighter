package com.wand.lighter.update

import org.json.JSONException
import org.json.JSONObject

data class AppRelease(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val size: Long,
    val notesUrl: String,
)

object AppReleaseJson {
    const val APK_PREFIX = "https://github.com/MoonCloud02/wand-lighter/releases/download/"
    private const val NOTES_PREFIX = "https://github.com/MoonCloud02/wand-lighter/releases/"
    private const val MAX_NAME = 20
    private const val MAX_SIZE = 200L * 1024 * 1024
    private val urlTricks = Regex("""\.\.|[%?#\\]""")
    private val sha256 = Regex("[0-9a-f]{64}")

    /** Same rules the server enforces; anything else counts as "no release". */
    fun parse(json: String): AppRelease? {
        val o = try { JSONObject(json) } catch (_: JSONException) { return null }
        val code = o.wholeNumber("versionCode")?.takeIf { it in 1..Int.MAX_VALUE } ?: return null
        val name = o.opt("versionName") as? String ?: return null
        if (name.isEmpty() || name.length > MAX_NAME || name.any { it.isBadNameChar() }) return null
        val apkUrl = o.opt("apkUrl") as? String ?: return null
        if (!apkUrl.startsWith(APK_PREFIX) || !apkUrl.endsWith(".apk") || urlTricks.containsMatchIn(apkUrl)) return null
        val hash = o.opt("sha256") as? String ?: return null
        if (!sha256.matches(hash)) return null
        val size = o.wholeNumber("size")?.takeIf { it in 1..MAX_SIZE } ?: return null
        val notesUrl = o.opt("notesUrl") as? String ?: return null
        if (!notesUrl.startsWith(NOTES_PREFIX) || urlTricks.containsMatchIn(notesUrl)) return null
        return AppRelease(code.toInt(), name, apkUrl, hash, size, notesUrl)
    }

    private fun Char.isBadNameChar() = when (Character.getType(this).toByte()) {
        Character.CONTROL, Character.FORMAT, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR -> true
        else -> false
    }

    // Android's optString/optInt coerce text and fractions, so accept only JSON integers.
    private fun JSONObject.wholeNumber(key: String): Long? = when (val v = opt(key)) {
        is Int -> v.toLong()
        is Long -> v
        else -> null
    }
}
