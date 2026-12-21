package com.wand.lighter.ui.grimorio

import com.wand.lighter.community.CommunityCatalog
import com.wand.lighter.spells.SpellBook
import com.wand.lighter.spells.SpellMetadata

private val byShownName = compareBy<EffectView>({ (it.name ?: it.codeLabel).lowercase() }, { it.code }, { it.lo })

/** Every catalog entry plus your named effects the catalog lacks, one row per (HI, LO). */
fun collection(book: SpellBook, catalog: CommunityCatalog?): List<EffectView> {
    val listed = catalog?.effects.orEmpty().map { effectViewOf(book, it.hi, it.lo, catalog) }
    val own = book.spells.values.filter { it.isNamed && catalog?.find(it.code, it.lo) == null }
        .map { effectViewOf(book, it.code, it.lo, catalog) }
    return (listed + own).distinctBy { it.code to it.lo }.sortedWith(byShownName)
}

fun favoriteViews(book: SpellBook, catalog: CommunityCatalog?): List<EffectView> =
    book.spells.values.filter { it.favorite }.map { effectViewOf(book, it.code, it.lo, catalog) }.sortedWith(byShownName)

data class CollectionFilter(val query: String = "", val colorId: String? = null, val vibratesOnly: Boolean = false) {
    val active: Boolean get() = query.isNotBlank() || colorId != null || vibratesOnly
}

fun List<EffectView>.filtered(f: CollectionFilter, searchText: (EffectView) -> String): List<EffectView> {
    val q = f.query.trim().lowercase()
    return filter { v ->
        (q.isEmpty() || q in searchText(v).lowercase() || q in v.codeLabel.lowercase()) &&
            (f.colorId == null || v.colorId == f.colorId) &&
            (!f.vibratesOnly || v.vibrates == true)
    }
}

fun presentColors(views: List<EffectView>): List<String> {
    val present = views.mapNotNull { it.colorId }.toSet()
    return SpellMetadata.colorIds.filter { it in present }
}
