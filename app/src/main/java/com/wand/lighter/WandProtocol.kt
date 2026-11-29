package com.wand.lighter

/** Envia un comando NFC-A crudo. Devuelve la respuesta, o null si fallo (NAK, timeout, tag perdido). */
fun interface Transceiver {
    fun send(cmd: ByteArray, label: String): ByteArray?
}

/** De donde sale la contraseña de 4 bytes para PWD_AUTH. */
sealed class PasswordSource {
    /** Derivada del UID escaneado con [WandPassword.derive] y esta KEY. */
    class FromUid(val key: ByteArray) : PasswordSource()
    /** Contraseña fija escrita a mano. */
    class Fixed(val pwd: ByteArray) : PasswordSource()
}

/** Bytes de configuracion leidos de la pagina E3 (AUTH0) y E4 (ACCESS) del NTAG I2C plus. */
class TagConfig(val auth0: Int, val access: Int) {
    /** Intentos fallidos de PWD_AUTH permitidos: 0 = ilimitados; n>0 = bloqueo permanente tras 2^n fallos. */
    val authLim: Int get() = access and 0x07
}

sealed class AuthResult {
    /** PWD_AUTH aceptado. Es la unica llave para [WandProtocol.writeEffect]. */
    class Ok(val pwd: ByteArray, val pack: ByteArray, val config: TagConfig) : AuthResult()
    /** No se envio PWD_AUTH: una comprobacion de seguridad lo impidio. */
    class Blocked(val reason: String) : AuthResult()
    /** Se envio PWD_AUTH y la varita no lo acepto. */
    class Rejected(val pwd: ByteArray, val config: TagConfig) : AuthResult()
}

/**
 * Protocolo de la varita Gen 2 en modo seguro:
 *  - Antes de PWD_AUTH solo se envian comandos de lectura (GET_VERSION, READ E3).
 *  - No se intenta PWD_AUTH si el chip no es el conocido o si limita los intentos (AUTHLIM != 0),
 *    porque una contraseña equivocada contaria para un bloqueo permanente.
 *  - La unica escritura posible es la pagina 6, y solo con un [AuthResult.Ok] en la mano.
 */
object WandProtocol {

    /** Respuestas de GET_VERSION confirmadas en varitas Gen 2. Agregar aqui solo versiones verificadas. */
    private val KNOWN_VERSIONS: List<ByteArray> = listOf(
        // NTAG I2C plus 1k (NT3H2111), clon. Varita del autor, TagInfo 2026-11-28.
        byteArrayOf(0x00, 0x04, 0x04, 0x05, 0x02, 0x02, 0x13, 0x03),
    )

    private const val CONFIG_PAGE = 0xE3
    private const val EFFECT_PAGE: Byte = 0x06
    private const val ACK: Byte = 0x0A

    fun authenticate(t: Transceiver, uid: ByteArray, source: PasswordSource): AuthResult {
        val pwd = when (source) {
            is PasswordSource.Fixed -> source.pwd
            is PasswordSource.FromUid -> {
                if (uid.size != 7) {
                    return AuthResult.Blocked("El UID tiene ${uid.size} bytes y se esperaban 7: no es una varita Gen 2.")
                }
                WandPassword.derive(uid, source.key)
            }
        }
        require(pwd.size == 4) { "La contraseña debe tener 4 bytes" }

        val version = t.send(byteArrayOf(0x60), "GET_VERSION")
            ?: return AuthResult.Blocked("El tag no respondio a GET_VERSION. No se intento la contraseña.")
        if (KNOWN_VERSIONS.none { it.contentEquals(version) }) {
            return AuthResult.Blocked(
                "Chip no reconocido (GET_VERSION = ${Hex.format(version)}): no parece una varita Gen 2. " +
                    "No se intento la contraseña."
            )
        }

        val cfg = t.send(byteArrayOf(0x30, CONFIG_PAGE.toByte()), "READ pE3 (config)")
        if (cfg == null || cfg.size < 5) {
            return AuthResult.Blocked("No se pudo leer la configuracion (pagina E3). No se intento la contraseña.")
        }
        val config = TagConfig(auth0 = cfg[3].toInt() and 0xFF, access = cfg[4].toInt() and 0xFF)
        if (config.authLim != 0) {
            return AuthResult.Blocked(
                "Esta varita limita los intentos de contraseña (AUTHLIM=${config.authLim}): " +
                    "una contraseña equivocada podria bloquearla para siempre. No se intento."
            )
        }

        val pack = t.send(byteArrayOf(0x1B, pwd[0], pwd[1], pwd[2], pwd[3]), "PWD_AUTH")
        return if (pack != null && pack.size == 2) AuthResult.Ok(pwd, pack, config)
        else AuthResult.Rejected(pwd, config)
    }

    /**
     * Escribe la base y luego el efecto (HI, LO) en la pagina 6. Devuelve true si el write del
     * efecto dio ACK. El efecto se manda aunque la base no confirme: hay telefonos que no reportan
     * el ACK de 4 bits, y el segundo write es inocuo (misma pagina; sin auth da NAK).
     * [auth] no se lee: exigirlo hace imposible llamar a esto sin un PWD_AUTH aceptado.
     */
    fun writeEffect(t: Transceiver, @Suppress("UNUSED_PARAMETER") auth: AuthResult.Ok, hi: Int, lo: Int): Boolean {
        require(hi in 0..0xFF && lo in 0..0xFF) { "HI y LO deben estar entre 00 y FF" }
        writePage6(t, 0x00, 0x00, "WRITE p6 base")
        return writePage6(t, hi.toByte(), lo.toByte(), "WRITE p6 efecto")
    }

    /** Unico constructor de comandos WRITE (A2) de la app: la pagina va fija en 6. */
    private fun writePage6(t: Transceiver, hi: Byte, lo: Byte, label: String): Boolean {
        val resp = t.send(byteArrayOf(0xA2.toByte(), EFFECT_PAGE, 0x6E, hi, lo, 0x11), label)
        return resp != null && resp.size == 1 && resp[0] == ACK
    }
}
