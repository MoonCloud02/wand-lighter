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
            .describe(0x3D, "Destello", "Una chispa")
        assertEquals(book, SpellBookJson.decode(SpellBookJson.encode(book), seed()))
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
