package com.wand.lighter

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class WandPasswordTest {

    // UID real de la varita del autor; el PWD esperado lo confirmo el PACK del chip (FINDINGS.md).
    private val myUid = bytes(0x04, 0xB0, 0x6E, 0x7A, 0x0E, 0x14, 0x90)

    @Test
    fun derivesConfirmedPasswordFromRealUidWithDefaultKey() {
        assertArrayEquals(bytes(0xF2, 0x7E, 0xB9, 0xBB), WandPassword.derive(myUid))
    }

    @Test
    fun usesLastFourUidBytesInReverseOrder() {
        // Con KEY = 00 00 00 00 el XOR no cambia nada: queda uid[6], uid[5], uid[4], uid[3].
        assertArrayEquals(bytes(0x90, 0x14, 0x0E, 0x7A), WandPassword.derive(myUid, bytes(0, 0, 0, 0)))
    }

    @Test
    fun xorsEachTailByteWithTheMatchingKeyByte() {
        // 90 14 0E 7A  ^  FF 00 FF 00  =  6F 14 F1 7A
        assertArrayEquals(bytes(0x6F, 0x14, 0xF1, 0x7A), WandPassword.derive(myUid, bytes(0xFF, 0, 0xFF, 0)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUidThatIsNotSevenBytes() {
        WandPassword.derive(bytes(0x04, 0xB0, 0x6E, 0x7A))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsKeyThatIsNotFourBytes() {
        WandPassword.derive(myUid, bytes(0x62, 0x6A, 0xB7))
    }
}
