package com.cifra.master.music

/** Escalas/modos disponíveis para o campo harmônico. Fácil de expandir: basta acrescentar intervalos. */
enum class ScaleType(val ptName: String, val shortName: String, val steps: List<Int>, val keyMode: KeyMode) {
    MAJOR("Maior (jônio)", "Maior", listOf(0, 2, 4, 5, 7, 9, 11), KeyMode.MAJOR),
    NATURAL_MINOR("Menor natural (eólio)", "Menor", listOf(0, 2, 3, 5, 7, 8, 10), KeyMode.MINOR),
    HARMONIC_MINOR("Menor harmônica", "Menor harm.", listOf(0, 2, 3, 5, 7, 8, 11), KeyMode.MINOR),
    MELODIC_MINOR("Menor melódica", "Menor mel.", listOf(0, 2, 3, 5, 7, 9, 11), KeyMode.MINOR),
    DORIAN("Dórico", "Dórico", listOf(0, 2, 3, 5, 7, 9, 10), KeyMode.MINOR),
    PHRYGIAN("Frígio", "Frígio", listOf(0, 1, 3, 5, 7, 8, 10), KeyMode.MINOR),
    LYDIAN("Lídio", "Lídio", listOf(0, 2, 4, 6, 7, 9, 11), KeyMode.MAJOR),
    MIXOLYDIAN("Mixolídio", "Mixolídio", listOf(0, 2, 4, 5, 7, 9, 10), KeyMode.MAJOR),
    LOCRIAN("Lócrio", "Lócrio", listOf(0, 1, 3, 5, 6, 8, 10), KeyMode.MINOR),
}

/** Função harmônica (análise funcional, nomenclatura usada no Brasil). */
enum class HarmonicFunction(val ptName: String, val short: String) {
    TONIC("Tônica", "T"),
    SUBDOMINANT("Subdominante", "S"),
    DOMINANT("Dominante", "D"),
}

data class FieldChord(
    val degreeIndex: Int,
    val roman: String,
    val chord: Chord,
    val function: HarmonicFunction,
    val functionDetail: String,
)

data class HarmonicFieldResult(
    val tonic: NoteName,
    val scale: ScaleType,
    val notes: List<NoteName>,
    val chords: List<FieldChord>,
    val tetrads: Boolean,
) {
    val title: String get() = "${tonic.symbol}${if (scale.keyMode == KeyMode.MINOR) "m" else ""} — ${tonic.ptName} ${scale.ptName.lowercase()}"
    val shortName: String get() = when (scale) {
        ScaleType.MAJOR -> tonic.symbol
        ScaleType.NATURAL_MINOR -> tonic.symbol + "m"
        else -> "${tonic.symbol} ${scale.shortName.lowercase()}"
    }
}

object HarmonicFieldCalculator {

    private val ROMANS = listOf("I", "II", "III", "IV", "V", "VI", "VII")

    fun build(tonic: NoteName, scale: ScaleType, tetrads: Boolean = false): HarmonicFieldResult {
        val notes = scale.steps.mapIndexed { i, s -> NoteName.spell(tonic.letter.shift(i), tonic.pc + s) }
        val chords = (0 until 7).map { i ->
            val root = notes[i]
            val third = notes[(i + 2) % 7]
            val fifth = notes[(i + 4) % 7]
            val seventh = notes[(i + 6) % 7]
            val i3 = mod12(third.pc - root.pc)
            val i5 = mod12(fifth.pc - root.pc)
            val i7 = mod12(seventh.pc - root.pc)
            val quality = qualityFor(i3, i5, if (tetrads) i7 else null)
            val chord = Chord(root, quality)
            FieldChord(i, romanFor(i, root, tonic, scale, quality), chord, functionOf(i, scale), functionDetail(i, scale))
        }
        return HarmonicFieldResult(tonic, scale, notes, chords, tetrads)
    }

