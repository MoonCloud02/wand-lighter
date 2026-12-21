package com.wand.lighter.ui.grimorio

import com.wand.lighter.spells.SpellBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LabTest {
    @Test fun castBeforeOpenIsNotInTheSession() {
        val b = SpellBook.EMPTY.recordCast(0x4B, 0x38, 100)
        assertTrue(labSession(b, 200).isEmpty())
    }

    @Test fun castAfterOpenAppearsNewestFirst() {
        val b = SpellBook.EMPTY.recordCast(0x4B, 0x38, 300).recordCast(0x4B, 0x39, 400).recordCast(0x10, 0x10, 100)
        assertEquals(listOf(0x39, 0x38), labSession(b, 200).map { it.lo })
    }

    @Test fun castAtTheOpeningInstantCounts() {
        assertEquals(1, labSession(SpellBook.EMPTY.recordCast(0x4B, 0x38, 200), 200).size)
    }

    @Test fun bitGroupsOf4B38() {
        val g = bitGroups(0x4B, 0x38)
        assertEquals(listOf(2, 2, 1, 4, 4, 3), g.map { it.bits.size })
        assertEquals(
            listOf(listOf(0, 1), listOf(0, 0), listOf(1), listOf(0, 1, 1, 0), listOf(0, 1, 1, 1), listOf(0, 0, 0)),
            g.map { it.bits },
        )
    }
}
