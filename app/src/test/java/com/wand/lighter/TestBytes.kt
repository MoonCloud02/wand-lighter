package com.wand.lighter

/** Construye un ByteArray a partir de enteros 0..255 escritos en hex en los tests. */
fun bytes(vararg v: Int): ByteArray = ByteArray(v.size) { v[it].toByte() }
