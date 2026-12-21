package com.wand.lighter.spells

import com.wand.lighter.community.EffectKey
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
    val describedAt: Long? = null,
    val lastConfirmed: Boolean? = null,
) {
    init {
        require(observedColor == null || observedColor in SpellMetadata.colorIds) { "Unknown observed color ID" }
        require(observedPattern == null || observedPattern in SpellMetadata.patternIds) { "Unknown observed pattern ID" }
    }

    val isNamed: Boolean get() = !name.isNullOrBlank()
    /** Described on purpose (even without a name), or named by an older version. */
    val isDescribed: Boolean get() = describedAt != null || isNamed
}

val Spell.key: EffectKey get() = EffectKey(code, lo)

object SpellMetadata {
    val colorIds: Set<String> = setOf("none", "red", "orange", "yellow", "green", "cyan", "blue", "purple", "white", "multicolor")
    val patternIds: Set<String> = setOf("steady", "pulse", "blink", "sequence", "other")
}

/** One entry per (HI, LO): the LO changes the effect, so `88/10` and `88/90` are separate. */
data class SpellBook(val spells: Map<EffectKey, Spell>) {
    operator fun get(code: Int, lo: Int): Spell? = spells[EffectKey(code, lo)]

    fun recordCast(code: Int, lo: Int, atMillis: Long, wandId: String? = null, confirmed: Boolean? = null): SpellBook {
        require(code in 0..0xFF) { "Spell code must be a byte" }
        require(lo in 0..0xFF) { "Spell LO must be a byte" }
        val old = this[code, lo]
        return copy(spells = spells + (EffectKey(code, lo) to Spell(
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
            describedAt = old?.describedAt,
            lastConfirmed = confirmed ?: old?.lastConfirmed,
        )))
    }

    fun describe(
        code: Int,
        lo: Int,
        name: String?,
        note: String?,
        observedColor: String? = this[code, lo]?.observedColor,
        observedPattern: String? = this[code, lo]?.observedPattern,
        vibrates: Boolean? = this[code, lo]?.vibrates,
        atMillis: Long? = null,
    ): SpellBook {
        require(code in 0..0xFF) { "Spell code must be a byte" }
        require(lo in 0..0xFF) { "Spell LO must be a byte" }
        val old = this[code, lo]
        return copy(spells = spells + (EffectKey(code, lo) to Spell(
            code = code,
            lo = lo,
            name = name?.takeIf { it.isNotBlank() },
            note = note,
            lastCastMillis = old?.lastCastMillis,
            observedColor = observedColor,
            observedPattern = observedPattern,
            vibrates = vibrates,
            favorite = old?.favorite ?: false,
            lastWandId = old?.lastWandId,
            describedAt = atMillis ?: old?.describedAt,
            lastConfirmed = old?.lastConfirmed,
        )))
    }

    fun toggleFavorite(code: Int, lo: Int): SpellBook {
        require(code in 0..0xFF) { "Spell code must be a byte" }
        require(lo in 0..0xFF) { "Spell LO must be a byte" }
        val key = EffectKey(code, lo)
        val old = spells[key] ?: Spell(code = code, lo = lo)
        val toggled = old.copy(favorite = !old.favorite)
        // An untouched code that stops being a favorite leaves no empty row behind.
        return if (toggled == Spell(code = code, lo = lo)) copy(spells = spells - key)
        else copy(spells = spells + (key to toggled))
    }

    fun porDescribir(): List<Spell> = spells.values
        .filter { it.lastCastMillis != null && !it.isDescribed }
        .sortedWith(compareByDescending<Spell> { it.lastCastMillis }.thenBy { it.code })

    fun named(): List<Spell> = spells.values.filter { it.isNamed }.sortedBy { it.code }

    /** Older versions seeded 10/10 with a generic name; drop that text unless edited, so the catalog describes 10/10. */
    fun withoutUntouchedSeed(): SpellBook {
        val s = this[0x10, 0x10] ?: return this
        val untouched = s.name in SEED_NAMES && s.note in SEED_NOTES &&
            s.observedColor == null && s.observedPattern == null && s.vibrates == null
        if (!untouched) return this
        val cleared = s.copy(name = null, note = null)
        return SpellBook(if (cleared == Spell(code = 0x10, lo = 0x10)) spells - s.key else spells + (s.key to cleared))
    }

    companion object {
        val EMPTY = SpellBook(emptyMap())
        private val SEED_NAMES = setOf("Patrón con vibración", "Pattern with vibration")
        private val SEED_NOTES = setOf("Patrón de luz y vibración", "A light pattern with vibration")
    }
}

fun surpriseCode(random: Random): Int = random.nextInt(256)
