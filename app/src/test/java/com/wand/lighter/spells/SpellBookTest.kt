package com.wand.lighter.spells

import kotlin.random.Random
import com.wand.lighter.community.EffectKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SpellBookTest {
    private fun seed() = seededBook("Luz", "Ilumina")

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
        val book = seed().recordCast(0x3D, 0x10, 1000).describe(0x3D, 0x10, "Destello", null)
        assertTrue(book.porDescribir().isEmpty())
        assertEquals("Destello", book.named().single { it.code == 0x3D }.name)
    }

    @Test fun recordCastKeepsExistingName() {
        val book = seed().recordCast(0x10, 0x10, 1000)
        assertEquals("Luz", book[0x10, 0x10]?.name)
        assertEquals("Ilumina", book[0x10, 0x10]?.note)
    }

    @Test fun jsonRoundTripPreservesEverything() {
        val book = seed().recordCast(0x10, 0x2A, 1234)
            .recordCast(0x3D, 0x11, 5678)
            .describe(0x3D, 0x10, "Destello", "Una chispa", "multicolor", "sequence", true)
        assertEquals(book, SpellBookJson.decode(SpellBookJson.encode(book), seed()))
    }

    @Test fun effectMetadataCanBeRecordedAndCleared() {
        val described = seed().recordCast(0x3D, 0x10, 1000)
            .describe(0x3D, 0x10, "Destello", "Una chispa", "blue", "pulse", true)
        val spell = described[0x3D, 0x10]!!
        assertEquals("blue", spell.observedColor)
        assertEquals("pulse", spell.observedPattern)
        assertEquals(true, spell.vibrates)

        val cleared = described.describe(0x3D, 0x10, "Destello", "Una chispa", null, null, null)[0x3D, 0x10]!!
        assertEquals(null, cleared.observedColor)
        assertEquals(null, cleared.observedPattern)
        assertEquals(null, cleared.vibrates)
    }

    @Test fun effectMetadataSurvivesAnotherCast() {
        val book = seed().recordCast(0x3D, 0x10, 1000)
            .describe(0x3D, 0x10, "Destello", "Una chispa", "blue", "pulse", true)
            .recordCast(0x3D, 0x10, 2000)
        val spell = book[0x3D, 0x10]!!
        assertEquals("blue", spell.observedColor)
        assertEquals("pulse", spell.observedPattern)
        assertEquals(true, spell.vibrates)
    }

    @Test fun falseVibrationIsDistinctFromUnspecifiedInJson() {
        val book = seed().describe(0x10, 0x10, "Luz", "Ilumina", "none", "steady", false)
        assertEquals(book, SpellBookJson.decode(SpellBookJson.encode(book), seed()))
    }

    @Test fun oldJsonLoadsWithUnspecifiedEffectMetadata() {
        val oldJson = """{"spells":[{"code":16,"lo":16,"name":"Luz","note":"Ilumina","lastCastMillis":null}]}"""
        val loaded = SpellBookJson.decode(oldJson, seed())
        val spell = loaded[0x10, 0x10]!!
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
        val spell = SpellBook(emptyMap()).toggleFavorite(0x2A, 0x10)[0x2A, 0x10]!!
        assertTrue(spell.favorite)
        assertEquals(null, spell.lastCastMillis)
        assertEquals(0x10, spell.lo)
    }

    @Test fun toggleFavoriteTwiceClears() {
        val book = SpellBook(emptyMap()).recordCast(0x2A, 0x10, 5).toggleFavorite(0x2A, 0x10).toggleFavorite(0x2A, 0x10)
        assertEquals(false, book[0x2A, 0x10]!!.favorite)
    }

    @Test fun recordCastKeepsFavorite() {
        val book = SpellBook(emptyMap()).toggleFavorite(0x2A, 0x10).recordCast(0x2A, 0x10, 5)
        assertTrue(book[0x2A, 0x10]!!.favorite)
    }

    @Test fun describeKeepsFavorite() {
        val book = SpellBook(emptyMap()).toggleFavorite(0x2A, 0x10).describe(0x2A, 0x10, "x", null)
        assertTrue(book[0x2A, 0x10]!!.favorite)
    }

    @Test fun jsonRoundTripKeepsFavorite() {
        val book = seed().toggleFavorite(0x2A, 0x10)
        val back = SpellBookJson.decode(SpellBookJson.encode(book), SpellBook(emptyMap()))
        assertTrue(back[0x2A, 0x10]!!.favorite)
        assertEquals(false, back[0x10, 0x10]!!.favorite)
    }

    @Test fun decodesLegacyJsonWithoutFavorite() {
        val legacy = """{"spells":[{"code":16,"lo":16,"name":"A","note":null,"lastCastMillis":null}]}"""
        val back = SpellBookJson.decode(legacy, SpellBook(emptyMap()))
        assertEquals("A", back[0x10, 0x10]!!.name)
        assertEquals(false, back[0x10, 0x10]!!.favorite)
    }

    @Test fun unfavoritingUntouchedCodeLeavesNoEntry() {
        val book = seed().toggleFavorite(0x2A, 0x10).toggleFavorite(0x2A, 0x10)
        assertNull(book[0x2A, 0x10])
    }

    @Test fun malformedFavoriteKeepsBook() {
        val json = """{"spells":[{"code":42,"lo":16,"name":"Luz","note":null,"lastCastMillis":null,"favorite":"yes"}]}"""
        val spell = SpellBookJson.decode(json, seed())[42, 0x10]!!
        assertEquals("Luz", spell.name)
        assertFalse(spell.favorite)
    }

    @Test fun recordCastStoresWandIdAndKeepsOldOneWhenNull() {
        val b = seed().recordCast(0x3D, 0x10, 1, "w1")
        assertEquals("w1", b[0x3D, 0x10]!!.lastWandId)
        assertEquals("w1", b.recordCast(0x3D, 0x10, 2)[0x3D, 0x10]!!.lastWandId)
        assertEquals("w2", b.recordCast(0x3D, 0x10, 3, "w2")[0x3D, 0x10]!!.lastWandId)
    }

    @Test fun describeKeepsLastWandId() {
        val b = seed().recordCast(0x3D, 0x10, 1, "w1").describe(0x3D, 0x10, "Destello", null)
        assertEquals("w1", b[0x3D, 0x10]!!.lastWandId)
    }

    @Test fun jsonRoundTripKeepsLastWandIdAndOldJsonDecodesAsNull() {
        val b = seed().recordCast(0x3D, 0x10, 1, "w1")
        assertEquals(b, SpellBookJson.decode(SpellBookJson.encode(b), SpellBook(emptyMap())))
        val old = """{"spells":[{"code":61,"lo":16,"name":null,"note":null,"lastCastMillis":1}]}"""
        assertNull(SpellBookJson.decode(old, SpellBook(emptyMap()))[61, 0x10]!!.lastWandId)
        val bad = """{"spells":[{"code":61,"lo":16,"name":null,"note":null,"lastCastMillis":1,"lastWandId":5}]}"""
        val decoded = SpellBookJson.decode(bad, SpellBook(emptyMap()))
        assertNull(decoded[61, 0x10]!!.lastWandId)
        assertEquals(1L, decoded[61, 0x10]!!.lastCastMillis)
        assertFalse(SpellBookJson.encode(b, includeWandIds = false).contains("lastWandId"))
    }

    @Test fun castingOtherLoKeepsBothEntries() {
        val book = SpellBook(emptyMap()).recordCast(0x88, 0x10, 1).recordCast(0x88, 0x90, 2)
        assertEquals(1L, book[0x88, 0x10]?.lastCastMillis)
        assertEquals(2L, book[0x88, 0x90]?.lastCastMillis)
    }

    @Test fun describeOtherLoKeepsBoth() {
        val book = SpellBook(emptyMap()).describe(0x88, 0x10, "Rojo fijo", null).describe(0x88, 0x90, "Rojo", null)
        assertEquals("Rojo fijo", book[0x88, 0x10]?.name)
        assertEquals("Rojo", book[0x88, 0x90]?.name)
    }

    @Test fun favoriteRoundTripKeepsLo() {
        val once = SpellBook(emptyMap()).toggleFavorite(0x89, 0x90)
        assertTrue(once[0x89, 0x90]!!.favorite)
        assertNull(once[0x89, 0x10])
        assertNull(once.toggleFavorite(0x89, 0x90)[0x89, 0x90])
        assertTrue(once.toggleFavorite(0x89, 0x90).toggleFavorite(0x89, 0x90)[0x89, 0x90]!!.favorite)
    }

    @Test fun sameCodeTwoLosRoundTripJson() {
        val book = SpellBook(emptyMap()).recordCast(0x88, 0x10, 1).recordCast(0x88, 0x90, 2)
        assertEquals(book, SpellBookJson.decode(SpellBookJson.encode(book), seed()))
    }

    @Test fun duplicateCodeAndLoFallsBack() {
        val json = """{"spells":[{"code":42,"lo":16,"name":"A"},{"code":42,"lo":16,"name":"B"}]}"""
        assertEquals(seed(), SpellBookJson.decode(json, seed()))
    }

    @Test fun savedBookFromMasterStillLoads() {
        val json = """{"spells":[{"code":16,"lo":16,"name":"Luz","note":"Ilumina","lastCastMillis":5,"favorite":true,"lastWandId":"w1"},{"code":42,"lo":144,"name":null,"note":null,"lastCastMillis":7}]}"""
        val book = SpellBookJson.decode(json, SpellBook(emptyMap()))
        assertEquals("Luz", book[0x10, 0x10]?.name)
        assertTrue(book[0x10, 0x10]!!.favorite)
        assertEquals("w1", book[0x10, 0x10]?.lastWandId)
        assertEquals(7L, book[0x2A, 0x90]?.lastCastMillis)
    }

    private fun oldSeed(spell: Spell) = SpellBook(mapOf(EffectKey(0x10, 0x10) to spell))

    @Test fun untouchedSeedIsRemoved() {
        assertNull(oldSeed(Spell(0x10, name = "Patrón con vibración", note = "Patrón de luz y vibración")).withoutUntouchedSeed()[0x10, 0x10])
        assertNull(oldSeed(Spell(0x10, name = "Pattern with vibration", note = "A light pattern with vibration")).withoutUntouchedSeed()[0x10, 0x10])
    }

    @Test fun castSeedKeepsHistoryButLosesSeedText() {
        val kept = oldSeed(Spell(0x10, name = "Patrón con vibración", note = "Patrón de luz y vibración", lastCastMillis = 5, favorite = true, lastWandId = "w"))
            .withoutUntouchedSeed()[0x10, 0x10]
        assertEquals(Spell(0x10, lastCastMillis = 5, favorite = true, lastWandId = "w"), kept)
    }

    @Test fun editedSeedIsKept() {
        listOf(
            Spell(0x10, name = "Mi secuencia", note = "Patrón de luz y vibración"),
            Spell(0x10, name = "Patrón con vibración", note = "Mi nota"),
            Spell(0x10, name = "Patrón con vibración", note = "Patrón de luz y vibración", observedColor = "white"),
            Spell(0x10, name = "Patrón con vibración", note = "Patrón de luz y vibración", vibrates = true),
        ).forEach { assertEquals(oldSeed(it), oldSeed(it).withoutUntouchedSeed()) }
    }

    @Test fun recordCastStoresConfirmation() {
        val book = SpellBook.EMPTY.recordCast(0x3D, 0x10, 5L, confirmed = false)
        assertEquals(false, book[0x3D, 0x10]!!.lastConfirmed)
        assertEquals(true, book.recordCast(0x3D, 0x10, 6L, confirmed = true)[0x3D, 0x10]!!.lastConfirmed)
    }

    @Test fun recordCastKeepsDescribedAt() {
        val book = SpellBook.EMPTY.recordCast(0x3D, 0x10, 1L).describe(0x3D, 0x10, "X", null, atMillis = 7L).recordCast(0x3D, 0x10, 8L)
        assertEquals(7L, book[0x3D, 0x10]!!.describedAt)
    }

    @Test fun describeWithoutNameLeavesPorDescribir() {
        val book = SpellBook.EMPTY.recordCast(0x3D, 0x10, 1L)
            .describe(0x3D, 0x10, name = null, note = null, observedColor = null, observedPattern = null, vibrates = null, atMillis = 9L)
        assertTrue(book.porDescribir().isEmpty())
        assertNull(book[0x3D, 0x10]!!.name)
        assertTrue(book[0x3D, 0x10]!!.isDescribed)
    }

    @Test fun blankNameIsStoredAsNull() {
        val book = SpellBook.EMPTY.describe(0x3D, 0x10, name = "  ", note = null, atMillis = 1L)
        assertNull(book[0x3D, 0x10]!!.name)
    }

    @Test fun describeKeepsLastConfirmed() {
        val book = SpellBook.EMPTY.recordCast(0x3D, 0x10, 1L, confirmed = true).describe(0x3D, 0x10, "X", null)
        assertEquals(true, book[0x3D, 0x10]!!.lastConfirmed)
    }

    @Test fun newFieldsRoundTripThroughJson() {
        val book = SpellBook.EMPTY.recordCast(0x3D, 0x10, 1L, confirmed = false).describe(0x3D, 0x10, "X", null, atMillis = 4L)
        assertEquals(book, SpellBookJson.decode(SpellBookJson.encode(book), SpellBook.EMPTY))
    }

    @Test fun oldJsonWithoutNewFieldsStillLoads() {
        val old = """{"spells":[{"code":61,"lo":16,"name":"Viejo","note":null,"lastCastMillis":3,"favorite":false}]}"""
        val book = SpellBookJson.decode(old, SpellBook.EMPTY)
        val spell = book[0x3D, 0x10]!!
        assertNull(spell.describedAt)
        assertNull(spell.lastConfirmed)
        assertTrue(spell.isDescribed)
        assertTrue(book.porDescribir().isEmpty())
    }
}
