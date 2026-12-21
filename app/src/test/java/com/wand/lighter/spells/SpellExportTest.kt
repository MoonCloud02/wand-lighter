package com.wand.lighter.spells

import com.wand.lighter.cast.LogEntry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellExportTest {
    @Test fun unredactedExportRetainsEveryProtocolCommandAndResponse() {
        val entries = listOf(
            LogEntry(1, "READ p00", "30 00", "AA BB CC DD"),
            LogEntry(2, "PWD_AUTH", "1B 01 02 03 04", "05 06"),
        )

        val csv = SpellExport.log(entries, ExportFormat.CSV, redactSensitive = false)
        val json = SpellExport.log(entries, ExportFormat.JSON, redactSensitive = false)

        assertTrue(csv.contains("AA BB CC DD"))
        assertTrue(csv.contains("1B 01 02 03 04"))
        assertTrue(json.contains("AA BB CC DD"))
        assertTrue(json.contains("1B 01 02 03 04"))
        assertTrue(json.contains("05 06"))
        assertTrue(SpellExport.log(entries, ExportFormat.JSON).contains("[REDACTED]"))
    }

    @Test fun selectedFormatReturnsTestedProtocolAndEffectsPayloads() {
        val book = seededBook("Name", "Note")
        val entries = listOf(LogEntry(1, "WRITE", "A2 06 6E 10 10 11", "0A"))

        assertEquals(SpellExport.logCsv(entries), SpellExport.log(entries, ExportFormat.CSV))
        assertEquals(SpellExport.logJson(entries), SpellExport.log(entries, ExportFormat.JSON))
        assertEquals(SpellExport.spellBookCsv(book), SpellExport.effects(book, ExportFormat.CSV))
        assertEquals(SpellExport.spellBookJson(book), SpellExport.effects(book, ExportFormat.JSON))
    }

    @Test fun spellBookJsonPreservesSpellFields() {
        val book = seededBook("Pattern", "Light and vibration")
            .recordCast(0x3D, 0x22, 1234)
            .describe(0x3D, 0x22, "Spark, \"bright\"", "Line one\nLine two", "multicolor", "sequence", true)

        val rows = JSONObject(SpellExport.spellBookJson(book)).getJSONArray("spells")
        val described = (0 until rows.length()).map { rows.getJSONObject(it) }.single { it.getInt("code") == 0x3D }
        assertEquals(0x22, described.getInt("lo"))
        assertEquals("Spark, \"bright\"", described.getString("name"))
        assertEquals("Line one\nLine two", described.getString("note"))
        assertEquals(1234L, described.getLong("lastCastMillis"))
        assertEquals("multicolor", described.getString("observedColor"))
        assertEquals("sequence", described.getString("observedPattern"))
        assertEquals(true, described.getBoolean("vibrates"))
    }

    @Test fun spellBookCsvEscapesCommasQuotesAndNewlines() {
        val book = seededBook("Pattern, \"bright\"", "Line one\nLine two")
        val csv = SpellExport.spellBookCsv(book)

        assertTrue(csv.startsWith("code,lo,name,note,lastCastMillis,observedColor,observedPattern,vibrates\r\n"))
        assertTrue(csv.contains("\"Pattern, \"\"bright\"\"\",\"Line one\nLine two\""))
    }

    @Test fun logJsonPreservesNullResponseAndRedactsPwdAuth() {
        val entries = listOf(
            LogEntry(10, "write", "A2 06 6E 10 10 11", "0A"),
            LogEntry(20, "auth", "1B F2 7E B9 BB", "3F A5"),
            LogEntry(30, "write failed", "A2 06 6E 10 10 11", null),
        )
        val rows = JSONObject(SpellExport.logJson(entries)).getJSONArray("entries")

        assertEquals(3, rows.length())
        assertEquals("A2 06 6E 10 10 11", rows.getJSONObject(0).getString("cmd"))
        assertEquals("0A", rows.getJSONObject(0).getString("resp"))
        assertEquals("[REDACTED]", rows.getJSONObject(1).getString("cmd"))
        assertEquals("[REDACTED]", rows.getJSONObject(1).getString("resp"))
        assertEquals(JSONObject.NULL, rows.getJSONObject(2).get("resp"))
        assertFalse(SpellExport.logJson(entries).contains("F2 7E B9 BB"))
        assertFalse(SpellExport.logJson(entries).contains("3F A5"))
    }

    @Test fun logCsvEscapesFieldsAndRedactsPwdAuth() {
        val entries = listOf(
            LogEntry(10, "read, \"page\"", "30 E3", null),
            LogEntry(20, "auth", "1B F2 7E B9 BB", "3F A5"),
        )
        val csv = SpellExport.logCsv(entries)

        assertTrue(csv.startsWith("atMillis,label,cmd,resp\r\n"))
        assertTrue(csv.contains("\"read, \"\"page\"\"\",30 E3,"))
        assertTrue(csv.contains("20,auth,[REDACTED],[REDACTED]"))
        assertFalse(csv.contains("F2 7E B9 BB"))
    }

    @Test fun logExportsRedactAllReadResponsesIncludingUidAndNdef() {
        val uid = "04 B0 6E 7A 0E 14 90"
        val entries = listOf(
            LogEntry(1, "READ p00", "30 00", "$uid 00 00 00 00"),
            LogEntry(2, "READ p0C", "30 0C", "34 30 34 62 30 36 65 37 61 30 65 31 34 39 30"),
            LogEntry(3, "READ p80", "30 80", "04 02 07 E9"),
        )

        val json = SpellExport.logJson(entries)
        val csv = SpellExport.logCsv(entries)
        assertTrue(json.contains("[REDACTED]"))
        assertTrue(csv.contains("30 00,[REDACTED]"))
        assertFalse(json.contains("04 B0 6E 7A 0E 14 90"))
        assertFalse(json.contains("34 30 34 62 30 36 65 37 61"))
        assertFalse(csv.contains("04 B0 6E 7A 0E 14 90"))
        assertFalse(csv.contains("34 30 34 62 30 36 65 37 61"))
        assertTrue(json.contains("30 80"))
    }

    @Test fun clipboardCopyUsesTheSameCredentialAndReadRedaction() {
        val safe = SpellExport.redactLogEntries(
            listOf(
                LogEntry(10, "auth", "1B F2 7E B9 BB", "3F A5"),
                LogEntry(20, "READ p00", "30 00", "04 B0 6E 7A 0E 14 90"),
                LogEntry(30, "WRITE page 6", "A2 06 6E 10 10 11", "0A"),
            )
        )

        assertEquals("[REDACTED]", safe[0].cmd)
        assertEquals("[REDACTED]", safe[0].resp)
        assertEquals("30 00", safe[1].cmd)
        assertEquals("[REDACTED]", safe[1].resp)
        assertEquals("A2 06 6E 10 10 11", safe[2].cmd)
        assertEquals("0A", safe[2].resp)
    }

    @Test fun jsonEscapesControlCharactersAndCsvUsesCrLfRecords() {
        val entries = listOf(LogEntry(1, "line\r\nbreak", "30 00", "ok"))

        val json = SpellExport.logJson(entries)
        assertEquals("line\r\nbreak", JSONObject(json).getJSONArray("entries").getJSONObject(0).getString("label"))
        assertTrue(SpellExport.logCsv(entries).endsWith("\r\n"))
    }

    @Test fun csvSkipsFavoriteOnlyCode() {
        val csv = SpellExport.spellBookCsv(SpellBook(emptyMap()).toggleFavorite(0x2A, 0x10))
        assertEquals(1, csv.trim().lines().size)
    }

    @Test fun exportedBookNeverContainsLastWandId() {
        val book = SpellBook(listOf(Spell(code = 1, name = "x", lastCastMillis = 1L, lastWandId = "secret-wand")).associateBy { it.key })
        val json = SpellExport.effects(book, ExportFormat.JSON)
        assertFalse(json.contains("lastWandId"))
        assertFalse(json.contains("secret-wand"))
        assertFalse(SpellExport.effects(book, ExportFormat.CSV).contains("secret-wand"))
    }

    @Test fun logContentHonoursTheUncensoredSwitch() {
        val log = listOf(LogEntry(2, "PWD_AUTH", "1B 01 02 03 04", "05 06"))
        assertEquals(SpellExport.log(log, ExportFormat.CSV, redactSensitive = true), SpellExport.content(ExportKind.LOG, ExportFormat.CSV, SpellBook.EMPTY, log, unredacted = false))
        assertEquals(SpellExport.log(log, ExportFormat.JSON, redactSensitive = false), SpellExport.content(ExportKind.LOG, ExportFormat.JSON, SpellBook.EMPTY, log, unredacted = true))
    }

    @Test fun notesIgnoreTheSwitch() {
        val b = seededBook("Luz", "nota")
        assertEquals(SpellExport.effects(b, ExportFormat.JSON), SpellExport.content(ExportKind.NOTES, ExportFormat.JSON, b, emptyList(), unredacted = true))
    }

    @Test fun emptyLogExportsNothing() {
        assertNull(SpellExport.content(ExportKind.LOG, ExportFormat.CSV, SpellBook.EMPTY, emptyList(), unredacted = false))
    }

    @Test fun fileNames() {
        assertEquals("wand-lighter-log-5.json", SpellExport.fileName(ExportKind.LOG, ExportFormat.JSON, 5))
        assertEquals("wand-lighter-effects-5.csv", SpellExport.fileName(ExportKind.NOTES, ExportFormat.CSV, 5))
    }

    @Test fun notesWithoutCodesHideHiAndLo() {
        val book = SpellBook(listOf(Spell(code = 0xA7, lo = 0x10, name = "Azul", lastCastMillis = 1L)).associateBy { it.key })
        val csv = SpellExport.content(ExportKind.NOTES, ExportFormat.CSV, book, emptyList(), unredacted = false, includeCodes = false)!!
        assertTrue(csv.startsWith("name,note,"))
        assertFalse(csv.contains("A7"))
        val row = JSONObject(SpellExport.content(ExportKind.NOTES, ExportFormat.JSON, book, emptyList(), unredacted = false, includeCodes = false)!!)
            .getJSONArray("spells").getJSONObject(0)
        assertFalse(row.has("code"))
        assertFalse(row.has("lo"))
        assertEquals("Azul", row.get("name"))
    }
}
