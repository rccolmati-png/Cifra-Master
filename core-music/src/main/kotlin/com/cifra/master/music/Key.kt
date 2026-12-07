package com.cifra.master.music

enum class KeyMode(val ptName: String) { MAJOR("maior"), MINOR("menor") }

/**
 * Tonalidade (tom) com grafia. Responsável por escrever cada classe de altura de forma coerente:
 * notas diatônicas usam a grafia da escala; notas cromáticas seguem o uso harmônico mais comum
 * (bII, bIII, #IV, bVI, bVII no maior; bII, III, #IV, VI, VII no menor).
 */
data class Key(val tonic: NoteName, val mode: KeyMode) {

    val intervals: List<Int> get() = if (mode == KeyMode.MAJOR) MAJOR_STEPS else MINOR_STEPS

    val scale: List<NoteName>
        get() = intervals.mapIndexed { i, s -> NoteName.spell(tonic.letter.shift(i), tonic.pc + s) }

    val symbol: String get() = tonic.symbol + if (mode == KeyMode.MINOR) "m" else ""

    val ptName: String get() = "${tonic.ptName} ${mode.ptName}"

    /** Tons com bemóis na armadura escrevem as notas cromáticas também com bemóis. */
    val usesFlats: Boolean
        get() = signature < 0

    /** Quantidade de acidentes na armadura (positivo = sustenidos, negativo = bemóis). */
    val signature: Int get() = scale.sumOf { it.accidental }

    /** Índice do grau (0..6) da classe de altura na escala, ou -1 se for cromática. */
    fun degreeOf(pc: Int): Int = scale.indexOfFirst { it.pc == mod12(pc) }

    fun spell(pc: Int): NoteName {
        val p = mod12(pc)
        scale.firstOrNull { it.pc == p }?.let { return it }
        val i = mod12(p - tonic.pc)
        val degreeIndex = when (mode) {
            KeyMode.MAJOR -> when (i) { 1 -> 1; 3 -> 2; 6 -> 3; 8 -> 5; 10 -> 6; else -> 0 }
            KeyMode.MINOR -> when (i) { 1 -> 1; 4 -> 2; 6 -> 3; 9 -> 5; 11 -> 6; else -> 0 }
        }
        val spelled = NoteName.spell(tonic.letter.shift(degreeIndex), p)
        return if (spelled.accidental in -1..1) spelled else NoteName.simple(p, usesFlats)
    }

    /** Grafia elevada (sustenido da letra inferior), usada para acordes diminutos de passagem. */
    fun spellRaised(pc: Int): NoteName {
        val p = mod12(pc)
        scale.firstOrNull { it.pc == p }?.let { return it }
        val lower = scale.lastOrNull { mod12(p - it.pc) == 1 }
        return if (lower != null && lower.accidental <= 0) NoteName(lower.letter, lower.accidental + 1) else spell(p)
    }

    /** Grafia para cifras (sem Cb, Fb, E#, B#). */
    fun spellForChord(pc: Int, family: ChordFamily? = null): NoteName {
        val n = if (family == ChordFamily.DIMINISHED) spellRaised(pc) else spell(pc)
        return n.simplifiedForChords(preferFlats = usesFlats)
    }

    fun transpose(semitones: Int): Key = preferred(tonic.pc + semitones, mode)

    val relative: Key
        get() = if (mode == KeyMode.MAJOR) preferred(tonic.pc + 9, KeyMode.MINOR) else preferred(tonic.pc + 3, KeyMode.MAJOR)

    /** Acorde tônico (I ou Im). */
    val tonicChord: Chord
        get() = Chord(tonic, if (mode == KeyMode.MAJOR) ChordQualities.MAJOR else ChordQualities.MINOR)

    override fun toString(): String = symbol

    companion object {
        val MAJOR_STEPS = listOf(0, 2, 4, 5, 7, 9, 11)
        val MINOR_STEPS = listOf(0, 2, 3, 5, 7, 8, 10)

        private val MAJOR_TONICS = listOf("C", "Db", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
        private val MINOR_TONICS = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "Bb", "B")

        /** Grafia preferida da tônica para cada classe de altura (evita armaduras com 7 acidentes). */
        fun preferred(pc: Int, mode: KeyMode): Key {
            val list = if (mode == KeyMode.MAJOR) MAJOR_TONICS else MINOR_TONICS
            return Key(NoteName.parse(list[mod12(pc)])!!, mode)
        }

        fun parse(text: String): Key? {
            val t = text.trim()
            val minor = t.endsWith("m") && t.length > 1
            val tonic = NoteName.parse(if (minor) t.dropLast(1) else t) ?: return null
            return Key(tonic, if (minor) KeyMode.MINOR else KeyMode.MAJOR)
        }

        val ALL_MAJOR: List<Key> = (0 until 12).map { preferred(it, KeyMode.MAJOR) }
        val ALL_MINOR: List<Key> = (0 until 12).map { preferred(it, KeyMode.MINOR) }
        val ALL: List<Key> = ALL_MAJOR + ALL_MINOR
    }
}

