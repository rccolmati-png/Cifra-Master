package com.cifra.master.music

/**
 * Um acorde concreto: fundamental grafada, qualidade, baixo opcional (inversão / baixo alternativo).
 *
 * [suffix] guarda o sufixo exatamente como foi escrito pelo usuário, para que a transposição
 * mude apenas a fundamental e o baixo, preservando a notação original (ex.: "7M" continua "7M").
 */
data class Chord(
    val root: NoteName,
    val quality: ChordQuality,
    val bass: NoteName? = null,
    val suffix: String = quality.symbol,
) {
    /** Cifra preservando a notação original. */
    val symbol: String get() = root.symbol + suffix + (bass?.let { "/" + it.symbol } ?: "")

    /** Cifra na notação canônica do app (padrão brasileiro). */
    val canonicalSymbol: String get() = root.symbol + quality.symbol + (bass?.let { "/" + it.symbol } ?: "")

    val ptName: String
        get() = buildString {
            append(root.ptName)
            if (quality.ptName.isNotEmpty() && quality != ChordQualities.MAJOR) append(" ").append(quality.ptName)
            else append(" maior")
            if (bass != null) append(" com baixo em ").append(bass.ptName)
        }

    /** Notas do acorde grafadas corretamente (ex.: F#dim → F#, A, C). Não inclui o baixo. */
    val notes: List<NoteName>
        get() = quality.tones.map { NoteName.spell(root.letter.shift(it.degree - 1), root.pc + it.semitones) }

    /** Notas com seus graus, para exibição didática. */
    val notesWithDegrees: List<Pair<NoteName, ChordTone>>
        get() = quality.tones.map { NoteName.spell(root.letter.shift(it.degree - 1), root.pc + it.semitones) to it }

    val pitchClasses: Set<Int> get() = quality.tones.map { mod12(root.pc + it.semitones) }.toSet()

    /** Classes de altura que soam, incluindo o baixo se for nota estranha ao acorde. */
    val allPitchClasses: Set<Int> get() = pitchClasses + listOfNotNull(bass?.pc)

    /** Classes de altura exigidas em qualquer digitação válida. */
    val requiredPitchClasses: Set<Int> get() = quality.required.map { mod12(root.pc + it) }.toSet()

    val bassPc: Int get() = bass?.pc ?: root.pc

    /** Identidade sonora (independe da grafia): usada para comparar acordes enarmônicos. */
    val soundKey: String get() = "${root.pc}:${quality.id}:${bass?.pc ?: -1}"

    fun withSpelling(newRoot: NoteName, newBass: NoteName?): Chord = copy(root = newRoot, bass = newBass)

    override fun toString(): String = symbol
}

/** Leitura de cifras em diversas nomenclaturas (brasileira, americana, jazzística). */
object ChordParser {

    private val CHORD_REGEX = Regex("^([A-G])([#b♯♭]{0,2})(.*?)(?:/([A-G])([#b♯♭]?))?$")

    /**
     * Interpreta uma cifra. Retorna null se o texto não for um acorde reconhecido.
     * Diferencia maiúsculas e minúsculas: "Em" é acorde, "em" (preposição) não.
     */
    fun parse(text: String): Chord? {
        val t = text.trim()
        if (t.isEmpty() || t.length > 16) return null
        val m = CHORD_REGEX.matchEntire(t) ?: return null
        val root = NoteName.parse(m.groupValues[1] + m.groupValues[2]) ?: return null
        val rawSuffix = m.groupValues[3]
        val quality = qualityFor(rawSuffix) ?: return null
        val bass = if (m.groups[4] != null) NoteName.parse(m.groupValues[4] + m.groupValues[5]) ?: return null else null
        if (bass != null && bass.pc == root.pc && bass.letter == root.letter) return Chord(root, quality, null, rawSuffix)
        return Chord(root, quality, bass, rawSuffix)
    }

    fun isChord(text: String): Boolean = parse(text) != null

    fun qualityFor(rawSuffix: String): ChordQuality? {
        if (rawSuffix.isEmpty()) return ChordQualities.MAJOR
        ChordQualities.EXACT_MAP[ChordQualities.lightNormalize(rawSuffix)]?.let { return it }
        val key = ChordQualities.normalizeSuffix(rawSuffix)
        if (key.isEmpty()) return ChordQualities.MAJOR
        ChordQualities.SUFFIX_MAP[key]?.let { return it }
        return null
    }

    /**
     * Correções típicas de OCR em cifras ("rn" lido no lugar de "m", "0" no lugar de "°" etc.).
     * Só aceita a correção se o resultado for um acorde válido.
     */
    fun parseLenient(text: String): Chord? {
        parse(text)?.let { return it }
        val candidates = listOf(
            text.replace("rn", "m"),
            text.replace('0', '°'),
            text.replace('o', '°'),
            text.replace('l', '1').replace('I', '1'),
            text.replace("S", "5").replace('$', '5'),
            text.replace('—', '-').replace('–', '-'),
            text.replace("#", "#").replace("♯", "#"),
            text.replace('6', 'G').takeIf { text.startsWith("6") } ?: "",
            text.replace("8", "B").takeIf { text.startsWith("8") } ?: "",
        )
        for (c in candidates) if (c.isNotEmpty()) parse(c)?.let { return it }
        return null
    }
}
