package com.wand.lighter.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ByteSliderValueTest {
    @Test fun sliderValueRoundsAndClampsToAByte() {
        assertEquals(0, sliderByte(-2f))
        assertEquals(0, sliderByte(0.4f))
        assertEquals(1, sliderByte(0.6f))
        assertEquals(128, sliderByte(127.6f))
        assertEquals(255, sliderByte(260f))
    }
}
