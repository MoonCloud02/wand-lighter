package com.wand.lighter.ui.grimorio

import com.wand.lighter.community.CommunityCatalog
import com.wand.lighter.community.CommunityEffect
import com.wand.lighter.spells.SpellBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionTest {
    private val empty = SpellBook(emptyMap())
    private fun eff(hi: Int, name: String, color: String, pattern: String, vibrates: Boolean) =
        CommunityEffect(hi, 0x10, name, null, color, pattern, vibrates, 0)
    private val dusk = eff(0xDE, "Pulsos de atardecer", "multicolor", "pulse", false)
    private val name: (EffectView) -> String = { it.name.orEmpty() }

    @Test fun unionWithoutDuplicates() {
        val book = empty.describe(0xDE, 0x10, "Mío", null, "red", "steady", true)
            .describe(0x2A, 0x10, "Amarilla", null, null, null, null)
        val rows = collection(book, CommunityCatalog(1, listOf(dusk)))
        assertEquals(listOf("2A" to "Amarilla", "DE" to "Mío"), rows.map { it.codeLabel to it.name })
        assertFalse(rows.single { it.code == 0xDE }.fromCatalog)
    }

    @Test fun twoLosOfOneCodeAreTwoRows() {
        val book = empty.describe(0x88, 0x10, "Rojo", null, null, null, null)
            .describe(0x88, 0x90, "Rojo", null, null, null, null)
        assertEquals(listOf("88", "88/90"), collection(book, null).map { it.codeLabel })
    }

    @Test fun sortedByShownName() {
        val book = empty.describe(0x01, 0x10, "b", null, null, null, null)
            .describe(0x02, 0x10, "A", null, null, null, null)
            .describe(0x03, 0x10, "c", null, null, null, null)
        assertEquals(listOf("A", "b", "c"), collection(book, null).map { it.name })
    }

    @Test fun filtersCombine() {
        val cat = CommunityCatalog(1, listOf(
            dusk,
            eff(0x2A, "Secuencia amarilla", "yellow", "sequence", true),
            eff(0xF9, "Pulsos azules", "blue", "pulse", false),
            eff(0x98, "Luz blanca", "white", "steady", true),
        ))
        val all = collection(empty, cat)
        fun codes(f: CollectionFilter) = all.filtered(f, name).map { it.codeLabel }
        assertEquals(listOf("98", "F9", "DE", "2A"), codes(CollectionFilter()))
        assertFalse(CollectionFilter().active)
        assertTrue(CollectionFilter(vibratesOnly = true).active)
        assertEquals(listOf("F9", "DE"), codes(CollectionFilter(query = "  PULSOS ")))
        assertEquals(listOf("DE"), codes(CollectionFilter(query = "pulsos", colorId = "multicolor")))
        assertEquals(emptyList<String>(), codes(CollectionFilter(query = "pulsos", colorId = "multicolor", vibratesOnly = true)))
        assertEquals(listOf("98", "2A"), codes(CollectionFilter(vibratesOnly = true)))
        assertEquals(listOf("F9"), codes(CollectionFilter(query = "f9")))
        assertEquals(listOf("yellow", "blue", "white", "multicolor"), presentColors(all))
    }

    @Test fun favoritesOnlyAndResolved() {
        val book = empty.toggleFavorite(0xDE, 0x10).recordCast(0x2A, 0x10, 1)
        val favs = favoriteViews(book, CommunityCatalog(1, listOf(dusk)))
        assertEquals(listOf("Pulsos de atardecer"), favs.map { it.name })
        assertTrue(favs.single().favorite)
    }
}
