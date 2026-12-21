package com.wand.lighter.spells

import com.wand.lighter.cast.LogEntry
import java.util.Locale

enum class ExportKind { NOTES, LOG }

/** Export formats for locally collected effects and protocol logs. */
object SpellExport {
    fun log(entries: List<LogEntry>, format: ExportFormat, redactSensitive: Boolean = true): String = when (format) {
        ExportFormat.CSV -> logCsv(entries, redactSensitive)
        ExportFormat.JSON -> logJson(entries, redactSensitive)
    }

    /**
     * What Exportar shows and writes; null when there is nothing to export (an empty log).
     * [includeCodes] false drops HI and LO: the preview outside advanced mode shows no codes.
     */
    fun content(kind: ExportKind, format: ExportFormat, book: SpellBook, log: List<LogEntry>, unredacted: Boolean, includeCodes: Boolean = true): String? = when (kind) {
        ExportKind.NOTES -> effects(book, format, includeCodes)
        ExportKind.LOG -> if (log.isEmpty()) null else log(log, format, redactSensitive = !unredacted)
    }

    fun fileName(kind: ExportKind, format: ExportFormat, millis: Long): String =
        "wand-lighter-${if (kind == ExportKind.LOG) "log" else "effects"}-$millis.${format.name.lowercase(Locale.ROOT)}"

    fun effects(book: SpellBook, format: ExportFormat, includeCodes: Boolean = true): String = when (format) {
        ExportFormat.CSV -> spellBookCsv(book, includeCodes)
        ExportFormat.JSON -> spellBookJson(book, includeCodes)
    }

    /** Encodes the effect book using the same stable fields as local persistence, minus the private wand ids. */
    fun spellBookJson(book: SpellBook, includeCodes: Boolean = true): String = SpellBookJson.encode(book, includeWandIds = false, includeCodes = includeCodes)

    fun spellBookCsv(book: SpellBook, includeCodes: Boolean = true): String = buildString {
        val codes = if (includeCodes) 0 else 2
        appendCsvRow(listOf("code", "lo", "name", "note", "lastCastMillis", "observedColor", "observedPattern", "vibrates").drop(codes))
        // A code that is only a favorite has nothing observed to export.
        book.spells.values.sortedWith(compareBy({ it.code }, { it.lo })).filter { it.copy(lastWandId = null) != Spell(code = it.code, lo = it.lo, favorite = it.favorite) }.forEach { spell ->
            appendCsvRow(
                listOf(
                    hexByte(spell.code),
                    hexByte(spell.lo),
                    spell.name,
                    spell.note,
                    spell.lastCastMillis?.toString(),
                    spell.observedColor,
                    spell.observedPattern,
                    spell.vibrates?.toString(),
                ).drop(codes)
            )
        }
    }

    /** Applies the same identity redaction to clipboard and file exports. */
    fun redactLogEntries(entries: List<LogEntry>, redactSensitive: Boolean = true): List<LogEntry> =
        if (redactSensitive) entries.map { it.redactedForExport() } else entries

    fun logJson(entries: List<LogEntry>, redactSensitive: Boolean = true): String = buildString {
        append("{\"entries\":[")
        redactLogEntries(entries, redactSensitive).forEachIndexed { index, entry ->
            if (index > 0) append(',')
            append('{')
            append("\"atMillis\":${entry.atMillis},")
            append("\"label\":")
            appendJsonString(entry.label)
            append(',')
            append("\"cmd\":")
            appendJsonString(entry.cmd)
            append(',')
            append("\"resp\":")
            if (entry.resp == null) append("null") else appendJsonString(entry.resp)
            append('}')
        }
        append("]}")
    }

    fun logCsv(entries: List<LogEntry>, redactSensitive: Boolean = true): String = buildString {
        appendCsvRow(listOf("atMillis", "label", "cmd", "resp"))
        redactLogEntries(entries, redactSensitive).forEach { entry ->
            appendCsvRow(listOf(entry.atMillis.toString(), entry.label, entry.cmd, entry.resp))
        }
    }

    private fun LogEntry.redactedForExport(): LogEntry {
        val opcode = cmd.trimStart().substringBefore(' ').uppercase(Locale.ROOT)
        return when (opcode) {
            "1B" -> copy(cmd = REDACTED, resp = REDACTED)
            // READ data can include the UID in page 00 and its text/binary copies in NDEF.
            "30", "EPC" -> copy(resp = resp?.let { REDACTED })
            else -> this
        }
    }

    private fun StringBuilder.appendCsvRow(fields: List<String?>) {
        fields.forEachIndexed { index, value ->
            if (index > 0) append(',')
            appendCsvField(value.orEmpty())
        }
        append("\r\n")
    }

    private fun StringBuilder.appendCsvField(value: String) {
        if (value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }) {
            append('"')
            value.forEach { char ->
                if (char == '"') append("\"\"") else append(char)
            }
            append('"')
        } else append(value)
    }

    private fun StringBuilder.appendJsonString(value: String) {
        append('"')
        value.forEach { char ->
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (char.code < 0x20) append("\\u%04X".format(Locale.ROOT, char.code)) else append(char)
            }
        }
        append('"')
    }

    private fun hexByte(value: Int): String = "%02X".format(Locale.ROOT, value)

    private const val REDACTED = "[REDACTED]"
}

enum class ExportFormat { CSV, JSON }
