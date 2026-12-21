package com.wand.lighter.community

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommunityStoreTest {
    private fun obs(id: String, hi: Int = 0x89, lo: Int = 1) = Observation(
        id = id, installId = "i", wandId = null, hi = hi, lo = lo, color = null, pattern = null,
        vibrates = null, name = "n", note = null, observedOn = "2026-12-20", appVersion = "1", locale = "es",
    )

    @Test fun enqueueShowsQueuedForThatCode() {
        val s = CommunityStore(MemoryKeyValue())
        s.enqueue(obs("a"))
        assertEquals(mapOf(EffectKey(0x89, 1) to ShareStatus.QUEUED), s.statuses.value)
    }

    @Test fun nextIsTheOldest() {
        val s = CommunityStore(MemoryKeyValue())
        assertNull(s.next())
        s.enqueue(obs("a", 1)); s.enqueue(obs("b", 2))
        assertEquals("a", s.next()?.id)
        assertEquals("a", s.next()?.id)
    }

    @Test fun markSentRemovesFromQueueAndShowsSent() {
        val s = CommunityStore(MemoryKeyValue())
        s.enqueue(obs("a"))
        s.markSent(listOf("a"))
        assertNull(s.next())
        assertEquals(ShareStatus.SENT, s.statuses.value[EffectKey(0x89, 1)])
    }

    @Test fun olderSaveResultDoesNotOverwriteNewerStatus() {
        val s = CommunityStore(MemoryKeyValue())
        s.enqueue(obs("A")); s.enqueue(obs("B"))
        s.markSent(listOf("A"))
        assertEquals(ShareStatus.QUEUED, s.statuses.value[EffectKey(0x89, 1)])
        assertEquals("B", s.next()?.id)
    }

    @Test fun markFailedShowsFailedAndDoesNotRequeue() {
        val s = CommunityStore(MemoryKeyValue())
        s.enqueue(obs("a"))
        s.markFailed(listOf("a"))
        assertNull(s.next())
        assertEquals(ShareStatus.FAILED, s.statuses.value[EffectKey(0x89, 1)])
    }

    @Test fun clearQueueDropsPendingAndTheirQueuedStatuses() {
        val s = CommunityStore(MemoryKeyValue())
        s.enqueue(obs("a", 1)); s.enqueue(obs("b", 2))
        s.markSent(listOf("a"))
        s.clearQueue()
        assertNull(s.next())
        assertEquals(mapOf(EffectKey(1, 1) to ShareStatus.SENT), s.statuses.value)
    }

    @Test fun forgetAllEmptiesEverything() {
        val s = CommunityStore(MemoryKeyValue())
        s.enqueue(obs("a", 1)); s.enqueue(obs("b", 2))
        s.markSent(listOf("a"))
        s.forgetAll()
        assertNull(s.next())
        assertEquals(emptyMap<EffectKey, ShareStatus>(), s.statuses.value)
    }

    @Test fun stateSurvivesANewStoreOnTheSameKeyValue() {
        val kv = MemoryKeyValue()
        val s = CommunityStore(kv)
        s.enqueue(obs("a", 1)); s.enqueue(obs("b", 2))
        s.markSent(listOf("a"))
        val t = CommunityStore(kv)
        assertEquals("b", t.next()?.id)
        assertEquals(mapOf(EffectKey(1, 1) to ShareStatus.SENT, EffectKey(2, 1) to ShareStatus.QUEUED), t.statuses.value)
    }

    @Test fun corruptStoredJsonStartsEmpty() {
        val kv = MemoryKeyValue()
        kv.putString("queue", "{"); kv.putString("statuses", "[[")
        val s = CommunityStore(kv)
        assertNull(s.next())
        assertEquals(emptyMap<EffectKey, ShareStatus>(), s.statuses.value)
        s.enqueue(obs("a"))
        assertEquals("a", s.next()?.id)
    }

    @Test fun sameHiDifferentLoKeepSeparateStatuses() {
        val s = CommunityStore(MemoryKeyValue())
        s.enqueue(obs("a", 0x89, 0x90)); s.enqueue(obs("b", 0x89, 0x91))
        s.markSent(listOf("a"))
        assertEquals(
            mapOf(EffectKey(0x89, 0x90) to ShareStatus.SENT, EffectKey(0x89, 0x91) to ShareStatus.QUEUED),
            s.statuses.value,
        )
    }

    @Test fun forgetDropsOnlyThatEffectsStatus() {
        val kv = MemoryKeyValue()
        val s = CommunityStore(kv)
        s.enqueue(obs("a", 1)); s.enqueue(obs("b", 2))
        s.markSent(listOf("a", "b"))
        s.forget(EffectKey(1, 1))
        assertEquals(mapOf(EffectKey(2, 1) to ShareStatus.SENT), s.statuses.value)
        assertEquals(mapOf(EffectKey(2, 1) to ShareStatus.SENT), CommunityStore(kv).statuses.value)
    }

    @Test fun oldFormatStoredStatusesYieldNoStatusesWithoutCrashing() {
        val kv = MemoryKeyValue()
        kv.putString("statuses", "{\"137\":{\"id\":\"a\",\"status\":\"SENT\"}}")
        assertEquals(emptyMap<EffectKey, ShareStatus>(), CommunityStore(kv).statuses.value)
    }
}
