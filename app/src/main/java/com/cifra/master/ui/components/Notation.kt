package com.cifra.master.ui.components

import com.cifra.master.data.ChordNotation
import com.cifra.master.music.Chord

/** Exibe a cifra conforme a notação preferida (brasileira ou americana). */
fun Chord.display(notation: ChordNotation): String {
    if (notation == ChordNotation.BRAZILIAN) return root.symbol + quality.symbol + (bass?.let { "/" + it.symbol } ?: "")
    val us = when (quality.id) {
        "maj7" -> "maj7"; "mmaj7" -> "m(maj7)"; "m7b5" -> "m7b5"; "dim7" -> "dim7"; "69" -> "6/9"
        "maj9" -> "maj9"; "m9" -> "m9"; "7b9" -> "7b9"; "7#9" -> "7#9"; "m11" -> "m11"; "maj7#11" -> "maj7#11"
        "m13" -> "m13"; "7b13" -> "7b13"; "7#5" -> "7#5"; "7b5" -> "7b5"; "madd9" -> "m(add9)"
        else -> quality.symbol
    }
    return root.symbol + us + (bass?.let { "/" + it.symbol } ?: "")
}
