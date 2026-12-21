package com.wand.lighter.community

import com.wand.lighter.Hex
import java.util.UUID

/** Random identifiers only: nothing sent to the server is derived from a UID. */
class CommunityIds(
    private val kv: KeyValueStore,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    fun installId(): String = kv.getString(INSTALL_KEY) ?: newId().also { kv.putString(INSTALL_KEY, it) }

    fun wandIdFor(uid: ByteArray): String {
        val key = WAND_PREFIX + Hex.format(uid).replace(" ", "").uppercase()
        return kv.getString(key) ?: newId().also { kv.putString(key, it) }
    }

    private companion object {
        const val INSTALL_KEY = "installId"
        const val WAND_PREFIX = "wand."
    }
}
