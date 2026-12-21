package com.wand.lighter.cast

import com.wand.lighter.Hex

/** In-memory snapshot of the pages a completed diagnostic already read; never stored, exported or sent. */
data class DiagnosticSnapshot(val pages: Map<Int, List<Int>>) {
    init {
        require(pages.keys == ALL_PAGES) { "Snapshot must contain every diagnostic page" }
        require(pages.values.all { it.size == PAGE_SIZE }) { "Every snapshot page must contain four bytes" }
    }

    /** Returns only page numbers; it never interprets memory changes as wand effects. */
    fun changedPages(other: DiagnosticSnapshot): Set<Int> = ALL_PAGES.filterTo(linkedSetOf()) { page ->
        pages.getValue(page) != other.pages.getValue(page)
    }

    companion object {
        private const val PAGE_SIZE = 4
        private const val READ_SIZE = PAGE_SIZE * 4
        private val READ_STARTS = listOf(
            0x00, 0x04, 0x08, 0x0C, 0x10, 0x14, 0x18, 0x1C, 0x20, 0x24, 0x28, 0x2C,
            0x30, 0x80, 0xE3, 0xE8,
        )
        private val ALL_PAGES: Set<Int> = READ_STARTS.flatMap { start -> (start until start + 4).toList() }.toSet()

        /**
         * Parses only full READ replies already recorded by a completed diagnostic. Any missing,
         * malformed, or failed read makes the snapshot incomplete.
         */
        fun fromEntries(entries: List<LogEntry>): DiagnosticSnapshot? {
            val pages = linkedMapOf<Int, List<Int>>()
            for (startPage in READ_STARTS) {
                val label = "READ p${Hex.byte(startPage)}"
                val bytes = entries.lastOrNull { it.label == label }
                    ?.resp
                    ?.let { Hex.parse(it, READ_SIZE) }
                    ?.map { it.toInt() and 0xFF }
                    ?: return null
                repeat(4) { offset ->
                    val from = offset * PAGE_SIZE
                    pages[startPage + offset] = bytes.subList(from, from + PAGE_SIZE)
                }
            }
            return DiagnosticSnapshot(pages)
        }
    }
}
