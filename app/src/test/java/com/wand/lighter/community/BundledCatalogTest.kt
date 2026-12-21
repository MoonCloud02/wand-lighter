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
}
