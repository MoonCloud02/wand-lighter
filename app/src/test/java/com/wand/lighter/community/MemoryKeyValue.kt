package com.wand.lighter.community

class MemoryKeyValue : KeyValueStore {
    val map = mutableMapOf<String, Any>()
    override fun getString(key: String): String? = map[key] as? String
    override fun putString(key: String, value: String?) { if (value == null) map.remove(key) else map[key] = value }
    override fun getLong(key: String): Long? = map[key] as? Long
    override fun putLong(key: String, value: Long?) { if (value == null) map.remove(key) else map[key] = value }
}
