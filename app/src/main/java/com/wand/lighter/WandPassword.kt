package com.wand.lighter

/**
 * Contraseña PWD_AUTH de la varita Gen 2, derivada del UID (metodo de external/Gen2Wand/Gen2PswdCalc.py):
 * se toman los ultimos 4 bytes del UID en orden inverso (uid[6], uid[5], uid[4], uid[3]) y se hace
 * XOR byte a byte con KEY. Para el UID 04:B0:6E:7A:0E:14:90 da F2 7E B9 BB (confirmado por el PACK).
 */
object WandPassword {
    val DEFAULT_KEY: ByteArray = byteArrayOf(0x62, 0x6A, 0xB7.toByte(), 0xC1.toByte())

    /** PACK esperado por el plugin oficial; no es una prueba criptográfica de originalidad. */
    fun expectedPack(uid: ByteArray): ByteArray {
        require(uid.size == 7) { "El UID debe tener 7 bytes (tiene ${uid.size})" }
        return byteArrayOf((uid[2].toInt() xor 0x51).toByte(), (uid[1].toInt() xor 0x15).toByte())
    }

    fun derive(uid: ByteArray, key: ByteArray = DEFAULT_KEY): ByteArray {
        require(uid.size == 7) { "El UID debe tener 7 bytes (tiene ${uid.size})" }
        require(key.size == 4) { "La KEY debe tener 4 bytes (tiene ${key.size})" }
        return ByteArray(4) { i -> (uid[6 - i].toInt() xor key[i].toInt()).toByte() }
    }
}
