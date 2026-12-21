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
    class Blocked(val reason: BlockReason, val detail: String = "") : AuthResult()
    /** Se envio PWD_AUTH y la varita no lo acepto. */
    class Rejected(val pwd: ByteArray, val config: TagConfig) : AuthResult()
}

/** Motivo estable y tipado por el que se impidió autenticar. */
enum class BlockReason { UID_LENGTH, NO_VERSION, UNKNOWN_CHIP, NO_CONFIG, AUTH_LIMITED }

/**
 * Protocolo de la varita Gen 2 en modo seguro:
 *  - Antes de PWD_AUTH solo se envian comandos de lectura (GET_VERSION, READ E3).
 *  - No se intenta PWD_AUTH si el chip no es un NTAG I2C plus o si limita los intentos (AUTHLIM != 0),
 *    porque una contraseña equivocada contaria para un bloqueo permanente.
 *  - La unica escritura posible es la pagina 6, y solo con un [AuthResult.Ok] en la mano.
 */
object WandProtocol {

    /**
     * Cualquier NTAG I2C plus (NXP, NTAG, subtipo I2C, versión menor 02 = plus), de cualquier tamaño.
     * Solo en esa familia la configuración con AUTHLIM está en E3/E4, así que el control de intentos sigue valiendo.
     */
    private fun isNtagI2cPlus(v: ByteArray): Boolean =
        v.size == 8 && v[1] == 0x04.toByte() && v[2] == 0x04.toByte() && v[3] == 0x05.toByte() && v[5] == 0x02.toByte()

    private const val CONFIG_PAGE = 0xE3
    private const val EFFECT_PAGE: Byte = 0x06
    private const val ACK: Byte = 0x0A

    fun authenticate(t: Transceiver, uid: ByteArray, source: PasswordSource): AuthResult {
        val pwd = when (source) {
            is PasswordSource.Fixed -> source.pwd
            is PasswordSource.FromUid -> {
                if (uid.size != 7) {
                    return AuthResult.Blocked(BlockReason.UID_LENGTH, uid.size.toString())
                }
                WandPassword.derive(uid, source.key)
            }
        }
        require(pwd.size == 4) { "La contraseña debe tener 4 bytes" }

        val version = t.send(byteArrayOf(0x60), "GET_VERSION")
            ?: return AuthResult.Blocked(BlockReason.NO_VERSION)
        if (!isNtagI2cPlus(version)) {
            return AuthResult.Blocked(BlockReason.UNKNOWN_CHIP, Hex.format(version))
        }

        val cfg = t.send(byteArrayOf(0x30, CONFIG_PAGE.toByte()), "READ pE3 (config)")
        if (cfg == null || cfg.size < 5) {
            return AuthResult.Blocked(BlockReason.NO_CONFIG)
        }
        val config = TagConfig(auth0 = cfg[3].toInt() and 0xFF, access = cfg[4].toInt() and 0xFF)
        if (config.authLim != 0) {
            return AuthResult.Blocked(BlockReason.AUTH_LIMITED, Hex.byte(config.authLim))
        }

        val pack = t.send(byteArrayOf(0x1B, pwd[0], pwd[1], pwd[2], pwd[3]), "PWD_AUTH")
        val packMatches = pack != null && pack.size == 2 &&
            (source is PasswordSource.Fixed || pack.contentEquals(WandPassword.expectedPack(uid)))
        return if (packMatches) AuthResult.Ok(pwd, pack!!, config)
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
        val (base, effect) = effectWrites(hi, lo)
        writePage6(t, base, "WRITE p6 base")
        return writePage6(t, effect, "WRITE p6 efecto")
    }

    /** Las escrituras de [writeEffect], en orden: base 00 00 y luego el efecto. */
    fun effectWrites(hi: Int, lo: Int): List<ByteArray> = listOf(page6Write(0, 0), page6Write(hi, lo))

    /** Unico constructor de comandos WRITE (A2) de la app: la pagina va fija en 6. */
    fun page6Write(hi: Int, lo: Int): ByteArray {
        require(hi in 0..0xFF && lo in 0..0xFF) { "HI y LO deben estar entre 00 y FF" }
        return byteArrayOf(0xA2.toByte(), EFFECT_PAGE, 0x6E, hi.toByte(), lo.toByte(), 0x11)
    }

    private fun writePage6(t: Transceiver, command: ByteArray, label: String): Boolean {
        val resp = t.send(command, label)
        return resp != null && resp.size == 1 && resp[0] == ACK
    }
}
