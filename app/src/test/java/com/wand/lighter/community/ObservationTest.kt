package com.wand.lighter.community

import com.wand.lighter.spells.Spell
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ObservationTest {
    private val full = Observation("0b9c6a52-8f0e-4b8e-9a51-1d7f3c2e4a10", "5f1e2d3c-4b5a-4968-8776-655443322110",
        "a3c1e5f7-0b2d-4c6e-8f10-325476981abc", 137, 144, "green", "steady", true,
        "Verde bosque", "Luz verde fija", "2026-12-20", "2.0-alpha1", "es")

    private fun from(spell: Spell) = Observation.fromSpell(spell, "inst", "2026-12-20", "2.0", "es", "oid")
    private fun cast(name: String?, note: String? = null) = Spell(code = 1, lo = 2, name = name, note = note, lastCastMillis = 5L)

    @Test fun toJsonMatchesContractFixture() {
        val fixture = JSONObject(javaClass.getResource("/community/observation-example.json")!!.readText())
        val json = full.toJson()
        val keys = fixture.keys().asSequence().toSet()
        assertEquals(keys, json.keys().asSequence().toSet())
        for (k in keys) assertEquals(k, fixture.get(k), json.get(k))
    }

    @Test fun nullsAreExplicitJsonNull() {
        val j = full.copy(wandId = null, color = null, pattern = null, vibrates = null, note = null).toJson()
        for (k in listOf("wandId", "color", "pattern", "vibrates", "note")) assertTrue(k, j.has(k) && j.isNull(k))
    }

    @Test fun fromSpellTrimsAndClampsText() {
        val o = from(cast(" " + "a".repeat(70), "b".repeat(600)))!!
        assertEquals("a".repeat(60), o.name)
        assertEquals(500, o.note!!.length)
        assertNull(from(cast("x", "  "))!!.note)
    }

    @Test fun fromSpellStripsControlCharacters() {
        val o = from(cast("Ver\u0000de", "a\nb\u0007c\td"))!!
        assertEquals("Verde", o.name)
        assertEquals("a\nbc\td", o.note)
    }

    @Test fun neverCastSpellIsNotShared() {
        assertNull(from(Spell(code = 1, name = "x")))
    }

    @Test fun unnamedSpellWithColorIsShared() {
        val o = from(Spell(code = 1, lo = 2, name = null, observedColor = "green", lastCastMillis = 5L))!!
        assertNull(o.name)
        assertEquals("green", o.color)
    }

    @Test fun spellWithNothingToTellIsNotShared() {
        assertNull(from(cast(null)))
    }

    @Test fun blankNameIsSentAsNull() {
        val o = from(Spell(code = 1, lo = 2, name = " \u0007 ", vibrates = true, lastCastMillis = 5L))!!
        assertNull(o.name)
    }

    @Test fun fromSpellUsesCodeAndLastLo() {
        val o = from(Spell(code = 0x89, lo = 0x90, name = "n", lastCastMillis = 1L, lastWandId = "w"))!!
        assertEquals(137, o.hi)
        assertEquals(144, o.lo)
        assertEquals("w", o.wandId)
    }

    @Test fun roundTripsThroughJson() {
        assertEquals(full, Observation.fromJson(full.toJson()))
        val nulls = full.copy(wandId = null, color = null, pattern = null, vibrates = null, note = null)
        assertEquals(nulls, Observation.fromJson(nulls.toJson()))
    }
}
