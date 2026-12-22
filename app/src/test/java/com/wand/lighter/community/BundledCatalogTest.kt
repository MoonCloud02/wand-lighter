package com.wand.lighter.community

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledCatalogTest {
    private val raw = java.io.File("src/main/assets/catalog.json").readText()
    private val catalog = CommunityCatalogJson.parse(raw)!!

    @Test fun everyEntryParses() =
        assertEquals(org.json.JSONObject(raw).getJSONArray("effects").length(), catalog.effects.size)

    @Test fun hasTheObservedEffects() {
        assertTrue(catalog.effects.size >= 40)
        val first = catalog.find(0x10, 0x10)!!
        assertEquals("white", first.color)
        assertEquals("sequence", first.pattern)
        assertEquals(true, first.vibrates)
        assertNull(catalog.find(0x27, 0x10))
        assertNull(catalog.find(0x2F, 0x10))
        assertNotNull(catalog.find(0x89, 0x90))
        assertNotNull(catalog.find(0x4B, 0x38))
    }

    @Test fun bundledEntriesAreNotCommunity() =
        assertTrue(catalog.effects.all { it.wandCount == 0 && it.color != null && it.pattern != null })

    // A shared name must mean the same observation; otherwise the rows cannot be told apart.
    @Test fun sameNameMeansSameObservation() {
        catalog.effects.groupBy { it.name }.forEach { (name, group) ->
            assertEquals(name, 1, group.map { Triple(it.color, it.pattern, it.vibrates) }.toSet().size)
        }
        assertEquals("Ascenso amarillo", catalog.find(0x0A, 0x10)!!.name)
        assertEquals(catalog.find(0x9A, 0x10)!!.name, catalog.find(0xBA, 0x10)!!.name)
        assertTrue(catalog.find(0x10, 0x10)!!.name != catalog.find(0x20, 0x10)!!.name)
        assertEquals("Parpadeo rosado desfasado", catalog.find(0x4B, 0x38)!!.name)
    }

    @Test fun everyEntryHasEnglish() {
        catalog.effects.forEach {
            assertNotNull(it.name, it.nameEn)
            assertEquals(it.name, it.description == null, it.descriptionEn == null)
        }
        // One English name per Spanish name, and the other way around.
        val pairs = catalog.effects.map { it.name to it.nameEn }.toSet()
        assertEquals(pairs.size, pairs.map { it.first }.toSet().size)
        assertEquals(pairs.size, pairs.map { it.second }.toSet().size)
    }
}
