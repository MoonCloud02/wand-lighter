package com.wand.lighter.ui.grimorio

import com.wand.lighter.spells.seededBook
import com.wand.lighter.community.CommunityCatalog
import com.wand.lighter.community.CommunityEffect
import com.wand.lighter.spells.SpellBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EffectViewTest {
    private val empty = SpellBook(emptyMap())

    @Test fun undescribedCodeInheritsNothing() {
        val book = empty.recordCast(0x2A, 0x10, 1).describe(0x2A, 0x10, "Secuencia amarilla", null, "yellow", "sequence", true)
        val view = effectViewOf(book, 0x21, 0x10)
        assertNull(view.colorId)
        assertNull(view.patternId)
        assertNull(view.vibrates)
        assertFalse(view.described)
        assertEquals(LedMode.UNKNOWN, ledModeOf(view))
    }

    @Test fun codeLabelShowsLoOnlyWhenNot10() {
        assertEquals("2A", effectViewOf(empty, 0x2A, 0x10).codeLabel)
        assertEquals("2A/90", effectViewOf(empty, 0x2A, 0x90).codeLabel)
    }

    @Test fun noneColorMeansOffLeds() {
        val book = empty.describe(0x2A, 0x10, "Nada", null, "none", "steady", false)
        assertEquals(LedMode.OFF, ledModeOf(effectViewOf(book, 0x2A, 0x10)))
        assertNull(swatchArgb("none"))
    }

    @Test fun patternMapsToLedMode() {
        val expected = mapOf(
            "steady" to LedMode.STEADY, "pulse" to LedMode.PULSE, "blink" to LedMode.FLICK,
            "sequence" to LedMode.SEQUENCE, "other" to LedMode.ASYNC,
        )
        expected.forEach { (pattern, mode) ->
            val book = empty.describe(0x2A, 0x10, "x", null, "red", pattern, null)
            assertEquals(pattern, mode, ledModeOf(effectViewOf(book, 0x2A, 0x10)))
        }
    }

    @Test fun recentCastsNewestFirstAndLimited() {
        val book = empty.recordCast(0x01, 0x10, 5).recordCast(0x02, 0x10, 9).recordCast(0x03, 0x10, 7)
        assertEquals(listOf(0x02, 0x03), recentCasts(book, 2).map { it.code })
    }

    @Test fun favoriteNotRepeatedInRecents() {
        val book = empty.recordCast(0x2A, 0x10, 1).toggleFavorite(0x2A, 0x10).recordCast(0x21, 0x10, 2)
        val groups = cambiarGroups(book, "") { "" }.toMap()
        assertEquals(listOf(0x2A), groups.getValue(CambiarGroup.FAVORITES).map { it.code })
        assertEquals(listOf(0x21), groups.getValue(CambiarGroup.RECENT).map { it.code })
    }

    @Test fun describedGroupHoldsNamedNeverCast() {
        val groups = cambiarGroups(seededBook("n", "x"), "") { "" }
        assertEquals(listOf(CambiarGroup.DESCRIBED), groups.map { it.first })
        assertEquals(listOf(0x10), groups.single().second.map { it.code })
    }

    @Test fun searchMatchesCodeCaseInsensitive() {
        val book = empty.recordCast(0x2A, 0x10, 1)
        assertEquals(listOf(0x2A), cambiarGroups(book, "  2a ") { "" }.single().second.map { it.code })
        assertTrue(cambiarGroups(book, "azul") { "Azul" }.isNotEmpty())
        assertTrue(cambiarGroups(book, "zzz") { "Azul" }.isEmpty())
    }

    @Test fun namedSpellBeyondRecentLimitStaysReachable() {
        var book = empty.recordCast(0x01, 0x10, 1).describe(0x01, 0x10, "Mi favorito sin corazón", null)
        for (code in 0x40 until 0x40 + 25) book = book.recordCast(code, 0x10, 100L + code)
        val groups = cambiarGroups(book, "") { it.name ?: "" }.toMap()
        assertEquals(listOf(0x01), groups.getValue(CambiarGroup.DESCRIBED).map { it.code })
        assertEquals(listOf(0x01), cambiarGroups(book, "corazón") { it.name ?: "" }.flatMap { it.second }.map { it.code })
    }

    private val cat = CommunityCatalog(1, listOf(CommunityEffect(0xDE, 0x10, "Pulsos de atardecer", "Pulsos naranjas", "multicolor", "pulse", false, 0)))

    @Test fun catalogFillsUndescribedCode() {
        val v = effectViewOf(empty.recordCast(0xDE, 0x10, 1), 0xDE, 0x10, cat)
        assertEquals("Pulsos de atardecer", v.name)
        assertEquals("pulse", v.patternId)
        assertEquals("Pulsos naranjas", v.note)
        assertTrue(v.fromCatalog)
    }

    @Test fun ownDescriptionWins() {
        val v = effectViewOf(empty.describe(0xDE, 0x10, "Mío", "nota", "red", "steady", true), 0xDE, 0x10, cat)
        assertEquals("Mío", v.name)
        assertFalse(v.fromCatalog)
    }

    @Test fun otherLoDoesNotUseCatalog() = assertNull(effectViewOf(empty, 0xDE, 0x90, cat).name)

    @Test fun favoriteComesFromBook() = assertTrue(effectViewOf(empty.toggleFavorite(0xDE, 0x10), 0xDE, 0x10, cat).favorite)

    @Test fun catalogEntryWithoutColorStaysUnknown() {
        val bare = CommunityCatalog(1, listOf(CommunityEffect(0x2A, 0x10, "Algo", null, null, null, null, 3)))
        val v = effectViewOf(empty, 0x2A, 0x10, bare)
        assertEquals(LedMode.UNKNOWN, ledModeOf(v))
        assertEquals(emptyList<String>(), presentColors(listOf(v)))
    }

    @Test fun vibrationAloneCountsAsDescribed() {
        val book = empty.describe(0xDE, 0x10, null, null, null, null, true)
        assertFalse(effectViewOf(book, 0xDE, 0x10, cat).fromCatalog)
    }
}
