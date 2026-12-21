package com.wand.lighter.community

import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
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
    }

    @Test fun redirectsAndOtherClientErrorsAreRejectedNotRetried() {
        assertEquals(SubmitResult.Rejected, submitResultFor(301))
        assertEquals(SubmitResult.Rejected, submitResultFor(302))
        assertEquals(SubmitResult.Rejected, submitResultFor(403))
        assertEquals(SubmitResult.Rejected, submitResultFor(404))
        assertEquals(SubmitResult.RetryLater, submitResultFor(408))
        assertEquals(SubmitResult.RetryLater, submitResultFor(429))
    }

    @Test fun everyRequestSendsAFixedUserAgent() {
        val agents = java.util.Collections.synchronizedList(mutableListOf<String?>())
        val server = ServerSocket(0, 3, InetAddress.getLoopbackAddress())
        val worker = thread {
            repeat(3) {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    val headers = generateSequence { reader.readLine()?.takeIf { it.isNotEmpty() } }.toList()
                    agents.add(headers.firstOrNull { it.startsWith("User-Agent:", ignoreCase = true) }?.substringAfter(':')?.trim())
                    val length = headers.firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }?.substringAfter(':')?.trim()?.toInt() ?: 0
                    repeat(length) { reader.read() }
                    socket.getOutputStream().write("HTTP/1.1 204 No Content\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                }
            }
        }
        try {
            val api = HttpCommunityApi("http://127.0.0.1:${server.localPort}")
            api.submit(
                Observation(
                    id = "a", installId = "i", wandId = null, hi = 1, lo = 2, color = null, pattern = null,
                    vibrates = null, name = "n", note = null, observedOn = "2026-12-20", appVersion = "1", locale = "es",
                ),
            )
            api.forget("i")
            api.fetchCatalog(null)
            worker.join(5_000)
        } finally {
            server.close()
        }
        assertEquals(listOf("WandLighter", "WandLighter", "WandLighter"), agents.toList())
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

    @Test fun latestMapping() {
        assertEquals(LatestFetch.Updated("{}", "\"v2\""), latestResultFor(200, "{}", "\"v2\""))
        assertEquals(LatestFetch.NotModified, latestResultFor(304, "", null))
        assertEquals(LatestFetch.None, latestResultFor(204, "", null))
        assertEquals(LatestFetch.Failed, latestResultFor(500, "", null))
    }

    @Test fun smallBodyIsReadWhole() =
        assertEquals("{\"a\":1}", readSmallBody("{\"a\":1}".byteInputStream()))

    @Test fun bodyOverTheCapIsRejected() {
        assertEquals("a".repeat(4096), readSmallBody("a".repeat(4096).byteInputStream()))
        assertEquals(null, readSmallBody("a".repeat(4097).byteInputStream()))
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
