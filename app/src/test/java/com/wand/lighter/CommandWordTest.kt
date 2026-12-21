package com.wand.lighter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class CommandWordTest {
    private fun f(t: Int, v: Int, b: Int, c: Int, d: Int, r: Int = 0) = CommandFields(t, v, b, c, d, r)

    @Test fun decodesCodesConfirmedOnTheWand() {
        assertEquals(f(1, 0, 1, 6, 7), CommandWord.decode(0x4B, 0x38))
        assertEquals(f(2, 0, 1, 3, 2), CommandWord.decode(0x89, 0x90))
        assertEquals(f(2, 0, 1, 1, 2), CommandWord.decode(0x88, 0x90))
        assertEquals(f(2, 0, 0, 3, 1), CommandWord.decode(0x81, 0x88))
        assertEquals(f(0, 2, 1, 4, 2), CommandWord.decode(0x2A, 0x10))
    }

    @Test fun encodeIsTheInverseOfDecodeForEveryPair() {
        for (hi in 0..255) for (lo in 0..255) {
            assertEquals(hi to lo, CommandWord.encode(CommandWord.decode(hi, lo)))
        }
    }

    @Test fun colorChangeCrossesTheHiLoBoundaryAndKeepsOtherFields() {
        assertEquals(0x49 to 0xB8, CommandWord.withField(0x4B, 0x38, CommandField.COLOR, 3))
        val (hi, lo) = CommandWord.withField(0x49, 0xB8, CommandField.TYPE, 2)
        assertEquals(0x89 to 0x90, CommandWord.withField(hi, lo, CommandField.DURATION, 2))
    }

    @Test fun eachFieldChangeLeavesTheOthersUntouched() {
        val start = CommandWord.decode(0x4B, 0x38)
        for (field in CommandField.values()) for (value in 0 until field.size) {
            val (hi, lo) = CommandWord.withField(0x4B, 0x38, field, value)
            assertEquals(start.with(field, value), CommandWord.decode(hi, lo))
        }
    }

    @Test fun rejectsOutOfRangeValues() {
        assertThrows(IllegalArgumentException::class.java) { CommandWord.decode(256, 0) }
        assertThrows(IllegalArgumentException::class.java) { CommandWord.decode(0, -1) }
        assertThrows(IllegalArgumentException::class.java) { f(4, 0, 0, 0, 0) }
        assertThrows(IllegalArgumentException::class.java) { CommandWord.withField(0, 0, CommandField.COLOR, 16) }
        assertThrows(IllegalArgumentException::class.java) { CommandWord.withField(0, 0, CommandField.RESERVED, -1) }
    }

    @Test fun turningAVariantOnLinksTheBottomColorToTheTop() {
        val red = f(1, 0, 1, 1, 2)
        val withVariant = red.edit(CommandField.RESERVED, 1)
        assertEquals(1, withVariant.duration)
        assertTrue(withVariant.bottomLinked)
        assertEquals(0x48 to 0x89, CommandWord.encode(withVariant))
    }

    @Test fun changingVariantKeepsAnExistingBottomColor() {
        val split = f(1, 0, 1, 1, 2, 1)
        assertEquals(2, split.edit(CommandField.RESERVED, 3).duration)
    }

    @Test fun linkedBottomFollowsTheTopColorAndSplitOneStays() {
        val linked = f(1, 0, 1, 1, 1, 1)
        assertEquals(2, linked.edit(CommandField.COLOR, 2).duration)
        val split = f(1, 0, 1, 1, 2, 1)
        val moved = split.edit(CommandField.COLOR, 4)
        assertEquals(2, moved.duration)
        assertFalse(moved.bottomLinked)
    }

    @Test fun withoutVariantColorAndDurationAreIndependent() {
        val plain = f(1, 0, 1, 1, 1)
        assertFalse(plain.bottomLinked)
        assertEquals(1, plain.edit(CommandField.COLOR, 3).duration)
    }
}
