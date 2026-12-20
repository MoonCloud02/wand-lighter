package com.wand.lighter

import org.junit.Assert.*
import org.junit.Test

class WandEpcTest {
    private val epc = "09340404b06e7a0e1490000006250000"

    @Test fun readsAndNormalizesRealEpcWithoutAuthenticationOrWrites() {
        val sent = mutableListOf<String>()
        val result = WandEpc.read(Transceiver { cmd, _ ->
            sent += Hex.format(cmd)
            fixtureBlock(epc, cmd[1].toInt() and 0xFF)
        })
        assertEquals(EpcResult.Valid("09340404B06E7A0E1490000006250000"), result)
        assertEquals(listOf("30 0A", "30 0E", "30 12"), sent)
    }

    @Test fun rejectsWrongPrefixNonHexAndNonAscii() {
        for (bad in listOf("19340404b06e7a0e1490000006250000", "0934Z404b06e7a0e1490000006250000", "0934\u0080404b06e7a0e1490000006250000")) {
            assertEquals(EpcResult.Invalid, WandEpc.read(Transceiver { cmd, _ -> fixtureBlock(bad, cmd[1].toInt() and 0xFF) }))
        }
    }

    @Test fun stopsAtFailedPageAndRejectsTruncatedOrOversizedResponses() {
        for (response in listOf(null, byteArrayOf(0), ByteArray(15), ByteArray(17))) {
            val sent = mutableListOf<String>()
            val result = WandEpc.read(Transceiver { cmd, _ ->
                sent += Hex.format(cmd)
                if (cmd[1].toInt() == 14) response else fixtureBlock(epc, 10)
            })
            assertEquals(EpcResult.ReadFailed(14), result)
            assertEquals(listOf("30 0A", "30 0E"), sent)
        }
    }

    @Test fun thrownReadIsReportedWithoutTryingOtherPages() {
        var calls = 0
        val result = WandEpc.read(Transceiver { _, _ -> calls++; throw java.io.IOException("lost") })
        assertEquals(EpcResult.ReadFailed(10), result)
        assertEquals(1, calls)
    }
}

/** Literal memory layout: three leading NDEF text bytes, 32 ASCII EPC chars, trailing bytes. */
internal fun fixtureBlock(epc: String = "09340404b06e7a0e1490000006250000", page: Int): ByteArray {
    val data = ByteArray(48)
    epc.toByteArray(Charsets.ISO_8859_1).copyInto(data, 3)
    val start = when (page) { 10 -> 0; 14 -> 16; 18 -> 32; else -> error("Unexpected EPC page $page") }
    return data.copyOfRange(start, start + 16)
}