    fun qualityFor(i3: Int, i5: Int, i7: Int?): ChordQuality = when {
        i7 == null -> when {
            i3 == 4 && i5 == 7 -> ChordQualities.MAJOR
            i3 == 3 && i5 == 7 -> ChordQualities.MINOR
            i3 == 3 && i5 == 6 -> ChordQualities.DIM
            i3 == 4 && i5 == 8 -> ChordQualities.AUG
            else -> ChordQualities.MAJOR
        }
        i3 == 4 && i5 == 7 && i7 == 11 -> ChordQualities.MAJ7
        i3 == 4 && i5 == 7 && i7 == 10 -> ChordQualities.DOM7
        i3 == 3 && i5 == 7 && i7 == 10 -> ChordQualities.MIN7
        i3 == 3 && i5 == 7 && i7 == 11 -> ChordQualities.MIN_MAJ7
        i3 == 3 && i5 == 6 && i7 == 10 -> ChordQualities.HALF_DIM
        i3 == 3 && i5 == 6 && i7 == 9 -> ChordQualities.DIM7
        i3 == 4 && i5 == 8 && i7 == 11 -> ChordQuality("maj7#5", "7M(#5)", "com sétima maior e quinta aumentada",
            listOf(ChordTone(0, 1), ChordTone(4, 3), ChordTone(8, 5), ChordTone(11, 7)), setOf(0, 4, 8, 11), ChordFamily.AUGMENTED, ChordCategory.ALTERED, listOf("7M#5"))
        i3 == 4 && i5 == 8 && i7 == 10 -> ChordQualities.DOM7_S5
        else -> qualityFor(i3, i5, null)
    }

    /** Numeração no padrão brasileiro: I, IIm, IIIm, IV, V, VIm, VII° (com b/# para graus alterados em relação ao maior). */
    private fun romanFor(i: Int, root: NoteName, tonic: NoteName, scale: ScaleType, q: ChordQuality): String {
        val majorRef = Key.MAJOR_STEPS[i]
        val actual = mod12(root.pc - tonic.pc)
        val alt = when (signedPcDiff(actual, majorRef)) { -1 -> "b"; 1 -> "#"; else -> "" }
        val suffix = when (q.id) {
            "maj" -> ""
            "dim" -> "°"
            else -> q.symbol
        }
        return alt + ROMANS[i] + suffix
    }

    fun functionOf(i: Int, scale: ScaleType): HarmonicFunction = when (i) {
        0, 2, 5 -> HarmonicFunction.TONIC
        1, 3 -> HarmonicFunction.SUBDOMINANT
        else -> HarmonicFunction.DOMINANT
    }.let { base ->
        // No menor natural, o bVII funciona como dominante (subtônica) e o bVI como subdominante.
        if (scale.keyMode == KeyMode.MINOR && i == 5) HarmonicFunction.SUBDOMINANT else base
    }

    fun functionDetail(i: Int, scale: ScaleType): String = if (scale.keyMode == KeyMode.MAJOR) {
        when (i) {
            0 -> "Tônica — ponto de repouso"
            1 -> "Subdominante relativa — prepara a dominante"
            2 -> "Tônica anti-relativa (ou dominante relativa)"
            3 -> "Subdominante — afastamento da tônica"
            4 -> "Dominante — tensão que pede resolução na tônica"
            5 -> "Tônica relativa — substitui a tônica"
            else -> "Dominante sem fundamental — sensível que conduz à tônica"
        }
    } else {
        when (i) {
            0 -> "Tônica — ponto de repouso"
            1 -> "Subdominante — acorde de preparação"
            2 -> "Relativo maior — região de tônica"
            3 -> "Subdominante — afastamento da tônica"
            4 -> if (scale == ScaleType.NATURAL_MINOR) "Dominante menor (sem sensível)" else "Dominante — resolve na tônica"
            5 -> "Subdominante relativa — região de subdominante"
            else -> if (scale == ScaleType.NATURAL_MINOR) "Subtônica — dominante do relativo maior" else "Sensível — conduz à tônica"
        }
    }
}

data class FieldPairing(val degreeIndex: Int, val first: FieldChord, val second: FieldChord)

data class CommonChord(val chord: Chord, val inFirst: FieldChord, val inSecond: FieldChord)

/** Distâncias entre as tônicas dos dois campos. */
data class KeyDistance(
    val ascending: Int,
    val descending: Int,
    val fifthsSteps: Int,
    val commonNotes: Int,
) {
    val shortest: Int get() = minOf(ascending, descending)
    val shortestIsUp: Boolean get() = ascending <= descending
    val intervalName: String get() = IntervalNames.ptName(ascending)
}

