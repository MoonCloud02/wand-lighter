package com.wand.lighter.ui

import com.wand.lighter.CommandField
import com.wand.lighter.CommandFields

/** string-array resource name holding one display name per value of each field. */
internal val commandFieldArrayNames: Map<CommandField, String> = mapOf(
    CommandField.TYPE to "command_type_names",
    CommandField.VIBRATION to "command_vibration_names",
    CommandField.BRIGHTNESS to "command_brightness_names",
    CommandField.COLOR to "command_color_names",
    CommandField.DURATION to "command_duration_names",
    CommandField.RESERVED to "command_reserved_names",
)

private val swatches = longArrayOf(
    0xFFF6E7C8, 0xFFFF8A80, 0xFF93B8F2, 0xFF8FE0A0, 0xFFF2D36B, 0xFF7EE0C6, 0xFFF5A3C7,
    0xFFE58BE5, 0xFFF4A76A, 0xFFDCB854, 0xFF86E1E6, 0xFFF7EBA8, 0xFFF8C9DA, 0xFFF8F4EE,
)

/** Approximate ARGB of a color value; null for 14 (IR, invisible) and 15 (no light). */
internal fun colorSwatchArgb(color: Int): Long? = swatches.getOrNull(color)

/** In waves (1) and flashes (3) the vibration bits only vibrate with a variant (bits 2–0 ≠ 0), as tested on the wand. */
internal fun showsVibrationHint(fields: CommandFields): Boolean =
    (fields.type == 1 || fields.type == 3) && fields.vibration != 0 && fields.reserved == 0

internal fun optionLabel(index: Int, name: String): String = "$index · $name"
