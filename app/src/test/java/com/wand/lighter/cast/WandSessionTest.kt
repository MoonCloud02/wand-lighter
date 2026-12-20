package com.wand.lighter.cast

import com.wand.lighter.*
import org.junit.Assert.*
import org.junit.Test

class WandSessionTest {
    private val uid = bytes(0x04, 0xB0, 0x6E, 0x7A, 0x0E, 0x14, 0x90)
    private val source = PasswordSource.FromUid(bytes(0x62, 0x6A, 0xB7, 0xC1))

    @Test fun castSendsAuthThenBothWritesThenFifteenReads() {
        val wand = FakeWand()
        val result = WandSession.cast(wand, uid, source, 0x3D, 0x10) as CastOutcome.Sent
        assertTrue(result.confirmed)
        assertEquals("3F A5", result.pack)
        assertEquals(0x3D, result.hi)
        assertEquals(listOf("60", "30 E3", "1B F2 7E B9 BB", "A2 06 6E 00 00 11", "A2 06 6E 3D 10 11") + List(15) { "30 0A" } + listOf("30 0A", "30 0E", "30 12"), wand.sent)
    }

    @Test fun castUnconfirmedWhenEffectWriteNaks() {
        val result = WandSession.cast(FakeWand(nakWriteNumber = 2), uid, source, 0x3D, 0x10) as CastOutcome.Sent
        assertFalse(result.confirmed)
    }

    @Test fun castBlockedOnUnknownChipSendsNoWrite() {
        val version = bytes(0, 4, 4, 2, 1, 0, 0x13, 3)
        val wand = FakeWand(version = version)
        val result = WandSession.cast(wand, uid, source, 0x3D, 0x10) as CastOutcome.Blocked
        assertEquals(BlockReason.UNKNOWN_CHIP, result.reason)
        assertEquals("00 04 04 02 01 00 13 03", result.detail)
        assertFalse(wand.sent.any { it.startsWith("A2") || it.startsWith("1B") })
    }

    @Test fun castRejectedReportsTriedPassword() {
        val result = WandSession.cast(FakeWand(), uid, PasswordSource.FromUid(bytes(0, 0, 0, 0)), 0x3D, 0x10) as CastOutcome.Rejected
        assertEquals("90 14 0E 7A", result.pwd)
    }

    @Test fun diagnoseStopsAtFirstFailedRead() {
        val t = object : Transceiver {
            val sent = mutableListOf<String>()
            override fun send(cmd: ByteArray, label: String): ByteArray? {
                val hex = Hex.format(cmd); sent += hex
                return if (hex == "30 0C") null else ByteArray(16)
            }
        }
        val result = WandSession.diagnose(t, uid, source) as DiagnosticOutcome.Partial
        assertEquals(0x0C, result.failedPage)
        assertFalse(t.sent.any { it.startsWith("1B") })
    }

    @Test fun diagnoseReadsProtectedPagesAfterAuth() {
        val wand = FakeWand(readAnyPage = true)
        val result = WandSession.diagnose(wand, uid, source) as DiagnosticOutcome.Done
        assertEquals("3F A5", result.pack)
        assertEquals(listOf("30 0A", "30 0E", "30 12"), wand.sent.takeLast(3))
    }

    @Test fun recordingTransceiverLogsNullOnError() {
        val recording = RecordingTransceiver(Transceiver { _, _ -> null }) { 42L }
        recording.send(bytes(0xA2, 0x06), "write")
        assertEquals(LogEntry(42L, "write", "A2 06", null), recording.entries.single())
    }
}
