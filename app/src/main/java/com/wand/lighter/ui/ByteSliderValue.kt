package com.wand.lighter.ui

import com.wand.lighter.spells.SpellBook
import kotlin.math.roundToInt

internal fun sliderByte(value: Float): Int = value.roundToInt().coerceIn(0, 0xFF)

internal fun stepByte(value: Int, delta: Int): Int = (value + delta).coerceIn(0, 0xFF)

internal fun adjacentSameColorCode(book: SpellBook, code: Int, lo: Int, direction: Int): Int? {
    require(direction == -1 || direction == 1) { "Direction must be -1 or 1" }
    val color = book.spells[code]
        ?.takeIf { it.lo == lo }
        ?.observedColor
        ?: return null
    val matches = book.spells.values
        .asSequence()
        .filter { it.code != code && it.lo == lo && it.observedColor == color }
        .map { it.code }
        .sorted()
        .toList()
    if (matches.isEmpty()) return null

    return if (direction > 0) {
        matches.firstOrNull { it > code } ?: matches.first()
    } else {
        matches.lastOrNull { it < code } ?: matches.last()
    }
}
