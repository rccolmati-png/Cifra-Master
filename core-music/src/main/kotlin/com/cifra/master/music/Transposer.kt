package com.cifra.master.music

/**
 * Transposição de acordes e de músicas inteiras.
 *
 * A grafia das novas cifras é escolhida a partir do tom de destino, para evitar misturar
 * sustenidos e bemóis sem necessidade (ex.: em F usa-se Bb, não A#; em E usa-se G#m, não Abm).
 */
object Transposer {

    fun transpose(chord: Chord, semitones: Int, targetKey: Key?): Chord {
        val s = mod12(semitones)
        val rootPc = chord.root.pc + s
        val newRoot = targetKey?.spellForChord(rootPc, chord.quality.family)
            ?: NoteName.common(rootPc)
        val moved = chord.withSpelling(newRoot, null)
        val newBass = chord.bass?.let { b ->
            val pc = mod12(b.pc + s)
            // Se o baixo é nota do acorde (inversão), grafa como intervalo da nova fundamental: E7/G#, não E7/Ab
            moved.notes.firstOrNull { it.pc == pc }?.simplifiedForChords(preferFlats = targetKey?.usesFlats ?: false)
                ?: targetKey?.spellForChord(pc)
                ?: NoteName.common(pc)
        }
        return chord.withSpelling(newRoot, newBass)
    }

    /** Transpõe uma cifra em texto; devolve o texto original se não for acorde. */
    fun transposeSymbol(symbol: String, semitones: Int, targetKey: Key? = null): String {
        val c = ChordParser.parse(symbol) ?: return symbol
        return transpose(c, semitones, targetKey).symbol
    }

    /** Transpõe todas as cifras do texto preservando letra e alinhamento. */
    fun transposeSheet(text: String, semitones: Int, targetKey: Key?, lenient: Boolean = false): String {
        if (mod12(semitones) == 0 && targetKey == null) return text
        return SheetParser.mapChords(text, lenient) { transpose(it, semitones, targetKey).symbol }
    }

    /** Distância em semitons (0..11) entre dois tons. */
    fun semitonesBetween(from: Key, to: Key): Int = mod12(to.tonic.pc - from.tonic.pc)
}

/**
 * Estado completo de transposição de uma música: tom original, tom escolhido e capotraste.
 * Separa claramente o tom real (o que soa) das formas que o músico executa.
 */
data class TranspositionPlan(
    val originalKey: Key,
    val semitones: Int = 0,
    val capo: Int = 0,
) {
    /** Tom real em que a música vai soar. */
    val soundingKey: Key get() = originalKey.transpose(semitones)

    /** Tom das formas tocadas (com capo, as formas ficam [capo] semitons abaixo do tom real). */
    val shapeKey: Key get() = soundingKey.transpose(-capo)

    /** Quantos semitons aplicar às cifras escritas no original para obter as formas tocadas. */
    val shapeShift: Int get() = mod12(semitones - capo)

    fun apply(text: String, lenient: Boolean = false): String =
        if (semitones == 0 && capo == 0) text
        else Transposer.transposeSheet(text, shapeShift, shapeKey, lenient)

    fun applyChord(chord: Chord): Chord = Transposer.transpose(chord, shapeShift, shapeKey)
}
