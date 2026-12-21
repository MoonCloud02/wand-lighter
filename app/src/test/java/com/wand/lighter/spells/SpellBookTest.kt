package com.wand.lighter.spells

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SpellBookTest {
    private fun seed() = SpellBook.seed("Luz", "Ilumina")

    @Test fun recordCastAddsUnnamedSpellToPorDescribir() {
        val book = seed().recordCast(0x3D, 0x10, 1000)
        assertEquals(listOf(0x3D), book.porDescribir().map { it.code })
    }

    @Test fun porDescribirIsMostRecentFirst() {
        val book = seed().recordCast(0x0F, 0x10, 1)
            .recordCast(0x19, 0x10, 3)
            .recordCast(0x44, 0x10, 2)
        assertEquals(listOf(0x19, 0x44, 0x0F), book.porDescribir().map { it.code })
    }

    @Test fun describeMovesSpellOutOfPorDescribir() {
        val book = seed().recordCast(0x3D, 0x10, 1000).describe(0x3D, "Destello", null)
        assertTrue(book.porDescribir().isEmpty())
        assertEquals("Destello", book.named().single { it.code == 0x3D }.name)
    }

    @Test fun recordCastKeepsExistingName() {
        val book = seed().recordCast(0x10, 0x22, 1000)
        assertEquals("Luz", book.spells.getValue(0x10).name)
        assertEquals("Ilumina", book.spells.getValue(0x10).note)
    }

    @Test fun jsonRoundTripPreservesEverything() {
        val book = seed().recordCast(0x10, 0x2A, 1234)
            .recordCast(0x3D, 0x11, 5678)
            .describe(0x3D, "Destello", "Una chispa", "multicolor", "sequence", true)
        assertEquals(book, SpellBookJson.decode(SpellBookJson.encode(book), seed()))
    }

    @Test fun effectMetadataCanBeRecordedAndCleared() {
        val described = seed().recordCast(0x3D, 0x10, 1000)
            .describe(0x3D, "Destello", "Una chispa", "blue", "pulse", true)
        val spell = described.spells.getValue(0x3D)
        assertEquals("blue", spell.observedColor)
        assertEquals("pulse", spell.observedPattern)
        assertEquals(true, spell.vibrates)

        val cleared = described.describe(0x3D, "Destello", "Una chispa", null, null, null)
            .spells.getValue(0x3D)
        assertEquals(null, cleared.observedColor)
        assertEquals(null, cleared.observedPattern)
        assertEquals(null, cleared.vibrates)
    }

    @Test fun effectMetadataSurvivesAnotherCast() {
        val book = seed().recordCast(0x3D, 0x10, 1000)
            .describe(0x3D, "Destello", "Una chispa", "blue", "pulse", true)
            .recordCast(0x3D, 0x22, 2000)
        val spell = book.spells.getValue(0x3D)
        assertEquals("blue", spell.observedColor)
        assertEquals("pulse", spell.observedPattern)
        assertEquals(true, spell.vibrates)
    }

    @Test fun falseVibrationIsDistinctFromUnspecifiedInJson() {
        val book = seed().describe(0x10, "Luz", "Ilumina", "none", "steady", false)
        assertEquals(book, SpellBookJson.decode(SpellBookJson.encode(book), seed()))
    }

    @Test fun oldJsonLoadsWithUnspecifiedEffectMetadata() {
        val oldJson = """{"spells":[{"code":16,"lo":16,"name":"Luz","note":"Ilumina","lastCastMillis":null}]}"""
        val loaded = SpellBookJson.decode(oldJson, seed())
        val spell = loaded.spells.getValue(0x10)
        assertEquals(null, spell.observedColor)
        assertEquals(null, spell.observedPattern)
        assertEquals(null, spell.vibrates)
    }

    @Test fun invalidEffectMetadataFallsBackToSeed() {
        val fallback = seed()
        val invalidColor = """{"spells":[{"code":1,"lo":16,"name":null,"note":null,"lastCastMillis":1,"observedColor":"ultraviolet","observedPattern":null,"vibrates":null}]}"""
        val invalidPattern = """{"spells":[{"code":1,"lo":16,"name":null,"note":null,"lastCastMillis":1,"observedColor":null,"observedPattern":"strobe","vibrates":null}]}"""
        assertEquals(fallback, SpellBookJson.decode(invalidColor, fallback))
        assertEquals(fallback, SpellBookJson.decode(invalidPattern, fallback))
    }

    @Test fun decodeGarbageFallsBackToSeed() {
        val fallback = seed()
        assertEquals(fallback, SpellBookJson.decode("[1,2", fallback))
        assertEquals(fallback, SpellBookJson.decode(null, fallback))
    }

    @Test fun surpriseCodeStaysInByteRange() {
        val random = Random(42)
        repeat(1_000) { assertTrue(surpriseCode(random) in 0..255) }
    }

    @Test fun toggleFavoriteCreatesEntryForUncastCode() {
        val spell = SpellBook(emptyMap()).toggleFavorite(0x2A, 0x10).spells.getValue(0x2A)
        assertTrue(spell.favorite)
        assertEquals(null, spell.lastCastMillis)
        assertEquals(0x10, spell.lo)
    }

    @Test fun toggleFavoriteTwiceClears() {
        val book = SpellBook(emptyMap()).recordCast(0x2A, 0x10, 5).toggleFavorite(0x2A, 0x10).toggleFavorite(0x2A, 0x10)
        assertEquals(false, book.spells.getValue(0x2A).favorite)
    }

    @Test fun recordCastKeepsFavorite() {
        val book = SpellBook(emptyMap()).toggleFavorite(0x2A, 0x10).recordCast(0x2A, 0x10, 5)
        assertTrue(book.spells.getValue(0x2A).favorite)
    }

    @Test fun describeKeepsFavorite() {
        val book = SpellBook(emptyMap()).toggleFavorite(0x2A, 0x10).describe(0x2A, "x", null)
        assertTrue(book.spells.getValue(0x2A).favorite)
    }

    @Test fun jsonRoundTripKeepsFavorite() {
        val book = seed().toggleFavorite(0x2A, 0x10)
        val back = SpellBookJson.decode(SpellBookJson.encode(book), SpellBook(emptyMap()))
        assertTrue(back.spells.getValue(0x2A).favorite)
        assertEquals(false, back.spells.getValue(0x10).favorite)
    }

    @Test fun decodesLegacyJsonWithoutFavorite() {
        val legacy = """{"spells":[{"code":16,"lo":16,"name":"A","note":null,"lastCastMillis":null}]}"""
        val back = SpellBookJson.decode(legacy, SpellBook(emptyMap()))
        assertEquals("A", back.spells.getValue(0x10).name)
        assertEquals(false, back.spells.getValue(0x10).favorite)
    }

    @Test fun unfavoritingUntouchedCodeLeavesNoEntry() {
        val book = seed().toggleFavorite(0x2A, 0x10).toggleFavorite(0x2A, 0x10)
        assertFalse(0x2A in book.spells)
    }

    @Test fun malformedFavoriteKeepsBook() {
        val json = """{"spells":[{"code":42,"lo":16,"name":"Luz","note":null,"lastCastMillis":null,"favorite":"yes"}]}"""
        val spell = SpellBookJson.decode(json, seed()).spells.getValue(42)
        assertEquals("Luz", spell.name)
        assertFalse(spell.favorite)
    }

    @Test fun recordCastStoresWandIdAndKeepsOldOneWhenNull() {
        val b = seed().recordCast(0x3D, 0x10, 1, "w1")
        assertEquals("w1", b.spells.getValue(0x3D).lastWandId)
        assertEquals("w1", b.recordCast(0x3D, 0x10, 2).spells.getValue(0x3D).lastWandId)
        assertEquals("w2", b.recordCast(0x3D, 0x10, 3, "w2").spells.getValue(0x3D).lastWandId)
    }

    @Test fun describeKeepsLastWandId() {
        val b = seed().recordCast(0x3D, 0x10, 1, "w1").describe(0x3D, "Destello", null)
        assertEquals("w1", b.spells.getValue(0x3D).lastWandId)
    }

    @Test fun jsonRoundTripKeepsLastWandIdAndOldJsonDecodesAsNull() {
        val b = seed().recordCast(0x3D, 0x10, 1, "w1")
        assertEquals(b, SpellBookJson.decode(SpellBookJson.encode(b), SpellBook(emptyMap())))
        val old = """{"spells":[{"code":61,"lo":16,"name":null,"note":null,"lastCastMillis":1}]}"""
        assertNull(SpellBookJson.decode(old, SpellBook(emptyMap())).spells.getValue(61).lastWandId)
        val bad = """{"spells":[{"code":61,"lo":16,"name":null,"note":null,"lastCastMillis":1,"lastWandId":5}]}"""
        val decoded = SpellBookJson.decode(bad, SpellBook(emptyMap()))
        assertNull(decoded.spells.getValue(61).lastWandId)
        assertEquals(1L, decoded.spells.getValue(61).lastCastMillis)
        assertFalse(SpellBookJson.encode(b, includeWandIds = false).contains("lastWandId"))
    }
}
