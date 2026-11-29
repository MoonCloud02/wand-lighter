package com.wand.lighter.spells

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
}
