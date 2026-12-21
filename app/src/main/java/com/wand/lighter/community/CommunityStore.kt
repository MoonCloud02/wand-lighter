package com.wand.lighter.community

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class ShareStatus { QUEUED, SENT, FAILED }

/** One effect: spell code (hi) plus the LO byte that changes what it does. */
data class EffectKey(val hi: Int, val lo: Int)

/** Persistent share queue plus the status of the last save of each spell code. Thread-safe. */
class CommunityStore(private val kv: KeyValueStore) {
    private data class Entry(val id: String, val status: ShareStatus)

    private val queue = mutableListOf<Observation>()
    private val entries = linkedMapOf<EffectKey, Entry>()
    private val _statuses = MutableStateFlow<Map<EffectKey, ShareStatus>>(emptyMap())
    val statuses: StateFlow<Map<EffectKey, ShareStatus>> = _statuses

    init {
        try {
            val arr = JSONArray(kv.getString(KEY_QUEUE) ?: "[]")
            val loaded = (0 until arr.length()).map { Observation.fromJson(arr.getJSONObject(it)) }
            queue.addAll(loaded)
        } catch (_: Exception) {
            queue.clear()
        }
        try {
            val o = JSONObject(kv.getString(KEY_STATUSES) ?: "{}")
            val loaded = linkedMapOf<EffectKey, Entry>()
            for (k in o.keys()) {
                val e = o.getJSONObject(k)
                val (hi, lo) = k.split(':').also { require(it.size == 2) }.map { it.toInt() }
                loaded[EffectKey(hi, lo)] = Entry(e.getString("id"), ShareStatus.valueOf(e.getString("status")))
            }
            entries.putAll(loaded)
        } catch (_: Exception) {
            entries.clear()
        }
        publish()
    }

    @Synchronized fun enqueue(o: Observation) {
        queue.add(o)
        entries[EffectKey(o.hi, o.lo)] = Entry(o.id, ShareStatus.QUEUED)
        persist()
    }

    @Synchronized fun next(): Observation? = queue.firstOrNull()

    @Synchronized fun markSent(ids: Collection<String>) = mark(ids, ShareStatus.SENT)

    @Synchronized fun markFailed(ids: Collection<String>) = mark(ids, ShareStatus.FAILED)

    @Synchronized fun clearQueue() {
        queue.clear()
        entries.entries.removeAll { it.value.status == ShareStatus.QUEUED }
        persist()
    }

    /** Drops the status of [key], e.g. after a save that was kept on the phone only. */
    @Synchronized fun forget(key: EffectKey) {
        if (entries.remove(key) != null) persist()
    }

    @Synchronized fun forgetAll() {
        queue.clear()
        entries.clear()
        persist()
    }

    private fun mark(ids: Collection<String>, status: ShareStatus) {
        queue.removeAll { it.id in ids }
        for ((code, e) in entries.toList()) if (e.id in ids) entries[code] = Entry(e.id, status)
        persist()
    }

    private fun persist() {
        kv.putString(KEY_QUEUE, JSONArray().also { a -> queue.forEach { a.put(it.toJson()) } }.toString())
        val o = JSONObject()
        for ((code, e) in entries) {
            o.put("${code.hi}:${code.lo}", JSONObject().put("id", e.id).put("status", e.status.name))
        }
        kv.putString(KEY_STATUSES, o.toString())
        publish()
    }

    private fun publish() {
        _statuses.value = entries.mapValues { it.value.status }
    }

    private companion object {
        const val KEY_QUEUE = "queue"
        const val KEY_STATUSES = "statuses"
    }
}
