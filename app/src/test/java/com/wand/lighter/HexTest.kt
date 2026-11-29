package com.wand.lighter

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HexTest {

    @Test
    fun parsesMixedSeparatorsAndCase() {
        assertArrayEquals(bytes(0x62, 0x6A, 0xB7, 0xC1), Hex.parse("62 6a:B7-c1", 4))
    }

    @Test
    fun parsesCompactHexWithSurroundingSpaces() {
        assertArrayEquals(bytes(0xF2, 0x7E, 0xB9, 0xBB), Hex.parse("  F27EB9BB ", 4))
    }

    @Test
    fun rejectsWrongLength() {
        assertNull(Hex.parse("62 6A B7", 4))
    }

    @Test
    fun rejectsNonHexCharacters() {
        assertNull(Hex.parse("62 6A B7 ZZ", 4))
    }

    @Test
    fun rejectsSignedPairsThatIntParsingWouldAccept() {
        // "+1".toInt(16) == 1 -> se colaria como 01 si no se valida el texto. ('-' no sirve aqui:
        // se quita como separador y el largo ya no cuadra.)
        assertNull(Hex.parse("+1 6A B7 C1", 4))
    }

    @Test
    fun formatsAsSpacedTwoDigitUppercase() {
        assertEquals("04 B0 0E", Hex.format(bytes(0x04, 0xB0, 0x0E)))
    }
}
