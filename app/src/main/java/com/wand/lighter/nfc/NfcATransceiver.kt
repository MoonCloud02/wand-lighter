package com.wand.lighter.nfc

import android.nfc.tech.NfcA
import android.nfc.TagLostException
import com.wand.lighter.Transceiver

class NfcATransceiver(private val nfca: NfcA) : Transceiver {
    @Volatile var tagLost: Boolean = false
        private set

    override fun send(cmd: ByteArray, label: String): ByteArray? = try {
        nfca.transceive(cmd)
    } catch (_: TagLostException) {
        tagLost = true
        null
    } catch (_: Exception) {
        null
    }
}
