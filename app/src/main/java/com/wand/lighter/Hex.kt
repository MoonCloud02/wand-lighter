package com.wand.lighter

object Hex {
    private val SEPARATORS = Regex("[\\s:\\-]")
    private val HEX_ONLY = Regex("[0-9A-Fa-f]*")

    /** "62 6A:b7-C1" -> 4 bytes. Devuelve null si no son exactamente [expectedLen] bytes hex. */
    fun parse(text: String, expectedLen: Int): ByteArray? {
        val clean = text.replace(SEPARATORS, "")
        if (clean.length != expectedLen * 2 || !HEX_ONLY.matches(clean)) return null
        return ByteArray(expectedLen) { clean.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }

    fun format(b: ByteArray): String = b.joinToString(" ") { String.format("%02X", it) }

    fun byte(v: Int): String = String.format("%02X", v and 0xFF)
}
