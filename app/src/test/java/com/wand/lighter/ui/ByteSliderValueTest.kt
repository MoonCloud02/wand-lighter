package com.wand.lighter.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.wand.lighter.spells.Spell
import com.wand.lighter.spells.SpellBook
import com.wand.lighter.spells.key

class ByteSliderValueTest {
    @Test fun sliderValueRoundsAndClampsToAByte() {
        assertEquals(0, sliderByte(-2f))
        assertEquals(0, sliderByte(0.4f))
        assertEquals(1, sliderByte(0.6f))
        assertEquals(128, sliderByte(127.6f))
        assertEquals(255, sliderByte(260f))
    }

    @Test fun stepByteMovesByOneAndClampsAtBothEnds() {
        assertEquals(9, stepByte(10, -1))
        assertEquals(11, stepByte(10, 1))
        assertEquals(0, stepByte(0, -1))
        assertEquals(255, stepByte(255, 1))
    }

    @Test fun adjacentSameColorCodeCyclesOnlyThroughObservedMatchesAtSameLo() {
        val book = SpellBook(
            listOf(
                Spell(code = 0x1A, lo = 0x10, observedColor = "yellow"),
                Spell(code = 0x2A, lo = 0x20, observedColor = "yellow"),
                Spell(code = 0x3A, lo = 0x10, observedColor = "yellow"),
                Spell(code = 0x4A, lo = 0x10, observedColor = "white"),
            ).associateBy { it.key }
        )

        assertEquals(0x3A, adjacentSameColorCode(book, 0x1A, 0x10, direction = 1))
        assertEquals(0x1A, adjacentSameColorCode(book, 0x3A, 0x10, direction = 1))
        assertEquals(0x3A, adjacentSameColorCode(book, 0x1A, 0x10, direction = -1))
        assertEquals(0x1A, adjacentSameColorCode(book, 0x3A, 0x10, direction = -1))
        assertNull(adjacentSameColorCode(book, 0x1A, 0x20, direction = 1))
    }

    @Test fun adjacentSameColorCodeIsUnavailableWithoutAnotherSavedObservation() {
        val book = SpellBook(listOf(Spell(code = 0x1A, lo = 0x10, observedColor = "yellow")).associateBy { it.key })

        assertNull(adjacentSameColorCode(book, 0x1A, 0x10, direction = 1))
        assertNull(adjacentSameColorCode(book, 0xFF, 0x10, direction = -1))
    }
}
