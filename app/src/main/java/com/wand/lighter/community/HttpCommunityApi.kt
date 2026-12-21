package com.wand.lighter.community

import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject

internal fun submitBody(o: Observation): String =
    JSONObject().put("observations", JSONArray().put(o.toJson())).toString()

internal fun submitResultFor(code: Int): SubmitResult = when (code) {
    202 -> SubmitResult.Accepted
    408, 429 -> SubmitResult.RetryLater
    in 300..499 -> SubmitResult.Rejected
    else -> SubmitResult.RetryLater
}

internal fun forgetResultFor(code: Int): Boolean = code == 204

internal fun catalogResultFor(code: Int, body: String, etag: String?): CatalogFetch = when (code) {
    200 -> CatalogFetch.Updated(body, etag)
    304 -> CatalogFetch.NotModified
    else -> CatalogFetch.Failed
}

internal fun latestResultFor(code: Int, body: String, etag: String?): LatestFetch = when (code) {
    200 -> LatestFetch.Updated(body, etag)
    304 -> LatestFetch.NotModified
    204 -> LatestFetch.None
    else -> LatestFetch.Failed
}

private const val MAX_LATEST_BODY = 4096

/** A real /v1/app/latest body is about 400 bytes; anything past the cap is not one. */
internal fun readSmallBody(input: java.io.InputStream): String? {
    val bytes = input.readNBytesCompat(MAX_LATEST_BODY + 1)
    return if (bytes.size > MAX_LATEST_BODY) null else bytes.toString(Charsets.UTF_8)
}

private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(1024)
    while (out.size() < max) {
        val n = read(buf, 0, minOf(buf.size, max - out.size()))
        if (n < 0) break
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

class HttpCommunityApi(private val baseUrl: String = "https://wand.miguelluna.cloud") : CommunityApi {

    override fun submit(o: Observation): SubmitResult = try {
        submitResultFor(post("/v1/observations", submitBody(o)))
    } catch (_: Exception) {
        SubmitResult.RetryLater
    }

    override fun forget(installId: String): Boolean = try {
        forgetResultFor(post("/v1/observations/delete", JSONObject().put("installId", installId).toString()))
    } catch (_: Exception) {
        false
    }

    override fun fetchCatalog(etag: String?): CatalogFetch {
        var c: HttpURLConnection? = null
        return try {
            c = open("/v1/catalog")
            c.requestMethod = "GET"
            if (etag != null) c.setRequestProperty("If-None-Match", etag)
            val code = c.responseCode
            val body = if (code == 200) c.inputStream.use { it.readBytes() }.toString(Charsets.UTF_8) else ""
            catalogResultFor(code, body, c.getHeaderField("ETag"))
        } catch (_: Exception) {
            CatalogFetch.Failed
        } finally {
            c?.disconnect()
        }
    }

    override fun fetchLatest(etag: String?): LatestFetch {
        var c: HttpURLConnection? = null
        return try {
            c = open("/v1/app/latest")
            c.requestMethod = "GET"
            if (etag != null) c.setRequestProperty("If-None-Match", etag)
            val code = c.responseCode
            val body = if (code == 200) c.inputStream.use(::readSmallBody) else ""
            if (body == null) return LatestFetch.Failed
            latestResultFor(code, body, c.getHeaderField("ETag"))
        } catch (_: Exception) {
            LatestFetch.Failed
        } finally {
            c?.disconnect()
        }
    }

    private fun post(path: String, json: String): Int {
        val c = open(path)
        try {
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            c.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            return c.responseCode
        } finally {
            c.disconnect()
        }
    }

    private fun open(path: String): HttpURLConnection =
        (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            // The default agent names the device model and OS build.
            setRequestProperty("User-Agent", "WandLighter")
        }

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}
