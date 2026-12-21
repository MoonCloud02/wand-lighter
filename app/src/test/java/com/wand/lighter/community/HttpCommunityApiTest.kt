package com.wand.lighter.community

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class HttpCommunityApiTest {
    @Test fun httpStatusMapping() {
        assertEquals(SubmitResult.Accepted, submitResultFor(202))
        assertEquals(SubmitResult.Rejected, submitResultFor(400))
        assertEquals(SubmitResult.Rejected, submitResultFor(413))
        assertEquals(SubmitResult.RetryLater, submitResultFor(429))
        assertEquals(SubmitResult.RetryLater, submitResultFor(500))
        assertEquals(SubmitResult.RetryLater, submitResultFor(503))
        assertEquals(SubmitResult.RetryLater, submitResultFor(302))
    }

    @Test fun forgetOnlyOn204() {
        assertEquals(true, forgetResultFor(204))
        assertEquals(false, forgetResultFor(200))
        assertEquals(false, forgetResultFor(500))
    }

    @Test fun catalogMapping() {
        assertEquals(CatalogFetch.Updated("{}", "\"v2\""), catalogResultFor(200, "{}", "\"v2\""))
        assertEquals(CatalogFetch.Updated("{}", null), catalogResultFor(200, "{}", null))
        assertEquals(CatalogFetch.NotModified, catalogResultFor(304, "", null))
        assertEquals(CatalogFetch.Failed, catalogResultFor(500, "", null))
        assertEquals(CatalogFetch.Failed, catalogResultFor(404, "", null))
    }

    @Test fun nonIoFailureIsTreatedAsNetworkFailure() {
        // file: URLs open a non-HTTP connection, so the cast in open() throws ClassCastException.
        val api = HttpCommunityApi("file:///wand-lighter-no-such-host")
        val o = Observation(
            id = "a", installId = "i", wandId = null, hi = 1, lo = 2, color = null, pattern = null,
            vibrates = null, name = "n", note = null, observedOn = "2026-12-20", appVersion = "1", locale = "es",
        )
        assertEquals(SubmitResult.RetryLater, api.submit(o))
        assertEquals(false, api.forget("i"))
        assertEquals(CatalogFetch.Failed, api.fetchCatalog(null))
    }

    @Test fun submitBodyWrapsObservationInArray() {
        val o = Observation(
            id = "a", installId = "i", wandId = null, hi = 1, lo = 2, color = null, pattern = null,
            vibrates = null, name = "n", note = null, observedOn = "2026-12-20", appVersion = "1", locale = "es",
        )
        val arr = JSONObject(submitBody(o)).getJSONArray("observations")
        assertEquals(1, arr.length())
        assertEquals(o.toJson().toString(), arr.getJSONObject(0).toString())
    }
}
