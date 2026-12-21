package com.wand.lighter

/**
 * Fields of the 16-bit wand command word HI:LO written to page 6 (`6E HI LO 11`).
 * Layout (bit 15 → 0): type(2) vibration(2) brightness(1) color(4) duration(4) reserved(3).
 * Color spans the byte boundary: bits 10–8 live in HI, bit 7 in LO.
 */
enum class CommandField(val bits: Int) {
    TYPE(2), VIBRATION(2), BRIGHTNESS(1), COLOR(4), DURATION(4), RESERVED(3);

    val size: Int get() = 1 shl bits
}

data class CommandFields(
    val type: Int,
    val vibration: Int,
    val brightness: Int,
    val color: Int,
    val duration: Int,
    val reserved: Int,
) {
    init {
        for (field in CommandField.values()) {
            val value = this[field]
            require(value in 0 until field.size) { "$field must be in 0..${field.size - 1}, was $value" }
        }
    }

    operator fun get(field: CommandField): Int = when (field) {
        CommandField.TYPE -> type
        CommandField.VIBRATION -> vibration
        CommandField.BRIGHTNESS -> brightness
        CommandField.COLOR -> color
        CommandField.DURATION -> duration
        CommandField.RESERVED -> reserved
    }

    fun with(field: CommandField, value: Int): CommandFields = when (field) {
        CommandField.TYPE -> copy(type = value)
        CommandField.VIBRATION -> copy(vibration = value)
        CommandField.BRIGHTNESS -> copy(brightness = value)
        CommandField.COLOR -> copy(color = value)
        CommandField.DURATION -> copy(duration = value)
        CommandField.RESERVED -> copy(reserved = value)
    }
}

object CommandWord {
    fun decode(hi: Int, lo: Int): CommandFields {
        require(hi in 0..0xFF) { "HI must be a byte, was $hi" }
        require(lo in 0..0xFF) { "LO must be a byte, was $lo" }
        return CommandFields(
            type = hi shr 6,
            vibration = (hi shr 4) and 3,
            brightness = (hi shr 3) and 1,
            color = ((hi and 7) shl 1) or (lo shr 7),
            duration = (lo shr 3) and 0xF,
            reserved = lo and 7,
        )
    }

    /** Returns HI to LO. */
    fun encode(fields: CommandFields): Pair<Int, Int> {
        val hi = (fields.type shl 6) or (fields.vibration shl 4) or (fields.brightness shl 3) or (fields.color shr 1)
        val lo = ((fields.color and 1) shl 7) or (fields.duration shl 3) or fields.reserved
        return hi to lo
    }

    fun withField(hi: Int, lo: Int, field: CommandField, value: Int): Pair<Int, Int> =
        encode(decode(hi, lo).with(field, value))
}

/** Bits 2–0 ≠ 0 picks a variant; then bits 6–3 stop being the duration and color the bottom two LED pairs. */
val CommandFields.hasVariant: Boolean get() = reserved != 0

/** With a variant, the bottom pairs follow the main color while bits 6–3 equal it. Nothing is stored: it is re-derived. */
val CommandFields.bottomLinked: Boolean get() = hasVariant && duration == color

/** Lab edits: turning a variant on links the bottom color to the top one, and a linked bottom follows the top color. */
fun CommandFields.edit(field: CommandField, value: Int): CommandFields {
    val next = with(field, value)
    return when {
        field == CommandField.RESERVED && !hasVariant && next.hasVariant -> next.copy(duration = next.color)
        field == CommandField.COLOR && bottomLinked -> next.copy(duration = value)
        else -> next
    }
}
