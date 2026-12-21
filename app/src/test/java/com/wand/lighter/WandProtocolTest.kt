package com.wand.lighter

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WandProtocolTest {

    private val myUid = bytes(0x04, 0xB0, 0x6E, 0x7A, 0x0E, 0x14, 0x90)
    private val defaultKey = PasswordSource.FromUid(bytes(0x62, 0x6A, 0xB7, 0xC1))

    // ---------- authenticate ----------

    @Test
    fun authenticatesWithPasswordDerivedFromUid() {
        val wand = FakeWand()
        val r = WandProtocol.authenticate(wand, myUid, defaultKey)

        assertTrue(r is AuthResult.Ok)
        assertArrayEquals(bytes(0x3F, 0xA5), (r as AuthResult.Ok).pack)
        assertEquals(listOf("60", "30 E3", "1B F2 7E B9 BB"), wand.sent)
    }

    @Test
    fun okResultReportsConfigReadBeforeAuth() {
        val r = WandProtocol.authenticate(FakeWand(), myUid, defaultKey) as AuthResult.Ok
        assertEquals(0x04, r.config.auth0)
        assertEquals(0, r.config.authLim)
    }

    @Test
    fun fixedPasswordIsSentAsTyped() {
        val wand = FakeWand(password = bytes(0x11, 0x22, 0x33, 0x44))
        val r = WandProtocol.authenticate(wand, myUid, PasswordSource.Fixed(bytes(0x11, 0x22, 0x33, 0x44)))

        assertTrue(r is AuthResult.Ok)
        assertEquals("1B 11 22 33 44", wand.sent.last())
    }

    @Test
    fun wrongKeyIsRejectedAndReportsTheTriedPassword() {
        val wand = FakeWand()
        val r = WandProtocol.authenticate(wand, myUid, PasswordSource.FromUid(bytes(0, 0, 0, 0)))

        assertTrue(r is AuthResult.Rejected)
        assertArrayEquals(bytes(0x90, 0x14, 0x0E, 0x7A), (r as AuthResult.Rejected).pwd)
    }

    @Test
    fun oneByteNakFromPhoneCountsAsRejection() {
        val wand = FakeWand(nakAsByte = true)
        val r = WandProtocol.authenticate(wand, myUid, PasswordSource.FromUid(bytes(0, 0, 0, 0)))
        assertTrue(r is AuthResult.Rejected)
    }

    @Test
    fun automaticModeRejectsUnexpectedPack() {
        val wand = FakeWand(pack = bytes(0x00, 0x00))
        val r = WandProtocol.authenticate(wand, myUid, defaultKey)
        assertTrue(r is AuthResult.Rejected)
        assertFalse(wand.sent.any { it.startsWith("A2") })
    }

    @Test
    fun manualModeKeepsAcceptingCustomPack() {
        val r = WandProtocol.authenticate(
            FakeWand(pack = bytes(0x12, 0x34)), myUid,
            PasswordSource.Fixed(bytes(0xF2, 0x7E, 0xB9, 0xBB)),
        )
        assertTrue(r is AuthResult.Ok)
        assertArrayEquals(bytes(0x12, 0x34), (r as AuthResult.Ok).pack)
    }

    // ---------- safety gate: sin PWD_AUTH ----------

    @Test
    fun blocksBeforeAnyRadioCommandWhenUidIsNotSevenBytes() {
        val wand = FakeWand()
        val r = WandProtocol.authenticate(wand, bytes(0x04, 0xB0, 0x6E, 0x7A), defaultKey)

        assertTrue(r is AuthResult.Blocked)
        assertEquals(emptyList<String>(), wand.sent)
    }

    @Test
    fun blocksWithoutAuthWhenChipIsNotTheKnownWandChip() {
        val ntag216 = bytes(0x00, 0x04, 0x04, 0x02, 0x01, 0x00, 0x13, 0x03)
        val wand = FakeWand(version = ntag216)
        val r = WandProtocol.authenticate(wand, myUid, defaultKey)

        assertTrue(r is AuthResult.Blocked)
        assertEquals(listOf("60"), wand.sent)
    }

    @Test
    fun acceptsAnyNtagI2cPlusSizeOrMajorVersion() {
        val variants = listOf(
            bytes(0x00, 0x04, 0x04, 0x05, 0x02, 0x02, 0x15, 0x03), // NTAG I2C plus 2k
            bytes(0x00, 0x04, 0x04, 0x05, 0x03, 0x02, 0x13, 0x03), // otra versión mayor
        )
        for (version in variants) {
            val r = WandProtocol.authenticate(FakeWand(version = version), myUid, defaultKey)
            assertTrue(Hex.format(version), r is AuthResult.Ok)
        }
    }

    @Test
    fun blocksWithoutAuthOnNtagI2cWithoutPlus() {
        val ntagI2c = bytes(0x00, 0x04, 0x04, 0x05, 0x02, 0x01, 0x13, 0x03)
        val wand = FakeWand(version = ntagI2c)
        val r = WandProtocol.authenticate(wand, myUid, defaultKey)

        assertTrue(r is AuthResult.Blocked)
        assertEquals(listOf("60"), wand.sent)
    }

    @Test
    fun blocksWithoutAuthWhenVersionCannotBeRead() {
        val wand = FakeWand(version = null)
        val r = WandProtocol.authenticate(wand, myUid, defaultKey)

        assertTrue(r is AuthResult.Blocked)
        assertEquals(listOf("60"), wand.sent)
    }

    @Test
    fun blocksWithoutAuthWhenTagLimitsPasswordAttempts() {
        val wand = FakeWand(config = configPages(auth0 = 0x04, access = 0x03))
        val r = WandProtocol.authenticate(wand, myUid, defaultKey)

        assertTrue(r is AuthResult.Blocked)
        assertEquals(listOf("60", "30 E3"), wand.sent)
    }

    @Test
    fun allowsAuthWhenOnlyNonAuthlimBitsOfAccessAreSet() {
        // ACCESS = F8: NFC_PROT y demas bits altos puestos, pero AUTHLIM (bits 2..0) = 0.
        val wand = FakeWand(config = configPages(auth0 = 0x04, access = 0xF8))
        val r = WandProtocol.authenticate(wand, myUid, defaultKey)

        assertTrue(r is AuthResult.Ok)
    }

    @Test
    fun blocksWithoutAuthWhenConfigCannotBeRead() {
        val wand = FakeWand(config = null)
        val r = WandProtocol.authenticate(wand, myUid, defaultKey)

        assertTrue(r is AuthResult.Blocked)
        assertFalse(wand.sent.any { it.startsWith("1B") })
    }

    @Test
    fun blocksWithoutAuthWhenConfigReadIsAOneByteNak() {
        val wand = FakeWand(config = null, nakAsByte = true)
        val r = WandProtocol.authenticate(wand, myUid, defaultKey)

        assertTrue(r is AuthResult.Blocked)
        assertFalse(wand.sent.any { it.startsWith("1B") })
    }

    // ---------- writeEffect: solo pagina 6 ----------

    @Test
    fun writesBaseThenEffectToPageSix() {
        val wand = FakeWand()
        val auth = WandProtocol.authenticate(wand, myUid, defaultKey) as AuthResult.Ok
        wand.sent.clear()

        assertTrue(WandProtocol.writeEffect(wand, auth, hi = 0x3D, lo = 0x10))
        assertEquals(listOf("A2 06 6E 00 00 11", "A2 06 6E 3D 10 11"), wand.sent)
    }

    @Test
    fun stillSendsEffectWhenBaseWriteIsNotAcknowledged() {
        // Algunos telefonos no reportan el ACK de 4 bits aunque el write haya entrado; la app
        // original mandaba ambos writes siempre. Mandar el segundo es inocuo (misma pagina 6).
        val wand = FakeWand(nakWriteNumber = 1)
        val auth = WandProtocol.authenticate(wand, myUid, defaultKey) as AuthResult.Ok
        wand.sent.clear()

        WandProtocol.writeEffect(wand, auth, hi = 0x3D, lo = 0x10)
        assertEquals(listOf("A2 06 6E 00 00 11", "A2 06 6E 3D 10 11"), wand.sent)
    }

    @Test
    fun reportsUnconfirmedWhenEffectWriteIsNotAcknowledged() {
        val wand = FakeWand(nakWriteNumber = 2)
        val auth = WandProtocol.authenticate(wand, myUid, defaultKey) as AuthResult.Ok

        assertFalse(WandProtocol.writeEffect(wand, auth, hi = 0x3D, lo = 0x10))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEffectBytesOutsideZeroTo255() {
        val wand = FakeWand()
        val auth = WandProtocol.authenticate(wand, myUid, defaultKey) as AuthResult.Ok
        WandProtocol.writeEffect(wand, auth, hi = 0x100, lo = 0x10)
    }

    // ---------- page-6 write builder ----------

    @Test
    fun page6WriteBuildsTheOnlyWriteCommand() {
        assertArrayEquals(byteArrayOf(0xA2.toByte(), 0x06, 0x6E, 0x4B, 0x38, 0x11), WandProtocol.page6Write(0x4B, 0x38))
    }

    @Test
    fun effectWritesAreBaseThenEffect() {
        val w = WandProtocol.effectWrites(0xFF, 0x10)
        assertEquals(2, w.size)
        assertArrayEquals(WandProtocol.page6Write(0, 0), w[0])
        assertArrayEquals(WandProtocol.page6Write(0xFF, 0x10), w[1])
    }
}
