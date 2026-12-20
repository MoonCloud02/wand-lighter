package com.wand.lighter

sealed interface EpcResult {
    data class Valid(val value: String) : EpcResult
    data object Invalid : EpcResult
    data class ReadFailed(val page: Int) : EpcResult
}

object WandEpc {
    private val pattern = Regex("^0934[0-9A-Fa-f]{28}$")

    /** Solo READ: no requiere autenticación y nunca modifica la etiqueta. */
    fun read(t: Transceiver): EpcResult {
        val combined = ByteArray(48)
        for ((index, page) in listOf(10, 14, 18).withIndex()) {
            val response = try {
                t.send(byteArrayOf(0x30, page.toByte()), "READ EPC p${Hex.byte(page)}")
            } catch (_: Exception) {
                null
            }
            if (response == null || response.size != 16) return EpcResult.ReadFailed(page)
            response.copyInto(combined, index * 16)
        }
        val ascii = combined.copyOfRange(3, 35)
        if (ascii.any { (it.toInt() and 0xFF) > 0x7F }) return EpcResult.Invalid
        val value = String(ascii, Charsets.US_ASCII).uppercase(java.util.Locale.ROOT)
        return if (pattern.matches(value)) EpcResult.Valid(value) else EpcResult.Invalid
    }
}
