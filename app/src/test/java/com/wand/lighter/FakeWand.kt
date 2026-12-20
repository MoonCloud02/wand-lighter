package com.wand.lighter

/** GET_VERSION real de la varita del autor (TagInfo, 2026-11-28): NTAG I2C plus 1k (clon). */
val WAND_VERSION = bytes(0x00, 0x04, 0x04, 0x05, 0x02, 0x02, 0x13, 0x03)

/** Respuesta de READ E3 (16 bytes = paginas E3..E6). PWD y PACK se leen como 00. */
fun configPages(auth0: Int, access: Int): ByteArray = bytes(
    0x00, 0x00, 0x00, auth0,   // E3: RFU RFU RFU AUTH0
    access, 0x00, 0x00, 0x00,  // E4: ACCESS RFU RFU RFU
    0x00, 0x00, 0x00, 0x00,    // E5: PWD
    0x00, 0x00, 0x00, 0x00,    // E6: PACK PACK RFU RFU
)

/**
 * Varita simulada. Como el chip real: tras cualquier comando fallido (NAK) queda en IDLE y ya no
 * responde nada hasta que se vuelva a acercar. Algunos telefonos devuelven el NAK como un byte
 * suelto en vez de lanzar excepcion: [nakAsByte] simula eso.
 */
class FakeWand(
    private val version: ByteArray? = WAND_VERSION,
    private val config: ByteArray? = configPages(auth0 = 0x04, access = 0x00),
    private val password: ByteArray = bytes(0xF2, 0x7E, 0xB9, 0xBB),
    private val pack: ByteArray = bytes(0x3F, 0xA5),
    private val nakAsByte: Boolean = false,
    /** Si no es null, el write numero n (desde 1) da NAK aunque haya auth. */
    private val nakWriteNumber: Int? = null,
    /** Permite responder lecturas de cualquier página para los diagnósticos. */
    private val readAnyPage: Boolean = false,
) : Transceiver {

    val sent = mutableListOf<String>()
    private var authenticated = false
    private var halted = false
    private var writes = 0

    override fun send(cmd: ByteArray, label: String): ByteArray? {
        sent += Hex.format(cmd)
        if (halted) return nak()
        val op = cmd[0].toInt() and 0xFF
        val resp: ByteArray? = when {
            op == 0x60 && cmd.size == 1 -> version
            op == 0x30 && cmd.size == 2 && (cmd[1].toInt() and 0xFF) == 0xE3 -> config
            op == 0x30 && cmd.size == 2 && (cmd[1].toInt() and 0xFF) in listOf(10, 14, 18) -> fixtureBlock(page = cmd[1].toInt() and 0xFF)
            op == 0x30 && cmd.size == 2 && readAnyPage -> ByteArray(16)
            op == 0x1B && cmd.size == 5 && cmd.copyOfRange(1, 5).contentEquals(password) -> {
                authenticated = true; pack
            }
            op == 0xA2 && cmd.size == 6 && authenticated && ++writes != nakWriteNumber -> bytes(0x0A)
            else -> null
        }
        return resp ?: nak()
    }

    private fun nak(): ByteArray? {
        halted = true
        return if (nakAsByte) bytes(0x00) else null
    }
}
