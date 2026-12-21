package com.wand.lighter.community

import org.junit.Assert.assertEquals
import org.junit.Test

class FakeCommunityApi(
    private val results: List<SubmitResult> = listOf(SubmitResult.Accepted),
    var catalog: CatalogFetch = CatalogFetch.Failed,
    var latest: LatestFetch = LatestFetch.Failed,
) : CommunityApi {
    val submitted = mutableListOf<String>()
    var lastEtag: String? = null
    var latestEtag: String? = null
    override fun submit(o: Observation): SubmitResult {
        val r = results.getOrElse(submitted.size) { results.last() }
        submitted.add(o.id)
        return r
    }
    override fun forget(installId: String) = true
    override fun fetchCatalog(etag: String?): CatalogFetch {
        lastEtag = etag
        return catalog
    }
    override fun fetchLatest(etag: String?): LatestFetch {
        latestEtag = etag
        return latest
    }
}

class ShareSenderTest {
    private fun obs(id: String, hi: Int) = Observation(
        id = id, installId = "i", wandId = null, hi = hi, lo = 1, color = null, pattern = null,
        vibrates = null, name = "n", note = null, observedOn = "2026-12-20", appVersion = "1", locale = "es",
    )

    private fun store(vararg his: Int) = CommunityStore(MemoryKeyValue()).also { s ->
        his.forEachIndexed { i, hi -> s.enqueue(obs("o${i + 1}", hi)) }
    }

    private fun sender(s: CommunityStore, api: CommunityApi, share: Boolean = true, seen: Boolean = true) =
        ShareSender(s, api, { share }, { seen })

    @Test fun acceptedMarksSentAndSendsTheNext() {
        val s = store(1, 2, 3)
        val api = FakeCommunityApi(listOf(SubmitResult.Accepted))
        assertEquals(SendRun.DONE, sender(s, api).run())
        assertEquals(listOf("o1", "o2", "o3"), api.submitted)
        assertEquals(mapOf(EffectKey(1, 1) to ShareStatus.SENT, EffectKey(2, 1) to ShareStatus.SENT, EffectKey(3, 1) to ShareStatus.SENT), s.statuses.value)
    }

    @Test fun retryLaterKeepsQueueAndAsksForRetry() {
        val s = store(1, 2)
        val api = FakeCommunityApi(listOf(SubmitResult.Accepted, SubmitResult.RetryLater))
        assertEquals(SendRun.RETRY, sender(s, api).run())
        assertEquals(listOf("o1", "o2"), api.submitted)
        assertEquals("o2", s.next()?.id)
        assertEquals(ShareStatus.QUEUED, s.statuses.value[EffectKey(2, 1)])
    }

    @Test fun shareOffClearsQueueWithoutSending() {
        val s = store(1, 2)
        val api = FakeCommunityApi(listOf(SubmitResult.Accepted))
        assertEquals(SendRun.DONE, sender(s, api, share = false).run())
        assertEquals(0, api.submitted.size)
        assertEquals(null, s.next())
    }

    @Test fun noticeNotSeenSendsNothingAndKeepsQueue() {
        val s = store(1)
        val api = FakeCommunityApi(listOf(SubmitResult.Accepted))
        assertEquals(SendRun.DONE, sender(s, api, seen = false).run())
        assertEquals(0, api.submitted.size)
        assertEquals("o1", s.next()?.id)
    }

    @Test fun sharingTurnedOffMidRunStopsBeforeTheNextSubmit() {
        val s = store(1, 2, 3)
        val api = FakeCommunityApi(listOf(SubmitResult.Accepted))
        var share = true
        val sender = ShareSender(s, object : CommunityApi by api {
            override fun submit(o: Observation): SubmitResult = api.submit(o).also { share = false }
        }, { share }, { true })
        assertEquals(SendRun.DONE, sender.run())
        assertEquals(listOf("o1"), api.submitted)
        assertEquals(null, s.next())
    }

    @Test fun rejectedFailsAloneAndTheRestContinue() {
        val s = store(1, 2, 3)
        val api = FakeCommunityApi(listOf(SubmitResult.Accepted, SubmitResult.Rejected, SubmitResult.Accepted))
        assertEquals(SendRun.DONE, sender(s, api).run())
        assertEquals(
            mapOf(EffectKey(1, 1) to ShareStatus.SENT, EffectKey(2, 1) to ShareStatus.FAILED, EffectKey(3, 1) to ShareStatus.SENT),
            s.statuses.value,
        )
    }
}
