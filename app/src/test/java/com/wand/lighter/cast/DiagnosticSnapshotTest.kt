package com.wand.lighter.cast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiagnosticSnapshotTest {
    private fun completeDiagnostic(overrides: Map<Int, List<Int>> = emptyMap(), omittedPage: Int? = null): List<LogEntry> =
        listOf(0x00, 0x04, 0x08, 0x0C, 0x10, 0x14, 0x18, 0x1C, 0x20, 0x24, 0x28, 0x2C, 0x30, 0x80, 0xE3, 0xE8)
            .mapNotNull { start ->
                if (start == omittedPage) return@mapNotNull null
                val bytes = overrides[start] ?: if (start == 0x28) List(16) { index -> if (index == 3) 0x12 else 0 }
                else List(16) { 0 }
                LogEntry(1, "READ p${"%02X".format(start)}", "30 ${"%02X".format(start)}", bytes.joinToString(" ") { "%02X".format(it) })
            }

    @Test fun extractsPageSixFromReadP04AndKeepsReadOnlyBlocks() {
        val snapshot = DiagnosticSnapshot.fromEntries(completeDiagnostic(mapOf(
            0x04 to (0x40..0x4F).toList(),
            0x30 to (0x30..0x3F).toList(),
            0x80 to (0x80..0x8F).toList(),
        )))!!

        assertEquals(listOf(0x48, 0x49, 0x4A, 0x4B), snapshot.pages[0x06])
        assertEquals(listOf(0x3C, 0x3D, 0x3E, 0x3F), snapshot.pages[0x33])
        assertEquals(listOf(0x80, 0x81, 0x82, 0x83), snapshot.pages[0x80])
        assertEquals(64, snapshot.pages.size)
    }

    @Test fun incompleteOrFailedReadDoesNotProduceSnapshot() {
        val entries = completeDiagnostic().map { entry ->
            if (entry.label == "READ p30") entry.copy(resp = null) else entry
        }
        assertNull(DiagnosticSnapshot.fromEntries(entries))
    }

    @Test fun reportsOnlyChangedPages() {
        val baseline = DiagnosticSnapshot.fromEntries(completeDiagnostic())!!
        val current = DiagnosticSnapshot.fromEntries(completeDiagnostic(mapOf(
            0x04 to List(16) { if (it == 8) 0xEE else 0 },
            0x30 to List(16) { if (it == 7) 0xEE else 0 },
            0x80 to List(16) { if (it == 15) 0xEE else 0 },
        )))!!

        assertEquals(setOf(0x06, 0x31, 0x83), current.changedPages(baseline))
    }

    @Test fun reportsChangeOnPage28FromTheDiagnosticRead() {
        val baseline = DiagnosticSnapshot.fromEntries(completeDiagnostic())!!
        val afterTenTen = DiagnosticSnapshot.fromEntries(completeDiagnostic(mapOf(0x28 to List(16) { 0 })))!!

        assertEquals(setOf(0x28), afterTenTen.changedPages(baseline))
    }

    @Test fun incompleteFullDiagnosticDoesNotProduceSnapshot() {
        assertNull(DiagnosticSnapshot.fromEntries(completeDiagnostic(omittedPage = 0x28)))
    }
}
