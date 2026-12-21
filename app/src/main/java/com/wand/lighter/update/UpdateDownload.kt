package com.wand.lighter.update

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface DownloadResult {
    data class Ok(val file: File) : DownloadResult
    data object NetError : DownloadResult
    data object Mismatch : DownloadResult
}

/** True only if exactly [expectedSize] bytes arrived and their SHA-256 equals [expectedSha256]. */
internal fun copyVerified(
    input: InputStream,
    out: OutputStream,
    expectedSize: Long,
    expectedSha256: String,
    onProgress: (Int) -> Unit,
    isCancelled: () -> Boolean,
): Boolean {
    val digest = MessageDigest.getInstance("SHA-256")
    val buf = ByteArray(8192)
    var total = 0L
    var last = -1
    onProgress(0)
    while (true) {
        if (isCancelled()) return false
        val n = input.read(buf)
        if (n < 0) break
        total += n
        if (total > expectedSize) return false
        digest.update(buf, 0, n)
        out.write(buf, 0, n)
        val pct = if (expectedSize > 0) (total * 100 / expectedSize).toInt() else 0
        if (pct != last) { last = pct; onProgress(pct) }
    }
    out.flush()
    if (total != expectedSize) return false
    return digest.digest().joinToString("") { "%02x".format(it) } == expectedSha256
}

/** The one place that names the downloaded file, so a cancel cleans up what a download writes. */
fun updateApkFile(dir: File, versionCode: Int): File = File(dir, "WandLighter-$versionCode.apk")

private const val CONNECT_TIMEOUT_MS = 10_000
private const val READ_TIMEOUT_MS = 30_000

/** Blocking; call off the main thread. Leaves only the verified file in [dir]. */
fun downloadRelease(
    release: AppRelease,
    dir: File,
    onProgress: (Int) -> Unit,
    isCancelled: () -> Boolean,
    /** Called with the open connection, so a cancel can disconnect it and free a blocked read. */
    onConnection: (HttpURLConnection) -> Unit = {},
): DownloadResult {
    if (!release.apkUrl.startsWith(AppReleaseJson.APK_PREFIX)) return DownloadResult.Mismatch
    dir.mkdirs()
    val target = updateApkFile(dir, release.versionCode)
    dir.listFiles()?.forEach { if (it != target) it.delete() }
    target.delete()
    var result: DownloadResult = DownloadResult.NetError
    try {
        val conn = URL(release.apkUrl).openConnection() as HttpURLConnection
        onConnection(conn)
        try {
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("User-Agent", "WandLighter")
            if (conn.responseCode != 200) return DownloadResult.NetError
            val length = conn.getHeaderField("Content-Length")?.toLongOrNull()
            if (length != null && length != release.size) {
                result = DownloadResult.Mismatch
                return result
            }
            val ok = conn.inputStream.use { input ->
                FileOutputStream(target).use { out ->
                    copyVerified(input, out, release.size, release.sha256, onProgress, isCancelled)
                }
            }
            result = if (ok) DownloadResult.Ok(target) else DownloadResult.Mismatch
        } finally {
            conn.disconnect()
        }
    } catch (_: IOException) {
        result = DownloadResult.NetError
    } finally {
        if (result !is DownloadResult.Ok) target.delete()
    }
    return result
}
