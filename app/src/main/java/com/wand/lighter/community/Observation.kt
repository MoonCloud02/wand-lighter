package com.wand.lighter.community

import com.wand.lighter.spells.Spell
import org.json.JSONObject

data class Observation(
    val id: String,
    val installId: String,
    val wandId: String?,
    val hi: Int,
    val lo: Int,
    val color: String?,
    val pattern: String?,
    val vibrates: Boolean?,
    val name: String?,
    val note: String?,
    val observedOn: String,
    val appVersion: String,
    val locale: String,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("installId", installId)
        put("wandId", wandId ?: JSONObject.NULL)
        put("hi", hi)
        put("lo", lo)
        put("color", color ?: JSONObject.NULL)
        put("pattern", pattern ?: JSONObject.NULL)
        put("vibrates", vibrates ?: JSONObject.NULL)
        put("name", name ?: JSONObject.NULL)
        put("note", note ?: JSONObject.NULL)
        put("observedOn", observedOn)
        put("appVersion", appVersion)
        put("locale", locale)
    }

    companion object {
        fun fromJson(o: JSONObject): Observation = Observation(
            id = o.getString("id"),
            installId = o.getString("installId"),
            wandId = o.optNullableString("wandId"),
            hi = o.getInt("hi"),
            lo = o.getInt("lo"),
            color = o.optNullableString("color"),
            pattern = o.optNullableString("pattern"),
            vibrates = if (o.isNull("vibrates")) null else o.getBoolean("vibrates"),
            name = o.optNullableString("name"),
            note = o.optNullableString("note"),
            observedOn = o.getString("observedOn"),
            appVersion = o.getString("appVersion"),
            locale = o.getString("locale"),
        )

        private fun JSONObject.optNullableString(key: String): String? = if (isNull(key)) null else getString(key)
    }
}

private fun cleanText(s: String): String = s.filter { it >= ' ' || it == '\n' || it == '\t' }

/** Null when the spell was never cast or has nothing to tell (no name, note, color, pattern or vibration). */
fun Observation.Companion.fromSpell(
    spell: Spell,
    installId: String,
    today: String,
    appVersion: String,
    locale: String,
    id: String,
): Observation? {
    if (spell.lastCastMillis == null) return null
    val name = spell.name?.let { cleanText(it).trim().take(60) }?.ifBlank { null }
    val note = spell.note?.let { cleanText(it).trim().take(500) }?.ifBlank { null }
    if (name == null && note == null && spell.observedColor == null && spell.observedPattern == null && spell.vibrates == null) return null
    return Observation(
        id = id,
        installId = installId,
        wandId = spell.lastWandId,
        hi = spell.code,
        lo = spell.lo,
        color = spell.observedColor,
        pattern = spell.observedPattern,
        vibrates = spell.vibrates,
        name = name,
        note = note,
        observedOn = today,
        appVersion = appVersion,
        locale = locale,
    )
}
