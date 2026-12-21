package com.wand.lighter.update

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateDownloadTest {
    private val data = ByteArray(100_000) { (it % 251).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(data)
        .joinToString("") { "%02x".format(it) }

    private fun run(
        input: InputStream = ByteArrayInputStream(data),
        size: Long = data.size.toLong(),
        hash: String = sha,
        progress: (Int) -> Unit = {},
        cancelled: () -> Boolean = { false },
    ) = copyVerified(input, ByteArrayOutputStream(), size, hash, progress, cancelled)

    @Test fun exactBytesAndShaPass() {
        assertTrue(run())
    }

    @Test fun wrongShaFails() {
        assertFalse(run(hash = "0".repeat(64)))
    }

    @Test fun shortStreamFails() {
        assertFalse(run(size = data.size + 1L))
    }

    @Test fun longStreamStopsAtSizePlusOneAndFails() {
        var read = 0L
        val counting = object : InputStream() {
            override fun read(): Int = 1.also { read++ }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val n = minOf(len, 4096)
                java.util.Arrays.fill(b, off, off + n, 1)
                read += n
                return n
            }
        }
        assertFalse(run(input = counting, size = 10_000, hash = sha))
        assertTrue("read $read", read <= 10_000 + 4096)
    }

    @Test fun cancelStopsAndFails() {
        var calls = 0
        assertFalse(run(cancelled = { ++calls > 2 }))
    }

    @Test fun progressEndsAt100() {
        val seen = mutableListOf<Int>()
        assertTrue(run(progress = { seen += it }))
        assertEquals(100, seen.last())
        assertTrue(seen.all { it in 0..100 })
        assertEquals(seen.sorted(), seen)
    }
}
