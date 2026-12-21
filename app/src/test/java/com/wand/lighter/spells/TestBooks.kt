package com.wand.lighter.spells

import com.wand.lighter.community.EffectKey

/** Test fixture: a book holding one named 10/10 spell. */
fun seededBook(name: String, note: String) = SpellBook(mapOf(EffectKey(0x10, 0x10) to Spell(code = 0x10, name = name, note = note)))
