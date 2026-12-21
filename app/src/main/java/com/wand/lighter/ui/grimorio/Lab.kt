package com.wand.lighter.ui.grimorio

import com.wand.lighter.CommandField
import com.wand.lighter.spells.Spell
import com.wand.lighter.spells.SpellBook

/** Effects cast since the Laboratorio opened at [sinceMillis], newest first. */
fun labSession(book: SpellBook, sinceMillis: Long): List<Spell> = book.spells.values
    .filter { (it.lastCastMillis ?: return@filter false) >= sinceMillis }
    .sortedWith(compareByDescending<Spell> { it.lastCastMillis }.thenBy { it.code }.thenBy { it.lo })

/** One field of the command word, its bits from most to least significant (each 0 or 1). */
data class BitGroup(val field: CommandField, val bits: List<Int>)

fun bitGroups(hi: Int, lo: Int): List<BitGroup> {
    val word = (hi shl 8) or lo
    var top = 15
    return CommandField.entries.map { f ->
        BitGroup(f, (0 until f.bits).map { i -> (word shr (top - i)) and 1 }).also { top -= f.bits }
    }
}