data class FieldComparison(
    val first: HarmonicFieldResult,
    val second: HarmonicFieldResult,
    val pairs: List<FieldPairing>,
    val common: List<CommonChord>,
    val onlyFirst: List<FieldChord>,
    val onlySecond: List<FieldChord>,
    val distance: KeyDistance,
    val commonNotes: List<NoteName>,
    val onlyFirstNotes: List<NoteName>,
    val onlySecondNotes: List<NoteName>,
) {
    /** Descrição didática da relação entre os campos. */
    val relationship: String
        get() {
            val d = distance
            val sameTonic = first.tonic.pc == second.tonic.pc
            return when {
                sameTonic && first.scale == second.scale -> "Campos idênticos."
                sameTonic -> "Tons homônimos: mesma tônica, modos diferentes (empréstimo modal entre eles é comum)."
                d.commonNotes == 7 -> "Tons relativos: as mesmas notas e os mesmos acordes, com centros tonais diferentes."
                d.commonNotes == 6 -> "Tons vizinhos: diferem em apenas uma nota. Modulação suave e muito usada."
                d.commonNotes >= 5 -> "Tons próximos: compartilham ${d.commonNotes} das 7 notas."
                else -> "Tons afastados: apenas ${d.commonNotes} notas em comum. Modulação de maior contraste."
            }
        }
}

object FieldComparator {
    fun compare(a: HarmonicFieldResult, b: HarmonicFieldResult): FieldComparison {
        val pairs = (0 until 7).map { FieldPairing(it, a.chords[it], b.chords[it]) }
        val common = mutableListOf<CommonChord>()
        for (ca in a.chords) {
            val cb = b.chords.firstOrNull { it.chord.soundKey == ca.chord.soundKey }
            if (cb != null) common += CommonChord(ca.chord, ca, cb)
        }
        val commonKeys = common.map { it.chord.soundKey }.toSet()
        val onlyA = a.chords.filter { it.chord.soundKey !in commonKeys }
        val onlyB = b.chords.filter { it.chord.soundKey !in commonKeys }
        val bPcs = b.notes.map { it.pc }.toSet()
        val aPcs = a.notes.map { it.pc }.toSet()
        val commonNotes = a.notes.filter { it.pc in bPcs }
        val up = mod12(b.tonic.pc - a.tonic.pc)
        val fifths = CircleOfFifths.steps(a.tonic.pc, b.tonic.pc)
        return FieldComparison(
            a, b, pairs, common, onlyA, onlyB,
            KeyDistance(up, mod12(12 - up), fifths, commonNotes.size),
            commonNotes,
            a.notes.filter { it.pc !in bPcs },
            b.notes.filter { it.pc !in aPcs },
        )
    }
}

object CircleOfFifths {
    /** Posição no ciclo das quintas (C=0, G=1, D=2 ... F=11). */
    fun position(pc: Int): Int = mod12(pc * 7)

    /** Passos no ciclo (positivo = sentido horário, rumo aos sustenidos), pelo caminho mais curto. */
    fun steps(fromPc: Int, toPc: Int): Int {
        val d = mod12(position(toPc) - position(fromPc))
        return if (d > 6) d - 12 else d
    }

    val ORDER_MAJOR = listOf("C", "G", "D", "A", "E", "B", "F#", "Db", "Ab", "Eb", "Bb", "F")
    val ORDER_MINOR = listOf("Am", "Em", "Bm", "F#m", "C#m", "G#m", "D#m", "Bbm", "Fm", "Cm", "Gm", "Dm")
}

object IntervalNames {
    private val NAMES = listOf(
        "Uníssono", "Segunda menor", "Segunda maior", "Terça menor", "Terça maior", "Quarta justa",
        "Trítono", "Quinta justa", "Sexta menor", "Sexta maior", "Sétima menor", "Sétima maior",
    )

    fun ptName(semitones: Int): String = NAMES[mod12(semitones)]
}

/** Acordes relacionados a um acorde dentro de um campo (para a tela de detalhes). */
object RelatedChords {
    fun forFieldChord(fc: FieldChord, field: HarmonicFieldResult): List<Pair<String, Chord>> {
        val result = mutableListOf<Pair<String, Chord>>()
        val c = fc.chord
        val key = Key(field.tonic, field.scale.keyMode)
        // Relativo (terça abaixo para maiores / terça acima para menores) dentro do campo
        val relIdx = if (c.quality.family == ChordFamily.MAJOR) (fc.degreeIndex + 5) % 7 else (fc.degreeIndex + 2) % 7
        result += "Relativo" to field.chords[relIdx].chord
        // Dominante secundária (V7 do acorde)
        if (c.quality.family != ChordFamily.DIMINISHED) {
            val domPc = c.root.pc + 7
            result += "Dominante secundária (V7/${fc.roman})" to Chord(key.spellForChord(domPc), ChordQualities.DOM7)
        }
        // Acordes vizinhos no campo
        result += "Grau seguinte" to field.chords[(fc.degreeIndex + 1) % 7].chord
        result += "Quinta abaixo (resolução)" to field.chords[(fc.degreeIndex + 3) % 7].chord
        return result
    }
}
