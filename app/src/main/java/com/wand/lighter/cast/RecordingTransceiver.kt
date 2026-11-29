package com.wand.lighter.cast

import com.wand.lighter.Hex
import com.wand.lighter.Transceiver

data class LogEntry(val atMillis: Long, val label: String, val cmd: String, val resp: String?)

class RecordingTransceiver(private val inner: Transceiver, private val clock: () -> Long) : Transceiver {
    private val mutableEntries = mutableListOf<LogEntry>()
    val entries: List<LogEntry> get() = mutableEntries.toList()

    override fun send(cmd: ByteArray, label: String): ByteArray? {
        val response = try { inner.send(cmd, label) } catch (_: Exception) { null }
        mutableEntries += LogEntry(clock(), label, Hex.format(cmd), response?.let(Hex::format))
        return response
    }
}
