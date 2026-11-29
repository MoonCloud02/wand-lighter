package com.wand.lighter.spells

import org.json.JSONArray
import org.json.JSONObject

/** Compact local persistence format. Unknown or malformed data is discarded as a whole. */
object SpellBookJson {
    fun encode(book: SpellBook): String {
        val root = JSONObject()
        val rows = JSONArray()
        book.spells.toSortedMap().values.forEach { spell ->
            rows.put(JSONObject().apply {
                put("code", spell.code)
                put("lo", spell.lo)
                putNullable("name", spell.name)
                putNullable("note", spell.note)
                putNullable("lastCastMillis", spell.lastCastMillis)
            })
        }
        root.put("spells", rows)
        return root.toString()
    }

    fun decode(json: String?, fallback: SpellBook): SpellBook {
        if (json.isNullOrBlank()) return fallback
        return try {
            val rows = JSONObject(json).getJSONArray("spells")
            val decoded = LinkedHashMap<Int, Spell>()
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val code = row.getInt("code")
                val lo = row.getInt("lo")
                require(code in 0..0xFF && lo in 0..0xFF)
                val name = row.nullableString("name")
                val note = row.nullableString("note")
                val lastCast = row.nullableLong("lastCastMillis")
                require(decoded.put(code, Spell(code, lo, name, note, lastCast)) == null)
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
}
