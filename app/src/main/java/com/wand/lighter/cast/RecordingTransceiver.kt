package com.wand.lighter.cast

import com.wand.lighter.Hex
import com.wand.lighter.Transceiver

data class LogEntry(val atMillis: Long, val label: String, val cmd: String, val resp: String?)

class RecordingTransceiver(private val inner: Transceiver, private val clock: () -> Long) : Transceiver {
    private val mutableEntries = mutableListOf<LogEntry>()
    val entries: List<LogEntry> get() = mutableEntries.toList()

    /** Evento local separado del tráfico NFC; nunca contiene identidad en la etiqueta. */
    fun recordEpc(result: com.wand.lighter.EpcResult) {
        val response = when (result) {
            is com.wand.lighter.EpcResult.Valid -> result.value
            com.wand.lighter.EpcResult.Invalid -> "INVALID"
            is com.wand.lighter.EpcResult.ReadFailed -> "READ_FAILED p${Hex.byte(result.page)}"
        }
        mutableEntries += LogEntry(clock(), "EPC validation", "EPC", response)
    }

    override fun send(cmd: ByteArray, label: String): ByteArray? {
        val response = try { inner.send(cmd, label) } catch (_: Exception) { null }
        mutableEntries += LogEntry(clock(), label, Hex.format(cmd), response?.let(Hex::format))
        return response
    }
}
