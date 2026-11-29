package com.wand.lighter.ui

import kotlin.math.roundToInt

internal fun sliderByte(value: Float): Int = value.roundToInt().coerceIn(0, 0xFF)