/** Candidato a tom com pontuação e confiança (0..1). */
data class KeyCandidate(val key: Key, val score: Double, val confidence: Double)

/**
 * Detecção do tom a partir das cifras: compara os acordes com os campos harmônicos das 24
 * tonalidades, ponderando frequência, qualidade dos acordes, e acordes inicial e final.
 */
object KeyDetector {

    private val MAJOR_FAMILIES = listOf(ChordFamily.MAJOR, ChordFamily.MINOR, ChordFamily.MINOR, ChordFamily.MAJOR, ChordFamily.MAJOR, ChordFamily.MINOR, ChordFamily.DIMINISHED)
    private val MINOR_FAMILIES = listOf(ChordFamily.MINOR, ChordFamily.DIMINISHED, ChordFamily.MAJOR, ChordFamily.MINOR, ChordFamily.MINOR, ChordFamily.MAJOR, ChordFamily.MAJOR)
    private val MAJOR_SEVENTHS = listOf(11, 10, 10, 11, 10, 10, 10)
    private val MINOR_SEVENTHS = listOf(10, 10, 11, 10, 10, 11, 10)

    fun rank(chords: List<Chord>): List<KeyCandidate> {
        if (chords.isEmpty()) return emptyList()
        val scored = Key.ALL.map { it to score(it, chords) }.sortedByDescending { it.second }
        val best = scored[0].second
        val second = scored.getOrNull(1)?.second ?: 0.0
        return scored.mapIndexed { i, (k, s) ->
            val conf = if (i == 0) {
                if (best <= 0) 0.0 else (0.5 + 0.5 * ((best - second) / best).coerceIn(0.0, 1.0)).coerceIn(0.0, 0.99)
            } else if (best <= 0) 0.0 else (s / best * 0.5).coerceIn(0.0, 0.5)
            KeyCandidate(k, s, conf)
        }
    }

    fun detect(chords: List<Chord>): KeyCandidate? = rank(chords).firstOrNull()

    internal fun score(key: Key, chords: List<Chord>): Double {
        val families = if (key.mode == KeyMode.MAJOR) MAJOR_FAMILIES else MINOR_FAMILIES
        val sevenths = if (key.mode == KeyMode.MAJOR) MAJOR_SEVENTHS else MINOR_SEVENTHS
        var score = 0.0
        for (c in chords) {
            val idx = key.degreeOf(c.root.pc)
            val fam = c.quality.family
            val rel = mod12(c.root.pc - key.tonic.pc)
            var s: Double
            if (idx >= 0) {
                val expected = families[idx]
                s = when {
                    fam == expected -> 1.0
                    fam == ChordFamily.SUSPENDED || fam == ChordFamily.POWER -> 0.8
                    key.mode == KeyMode.MINOR && idx == 4 && fam == ChordFamily.MAJOR -> 1.0 // V do menor harmônico
                    else -> 0.25
                }
                val seventh = c.quality.seventh
                if (seventh != null && s >= 1.0 && seventh != sevenths[idx]) {
                    s *= if (key.mode == KeyMode.MINOR && idx == 4 && seventh == 10) 1.0 else 0.6
                }
                // A tônica e o V7 são indícios fortes
                if (idx == 0 && fam == families[0]) s += 0.6
                if (idx == 4 && seventh == 10 && (fam == ChordFamily.MAJOR)) s += 0.3
                if (key.mode == KeyMode.MINOR && idx == 4 && fam == ChordFamily.MAJOR) s += 0.4
            } else {
                // Sensível do menor harmônico (ex.: G#dim em Lá menor)
                s = if (key.mode == KeyMode.MINOR && rel == 11 && fam == ChordFamily.DIMINISHED) 0.7 else -0.4
            }
            score += s
        }
        val first = chords.first()
        val last = chords.last()
        fun isTonic(c: Chord) = c.root.pc == key.tonic.pc &&
            (c.quality.family == (if (key.mode == KeyMode.MAJOR) ChordFamily.MAJOR else ChordFamily.MINOR) ||
                c.quality.family == ChordFamily.POWER || c.quality.family == ChordFamily.SUSPENDED)
        if (isTonic(first)) score += 1.5
        if (isTonic(last)) score += 2.0
        return score
    }
}
