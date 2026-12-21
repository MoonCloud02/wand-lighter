package com.wand.lighter.ui.grimorio

import com.wand.lighter.community.CommunityCatalog
import com.wand.lighter.community.EffectKey
import com.wand.lighter.community.ShareStatus
import com.wand.lighter.spells.Spell
import com.wand.lighter.spells.SpellBook
import com.wand.lighter.spells.key

data class NotebookRow(val view: EffectView, val lastCastMillis: Long?, val confirmed: Boolean?, val status: ShareStatus?)

data class Notebook(val pending: List<NotebookRow>, val described: List<NotebookRow>)

fun notebookOf(book: SpellBook, catalog: CommunityCatalog?, statuses: Map<EffectKey, ShareStatus>, sharing: Boolean): Notebook {
    fun Spell.row(useCatalog: Boolean) = NotebookRow(
        view = if (useCatalog) effectViewOf(book, code, lo, catalog)
        // Described: look and summary are only what was observed; the catalog may only lend a name.
        else effectViewOf(book, code, lo).let { it.copy(name = it.name ?: catalog?.find(code, lo)?.name) },
        lastCastMillis = lastCastMillis,
        confirmed = lastConfirmed,
        status = if (sharing) statuses[key] else null,
    )
    val described = book.spells.values.filter { it.isDescribed }
        .sortedWith(
            compareBy<Spell> { it.lastCastMillis == null }
                .thenByDescending { it.lastCastMillis }
                .thenByDescending { it.describedAt }
                .thenBy { it.code },
        )
    return Notebook(book.porDescribir().map { it.row(true) }, described.map { it.row(false) })
}
