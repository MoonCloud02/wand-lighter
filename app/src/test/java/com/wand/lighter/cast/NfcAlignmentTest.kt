package com.wand.lighter.cast

import com.wand.lighter.*
import com.wand.lighter.spells.ExportFormat
import com.wand.lighter.spells.SpellExport
import org.junit.Assert.*
import org.junit.Test

class NfcAlignmentTest {
    private val uid = bytes(0x04, 0xB0, 0x6E, 0x7A, 0x0E, 0x14, 0x90)
    private val source = PasswordSource.FromUid(bytes(0x62, 0x6A, 0xB7, 0xC1))

    @Test fun waitsAfterEffectBeforeLegacyReadsAndEpc() {
        val events = mutableListOf<String>()
        val wand = FakeWand()
        val recording = Transceiver { cmd, label -> events += Hex.format(cmd); wand.send(cmd, label) }
        val result = WandSession.cast(recording, uid, source, 0x10, 0x10, wait = { events += "WAIT $it" }) as CastOutcome.Sent
        assertTrue(result.confirmed)
        assertEquals(EpcResult.Valid("09340404B06E7A0E1490000006250000"), result.epc)
        assertEquals(listOf("60", "30 E3", "1B F2 7E B9 BB", "A2 06 6E 00 00 11", "A2 06 6E 10 10 11", "WAIT 500") + List(15) { "30 0A" } + listOf("30 0A", "30 0E", "30 12"), events)
    }

    @Test fun wrongPackNeverWritesOrWaits() {
        val wand = FakeWand(pack = bytes(0, 0))
        val result = WandSession.cast(wand, uid, source, 0x10, 0x10, wait = { fail("No wait after rejected auth") })
        assertTrue(result is CastOutcome.Rejected)
        assertFalse(wand.sent.any { it.startsWith("A2") })
    }

    @Test fun timingBoundsAreCheckedBeforeAnyRadioCommand() {
        for (bad in listOf(-1L, 5001L)) {
            val wand = FakeWand()
            try {
                WandSession.cast(wand, uid, source, 0x10, 0x10, pauseAfterWriteMs = bad, wait = {})
                fail("Expected invalid pause to be rejected")
            } catch (_: IllegalArgumentException) { }
            assertEquals(emptyList<String>(), wand.sent)
        }
        for (valid in listOf(0L, 5000L)) {
            val waits = mutableListOf<Long>()
            WandSession.cast(FakeWand(), uid, source, 0x10, 0x10, pauseAfterWriteMs = valid, wait = { waits += it })
            assertEquals(listOf(valid), waits)
        }
    }

    @Test fun invalidEpcDoesNotEraseWriteAcknowledgement() {
        val wand = FakeWand()
        val t = Transceiver { cmd, label ->
            if (cmd[0].toInt() == 0x30 && cmd[1].toInt() in listOf(10, 14, 18)) ByteArray(16)
            else wand.send(cmd, label)
        }
        val result = WandSession.cast(t, uid, source, 0x10, 0x10, wait = {}) as CastOutcome.Sent
        assertTrue(result.confirmed)
        assertEquals(EpcResult.Invalid, result.epc)
    }

    @Test fun failedWriteStillWaitsAndReportsEpcFailureSeparately() {
        val waits = mutableListOf<Long>()
        val result = WandSession.cast(FakeWand(nakWriteNumber = 2), uid, source, 0x10, 0x10, wait = { waits += it }) as CastOutcome.Sent
        assertFalse(result.confirmed)
        assertEquals(listOf(500L), waits)
        assertEquals(EpcResult.ReadFailed(10), result.epc)
    }

    @Test fun diagnoseIncludesEpcAndNeverWrites() {
        val wand = FakeWand(readAnyPage = true)
        val result = WandSession.diagnose(wand, uid, source) as DiagnosticOutcome.Done
        assertEquals(EpcResult.Valid("09340404B06E7A0E1490000006250000"), result.epc)
        assertFalse(wand.sent.any { it.startsWith("A2") })
    }

    @Test fun localEpcIsVisibleButRedactedFromCsvAndJsonByDefault() {
        val value = "09340404B06E7A0E1490000006250000"
        val recorder = RecordingTransceiver(Transceiver { _, _ -> null }) { 42L }
        recorder.recordEpc(EpcResult.Valid(value))
        assertEquals(value, recorder.entries.single().resp)
        assertFalse(recorder.entries.single().label.contains(value))
        for (format in ExportFormat.entries) {
            assertFalse(SpellExport.log(recorder.entries, format).contains(value))
            assertTrue(SpellExport.log(recorder.entries, format).contains("[REDACTED]"))
            assertTrue(SpellExport.log(recorder.entries, format, redactSensitive = false).contains(value))
        }
    }

    @Test fun recordsInvalidAndReadFailedEpcWithoutIdentityInLabel() {
        val recorder = RecordingTransceiver(Transceiver { _, _ -> null }) { 42L }
        recorder.recordEpc(EpcResult.Invalid)
        recorder.recordEpc(EpcResult.ReadFailed(14))
        assertEquals(listOf("INVALID", "READ_FAILED p0E"), recorder.entries.map { it.resp })
        assertEquals(listOf("EPC", "EPC"), recorder.entries.map { it.cmd })
    }
}
