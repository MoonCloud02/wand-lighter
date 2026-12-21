package com.wand.lighter.ui.grimorio

import com.wand.lighter.community.CommunityCatalog
import com.wand.lighter.community.CommunityEffect
import com.wand.lighter.community.EffectKey
import com.wand.lighter.community.ShareStatus
import com.wand.lighter.spells.SpellBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotebookTest {
    private val empty = SpellBook(emptyMap())

    private fun keys(rows: List<NotebookRow>) = rows.map { it.view.code }

    @Test fun pendingIsBookPorDescribirNewestFirst() {
        val book = empty.recordCast(0x01, 0x10, 1).recordCast(0x02, 0x10, 2)
        val n = notebookOf(book, null, emptyMap(), sharing = false)
        assertEquals(listOf(0x02, 0x01), keys(n.pending))
        assertTrue(n.described.isEmpty())
    }

    @Test fun describedIncludesNeverCastAndSortsByCastThenDescribedAt() {
        val book = empty
            .recordCast(0xA0, 0x10, 5).describe(0xA0, 0x10, null, null, "red", null, null, atMillis = 6)
            .describe(0xB0, 0x10, null, null, "blue", null, null, atMillis = 9)
            .recordCast(0xC0, 0x10, 8).describe(0xC0, 0x10, "C", null)
        val n = notebookOf(book, null, emptyMap(), sharing = false)
        assertEquals(listOf(0xC0, 0xA0, 0xB0), keys(n.described))
        assertTrue(n.pending.isEmpty())
    }

    @Test fun statusOnlyWhenSharing() {
        val book = empty.recordCast(0xA0, 0x10, 5).describe(0xA0, 0x10, "A", null)
        val statuses = mapOf(EffectKey(0xA0, 0x10) to ShareStatus.SENT)
        assertEquals(ShareStatus.SENT, notebookOf(book, null, statuses, sharing = true).described.single().status)
        assertNull(notebookOf(book, null, statuses, sharing = false).described.single().status)
    }

    @Test fun rowCarriesConfirmation() {
        val book = empty.recordCast(0x01, 0x10, 1, confirmed = true)
        assertEquals(true, notebookOf(book, null, emptyMap(), sharing = false).pending.single().confirmed)
    }

    @Test fun describedRowTakesOnlyTheCatalogNameNotItsLook() {
        val catalog = CommunityCatalog(1, listOf(CommunityEffect(0x40, 0x10, "Blanco", null, "white", "sequence", true, 0)))
        val book = empty.recordCast(0x40, 0x10, 5).describe(0x40, 0x10, null, null, null, null, null, atMillis = 6)
        val v = notebookOf(book, catalog, emptyMap(), sharing = false).described.single().view
        assertEquals("Blanco", v.name)
        assertNull(v.colorId)
        assertNull(v.patternId)
        assertNull(v.vibrates)
    }
}
