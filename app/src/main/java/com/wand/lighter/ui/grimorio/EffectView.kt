package com.wand.lighter.ui.grimorio

import com.wand.lighter.Hex
import com.wand.lighter.community.CommunityCatalog
import com.wand.lighter.spells.Spell
import com.wand.lighter.spells.SpellBook
import com.wand.lighter.spells.key

enum class LedMode { SEQUENCE, PULSE, ASYNC, STEADY, FLICK, IGNITE, OFF, UNKNOWN }

/** What the Grimorio screens show for one code: only what Miguel observed, nothing inferred. */
data class EffectView(
    val code: Int,
    val lo: Int,
    val name: String?,
    val colorId: String?,
    val patternId: String?,
    val vibrates: Boolean?,
    val note: String?,
    val favorite: Boolean,
    val fromCatalog: Boolean = false,
) {
    val described: Boolean get() = !name.isNullOrBlank() || colorId != null || patternId != null || vibrates != null
    val codeLabel: String get() = if (lo == 0x10) Hex.byte(code) else "${Hex.byte(code)}/${Hex.byte(lo)}"
}

private fun Spell?.toView(code: Int, lo: Int) = EffectView(
    code = code,
    lo = lo,
    name = this?.name?.takeIf { it.isNotBlank() },
    colorId = this?.observedColor,
    patternId = this?.observedPattern,
    vibrates = this?.vibrates,
    note = this?.note,
    favorite = this?.favorite ?: false,
)

/** Your own description wins; an undescribed code shows the catalog entry for the same (HI, LO), if any. */
private fun EffectView.orCatalog(catalog: CommunityCatalog?): EffectView {
    if (described) return this
    val c = catalog?.find(code, lo) ?: return this
    return copy(name = c.name, colorId = c.color, patternId = c.pattern, vibrates = c.vibrates, note = c.description, fromCatalog = true)
}

fun effectViewOf(book: SpellBook, code: Int, lo: Int, catalog: CommunityCatalog? = null): EffectView =
    book[code, lo].toView(code, lo).orCatalog(catalog)

private fun Spell.view(catalog: CommunityCatalog?) = toView(code, lo).orCatalog(catalog)

fun ledModeOf(view: EffectView): LedMode = when {
    view.colorId == "none" -> LedMode.OFF
    else -> when (view.patternId) {
        "steady" -> LedMode.STEADY
        "pulse" -> LedMode.PULSE
        "blink" -> LedMode.FLICK
        "sequence" -> LedMode.SEQUENCE
        "other" -> LedMode.ASYNC
        else -> LedMode.UNKNOWN
    }
}

fun swatchArgb(colorId: String?): Long? = when (colorId) {
    "red" -> 0xFFF09A9A
    "orange" -> 0xFFF0A582
    "yellow" -> 0xFFF2D36B
    "green" -> 0xFFA8D8A0
    "cyan" -> 0xFF8FD8E0
    "blue" -> 0xFF8FB6F4
    "purple" -> 0xFFC9A0F0
    "white" -> 0xFFFBF4E8
    "multicolor" -> 0xFFE6C584
    else -> null
}

private val newestFirst = compareByDescending<Spell> { it.lastCastMillis }.thenBy { it.code }

fun recentCasts(book: SpellBook, limit: Int, catalog: CommunityCatalog? = null): List<EffectView> =
    book.spells.values.filter { it.lastCastMillis != null }.sortedWith(newestFirst).take(limit).map { it.view(catalog) }

enum class CambiarGroup { FAVORITES, RECENT, DESCRIBED }

fun cambiarGroups(
    book: SpellBook,
    query: String,
    catalog: CommunityCatalog? = null,
    searchText: (EffectView) -> String,
): List<Pair<CambiarGroup, List<EffectView>>> {
    val q = query.trim().lowercase()
    fun matches(v: EffectView) = q.isEmpty() || q in searchText(v).lowercase() || q in v.codeLabel.lowercase()
    val all = book.spells.values
    val favorites = all.filter { it.favorite }.sortedBy { it.code }
    val recent = all.filter { !it.favorite && it.lastCastMillis != null }.sortedWith(newestFirst).take(20)
    val recentKeys = recent.map { it.key }.toSet()
    // Named spells pushed out of the recent list stay reachable here.
    val described = all.filter { !it.favorite && it.key !in recentKeys && it.isNamed }.sortedBy { it.code }
    return listOf(CambiarGroup.FAVORITES to favorites, CambiarGroup.RECENT to recent, CambiarGroup.DESCRIBED to described)
        .map { (group, spells) -> group to spells.map { it.view(catalog) }.filter(::matches) }
        .filter { it.second.isNotEmpty() }
}
