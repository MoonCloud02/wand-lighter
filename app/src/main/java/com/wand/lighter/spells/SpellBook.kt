package com.wand.lighter.spells

import kotlin.random.Random

data class Spell(
    val code: Int,
    val lo: Int = 0x10,
    val name: String? = null,
    val note: String? = null,
    val lastCastMillis: Long? = null,
) {
    val isNamed: Boolean get() = !name.isNullOrBlank()
}

data class SpellBook(val spells: Map<Int, Spell>) {
    fun recordCast(code: Int, lo: Int, atMillis: Long): SpellBook {
        require(code in 0..0xFF) { "Spell code must be a byte" }
        require(lo in 0..0xFF) { "Spell LO must be a byte" }
        val old = spells[code]
        return copy(spells = spells + (code to Spell(
            code = code,
            lo = lo,
            name = old?.name,
            note = old?.note,
            lastCastMillis = atMillis,
        )))
    }

    fun describe(code: Int, name: String, note: String?): SpellBook {
        require(code in 0..0xFF) { "Spell code must be a byte" }
        val old = spells[code]
        return copy(spells = spells + (code to Spell(
            code = code,
            lo = old?.lo ?: 0x10,
            name = name,
            note = note,
            lastCastMillis = old?.lastCastMillis,
        )))
    }

    fun porDescribir(): List<Spell> = spells.values
        .filter { it.lastCastMillis != null && !it.isNamed }
        .sortedWith(compareByDescending<Spell> { it.lastCastMillis }.thenBy { it.code })

    fun named(): List<Spell> = spells.values.filter { it.isNamed }.sortedBy { it.code }

    companion object {
        fun seed(name10: String, note10: String): SpellBook = SpellBook(
            mapOf(0x10 to Spell(code = 0x10, name = name10, note = note10))
        )
    }
}

fun surpriseCode(random: Random): Int = random.nextInt(256)
