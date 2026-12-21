package com.wand.lighter.community

import org.junit.Assert.*
import org.junit.Test

class CommunityIdsTest {
    private fun ids(kv: KeyValueStore = MemoryKeyValue()): CommunityIds {
        var n = 0
        return CommunityIds(kv) { "id-${n++}" }
    }

    @Test fun installIdIsCreatedOnceAndStable() {
        val kv = MemoryKeyValue()
        val a = ids(kv)
        val first = a.installId()
        assertEquals(first, a.installId())
        assertEquals(first, ids(kv).installId())
    }

    @Test fun sameUidGetsSameWandIdDifferentUidAnother() {
        val c = ids()
        val uid = byteArrayOf(0x04, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66)
        val other = byteArrayOf(0x04, 0x11, 0x22, 0x33, 0x44, 0x55, 0x67)
        assertEquals(c.wandIdFor(uid), c.wandIdFor(uid.copyOf()))
        assertNotEquals(c.wandIdFor(uid), c.wandIdFor(other))
    }

    @Test fun storedMapNeverContainsTheWandIdAsKeyOrTheUidAsValue() {
        val kv = MemoryKeyValue()
        val c = ids(kv)
        val uid = byteArrayOf(0x04, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66)
        val wandId = c.wandIdFor(uid)
        assertFalse(kv.map.containsKey(wandId))
        assertFalse(kv.map.values.any { it.toString().replace(" ", "").uppercase().contains("04112233445566") })
        assertTrue(kv.map.values.contains(wandId))
    }
}
