package com.wand.lighter.spells

import org.json.JSONArray
import org.json.JSONObject

/** Compact local persistence format. Unknown or malformed data is discarded as a whole. */
object SpellBookJson {
    fun encode(book: SpellBook, includeWandIds: Boolean = true, includeCodes: Boolean = true): String {
        val root = JSONObject()
        val rows = JSONArray()
        book.spells.values.sortedWith(compareBy({ it.code }, { it.lo })).forEach { spell ->
            rows.put(JSONObject().apply {
                if (includeCodes) {
                    put("code", spell.code)
                    put("lo", spell.lo)
                }
                putNullable("name", spell.name)
                putNullable("note", spell.note)
                putNullable("lastCastMillis", spell.lastCastMillis)
                putNullable("observedColor", spell.observedColor)
                putNullable("observedPattern", spell.observedPattern)
                putNullable("vibrates", spell.vibrates)
                put("favorite", spell.favorite)
                if (includeWandIds) putNullable("lastWandId", spell.lastWandId)
                putNullable("describedAt", spell.describedAt)
                putNullable("lastConfirmed", spell.lastConfirmed)
            })
        }
        root.put("spells", rows)
        return root.toString()
    }

    fun decode(json: String?, fallback: SpellBook): SpellBook {
        if (json.isNullOrBlank()) return fallback
        return try {
            val rows = JSONObject(json).getJSONArray("spells")
            val decoded = LinkedHashMap<com.wand.lighter.community.EffectKey, Spell>()
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val code = row.getInt("code")
                val lo = row.getInt("lo")
                require(code in 0..0xFF && lo in 0..0xFF)
                val name = row.nullableString("name")
                val note = row.nullableString("note")
                val lastCast = row.nullableLong("lastCastMillis")
                val observedColor = if (row.has("observedColor")) row.nullableString("observedColor") else null
                val observedPattern = if (row.has("observedPattern")) row.nullableString("observedPattern") else null
                val vibrates = if (row.has("vibrates")) row.nullableBoolean("vibrates") else null
                // A malformed favorite is dropped on its own instead of discarding the whole book.
                val favorite = row.opt("favorite") as? Boolean ?: false
                val lastWandId = row.opt("lastWandId") as? String
                val describedAt = (row.opt("describedAt") as? Number)?.toLong()
                val lastConfirmed = row.opt("lastConfirmed") as? Boolean
                require(decoded.put(com.wand.lighter.community.EffectKey(code, lo), Spell(code, lo, name, note, lastCast, observedColor, observedPattern, vibrates, favorite, lastWandId, describedAt, lastConfirmed)) == null)
            }
            SpellBook(decoded)
        } catch (_: Exception) {
            fallback
        }
    }

    private fun JSONObject.putNullable(key: String, value: Any?) {
        put(key, value ?: JSONObject.NULL)
    }

    private fun JSONObject.nullableString(key: String): String? {
        val value = get(key)
        require(value === JSONObject.NULL || value is String)
        return if (value === JSONObject.NULL) null else value as String
    }

    private fun JSONObject.nullableLong(key: String): Long? {
        val value = get(key)
        require(value === JSONObject.NULL || value is Number)
        return if (value === JSONObject.NULL) null else (value as Number).toLong()
    }

    private fun JSONObject.nullableBoolean(key: String): Boolean? {
        val value = get(key)
        require(value === JSONObject.NULL || value is Boolean)
        return if (value === JSONObject.NULL) null else value as Boolean
    }
}
