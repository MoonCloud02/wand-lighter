package com.wand.lighter.cast

import com.wand.lighter.AuthResult
import com.wand.lighter.BlockReason
import com.wand.lighter.PasswordSource
import com.wand.lighter.Transceiver
import com.wand.lighter.WandProtocol
import com.wand.lighter.EpcResult
import com.wand.lighter.WandEpc
import com.wand.lighter.Hex

sealed interface CastOutcome {
    data class Sent(val uid: String, val hi: Int, val lo: Int, val pack: String, val confirmed: Boolean, val epc: EpcResult? = null) : CastOutcome
    data class Blocked(val uid: String, val reason: BlockReason, val detail: String) : CastOutcome
    data class Rejected(val uid: String, val pwd: String) : CastOutcome
}

sealed interface DiagnosticOutcome {
    data class Done(val uid: String, val pack: String?, val epc: EpcResult? = null) : DiagnosticOutcome
    data class Partial(val uid: String, val failedPage: Int) : DiagnosticOutcome
    data class NoAuth(val uid: String, val reason: BlockReason, val detail: String) : DiagnosticOutcome
    data class Rejected(val uid: String, val pwd: String) : DiagnosticOutcome
}

object WandSession {
    fun cast(
        t: Transceiver, uid: ByteArray, source: PasswordSource, hi: Int, lo: Int,
        pauseAfterWriteMs: Long = 500,
        wait: (Long) -> Unit = { Thread.sleep(it) },
    ): CastOutcome {
        require(pauseAfterWriteMs in 0..5000) { "La pausa debe estar entre 0 y 5000 ms" }
        val uidHex = Hex.format(uid)
        return when (val auth = WandProtocol.authenticate(t, uid, source)) {
            is AuthResult.Blocked -> CastOutcome.Blocked(uidHex, auth.reason, auth.detail)
            is AuthResult.Rejected -> CastOutcome.Rejected(uidHex, Hex.format(auth.pwd))
            is AuthResult.Ok -> {
                val confirmed = WandProtocol.writeEffect(t, auth, hi, lo)
                wait(pauseAfterWriteMs)
                repeat(15) { t.send(byteArrayOf(0x30, 0x0A), "READ p0A") }
                val epc = WandEpc.read(t)
                CastOutcome.Sent(uidHex, hi, lo, Hex.format(auth.pack), confirmed, epc)
            }
        }
    }

    fun diagnose(t: Transceiver, uid: ByteArray, source: PasswordSource): DiagnosticOutcome {
        val uidHex = Hex.format(uid)
        for (page in 0x00..0x2C step 4) {
            val data = t.send(byteArrayOf(0x30, page.toByte()), "READ p${Hex.byte(page)}")
            if (data == null || data.size != 16) return DiagnosticOutcome.Partial(uidHex, page)
        }
        return when (val auth = WandProtocol.authenticate(t, uid, source)) {
            is AuthResult.Blocked -> DiagnosticOutcome.NoAuth(uidHex, auth.reason, auth.detail)
            is AuthResult.Rejected -> DiagnosticOutcome.Rejected(uidHex, Hex.format(auth.pwd))
            is AuthResult.Ok -> {
                for (page in listOf(0x30, 0x80, 0xE3, 0xE8)) {
                    val data = t.send(byteArrayOf(0x30, page.toByte()), "READ p${Hex.byte(page)}")
                    if (data == null || data.size != 16) return DiagnosticOutcome.Partial(uidHex, page)
                }
                DiagnosticOutcome.Done(uidHex, Hex.format(auth.pack), WandEpc.read(t))
            }
        }
    }
}
