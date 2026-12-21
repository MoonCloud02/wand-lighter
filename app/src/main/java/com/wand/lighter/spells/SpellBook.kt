package com.wand.lighter.spells

import kotlin.random.Random

data class Spell(
    val code: Int,
    val lo: Int = 0x10,
    val name: String? = null,
    val note: String? = null,
    val lastCastMillis: Long? = null,
    val observedColor: String? = null,
    val observedPattern: String? = null,
    val vibrates: Boolean? = null,
    val favorite: Boolean = false,
    val lastWandId: String? = null,
) {
    init {
        require(observedColor == null || observedColor in SpellMetadata.colorIds) { "Unknown observed color ID" }
        require(observedPattern == null || observedPattern in SpellMetadata.patternIds) { "Unknown observed pattern ID" }
    }

    val isNamed: Boolean get() = !name.isNullOrBlank()
}

object SpellMetadata {
    val colorIds: Set<String> = setOf("none", "red", "orange", "yellow", "green", "cyan", "blue", "purple", "white", "multicolor")
    val patternIds: Set<String> = setOf("steady", "pulse", "blink", "sequence", "other")
}

data class SpellBook(val spells: Map<Int, Spell>) {
    fun recordCast(code: Int, lo: Int, atMillis: Long, wandId: String? = null): SpellBook {
        require(code in 0..0xFF) { "Spell code must be a byte" }
        require(lo in 0..0xFF) { "Spell LO must be a byte" }
        val old = spells[code]
        return copy(spells = spells + (code to Spell(
            code = code,
            lo = lo,
            name = old?.name,
            note = old?.note,
            lastCastMillis = atMillis,
            observedColor = old?.observedColor,
            observedPattern = old?.observedPattern,
            vibrates = old?.vibrates,
            favorite = old?.favorite ?: false,
            lastWandId = wandId ?: old?.lastWandId,
        )))
    }

    fun describe(
        code: Int,
        name: String,
        note: String?,
        observedColor: String? = spells[code]?.observedColor,
        observedPattern: String? = spells[code]?.observedPattern,
        vibrates: Boolean? = spells[code]?.vibrates,
    ): SpellBook {
        require(code in 0..0xFF) { "Spell code must be a byte" }
        val old = spells[code]
        return copy(spells = spells + (code to Spell(
            code = code,
            lo = old?.lo ?: 0x10,
            name = name,
            note = note,
            lastCastMillis = old?.lastCastMillis,
            observedColor = observedColor,
            observedPattern = observedPattern,
            vibrates = vibrates,
            favorite = old?.favorite ?: false,
            lastWandId = old?.lastWandId,
        )))
    }

    fun toggleFavorite(code: Int, lo: Int): SpellBook {
        require(code in 0..0xFF) { "Spell code must be a byte" }
        require(lo in 0..0xFF) { "Spell LO must be a byte" }
        val old = spells[code] ?: Spell(code = code, lo = lo)
        val toggled = old.copy(favorite = !old.favorite)
        // An untouched code that stops being a favorite leaves no empty row behind.
        return if (toggled == Spell(code = code, lo = toggled.lo)) copy(spells = spells - code)
        else copy(spells = spells + (code to toggled))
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
