package com.cifra.master.music

/** Família harmônica básica (usada para análise de tonalidade e campos harmônicos). */
enum class ChordFamily { MAJOR, MINOR, DIMINISHED, AUGMENTED, SUSPENDED, POWER }

/** Categoria para organizar o dicionário. */
enum class ChordCategory(val ptName: String) {
    TRIAD("Tríades"),
    SIXTH("Com sexta"),
    SEVENTH("Com sétima"),
    NINTH("Com nona"),
    ELEVENTH("Com décima primeira"),
    THIRTEENTH("Com décima terceira"),
    ALTERED("Alterados e tensões"),
    SUSPENDED("Suspensos"),
    POWER("Power chords"),
}

/**
 * Nota de um acorde descrita por grau (1, 3, 5, 7, 9, 11, 13...) e distância em semitons da fundamental.
 * O grau define a letra usada na grafia; os semitons definem a altura.
 */
data class ChordTone(val semitones: Int, val degree: Int) {
    val pc: Int get() = mod12(semitones)

    /** Rótulo curto do grau, ex.: "b3", "5", "#11", "bb7". */
    val label: String
        get() {
            val ref = MAJOR_REF[degree] ?: return degree.toString()
            val diff = semitones - ref
            val acc = when {
                diff > 0 -> "#".repeat(diff)
                diff < 0 -> "b".repeat(-diff)
                else -> ""
            }
            return acc + degree
        }

    val ptName: String
        get() = when (label) {
            "1" -> "Fundamental"
            "b3" -> "Terça menor"
            "3" -> "Terça maior"
            "2" -> "Segunda maior"
            "4" -> "Quarta justa"
            "b5" -> "Quinta diminuta"
            "5" -> "Quinta justa"
            "#5" -> "Quinta aumentada"
            "6" -> "Sexta maior"
            "bb7" -> "Sétima diminuta"
            "b7" -> "Sétima menor"
            "7" -> "Sétima maior"
            "b9" -> "Nona menor"
            "9" -> "Nona maior"
            "#9" -> "Nona aumentada"
            "11" -> "Décima primeira justa"
            "#11" -> "Décima primeira aumentada"
            "b13" -> "Décima terceira menor"
            "13" -> "Décima terceira maior"
            else -> "Grau $label"
        }

    companion object {
        private val MAJOR_REF = mapOf(1 to 0, 2 to 2, 3 to 4, 4 to 5, 5 to 7, 6 to 9, 7 to 11, 9 to 14, 11 to 17, 13 to 21)
    }
}

/**
 * Qualidade (tipo) de acorde.
 *
 * @param symbol grafia canônica no padrão brasileiro (ex.: "7M", "m7(b5)").
 * @param required intervalos (classe de altura relativa) que toda digitação deve conter.
 *                 Notas não exigidas (geralmente a quinta justa) podem ser omitidas, como na prática.
 */
data class ChordQuality(
    val id: String,
    val symbol: String,
    val ptName: String,
    val tones: List<ChordTone>,
    val required: Set<Int>,
    val family: ChordFamily,
    val category: ChordCategory,
    val aliases: List<String> = emptyList(),
) {
    val pitchClasses: Set<Int> get() = tones.map { it.pc }.toSet()

    /** Intervalo da sétima (10, 11 ou 9) se houver. */
    val seventh: Int? get() = tones.firstOrNull { it.degree == 7 }?.pc

    val isTriadOnly: Boolean get() = tones.size == 3
}

object ChordQualities {

    private fun t(vararg pairs: Pair<Int, Int>) = pairs.map { ChordTone(it.first, it.second) }

    val MAJOR = ChordQuality("maj", "", "maior", t(0 to 1, 4 to 3, 7 to 5), setOf(0, 4, 7), ChordFamily.MAJOR, ChordCategory.TRIAD,
        listOf("M", "maj", "Maj", "major"))
    val MINOR = ChordQuality("min", "m", "menor", t(0 to 1, 3 to 3, 7 to 5), setOf(0, 3, 7), ChordFamily.MINOR, ChordCategory.TRIAD,
        listOf("min", "mi", "-", "minor"))
    val POWER = ChordQuality("5", "5", "power chord (quinta)", t(0 to 1, 7 to 5), setOf(0, 7), ChordFamily.POWER, ChordCategory.POWER,
        listOf("(5)", "no3"))
    val DIM = ChordQuality("dim", "dim", "diminuto (tríade)", t(0 to 1, 3 to 3, 6 to 5), setOf(0, 3, 6), ChordFamily.DIMINISHED, ChordCategory.TRIAD,
        listOf("°", "º", "mb5", "m(b5)", "m5-", "m(5-)"))
    val AUG = ChordQuality("aug", "aug", "aumentado", t(0 to 1, 4 to 3, 8 to 5), setOf(0, 4, 8), ChordFamily.AUGMENTED, ChordCategory.TRIAD,
        listOf("+", "#5", "(#5)", "5+", "(5+)", "+5"))
    val SUS2 = ChordQuality("sus2", "sus2", "com segunda suspensa", t(0 to 1, 2 to 2, 7 to 5), setOf(0, 2, 7), ChordFamily.SUSPENDED, ChordCategory.SUSPENDED,
        listOf("2", "(2)", "sus9"))
    val SUS4 = ChordQuality("sus4", "sus4", "com quarta suspensa", t(0 to 1, 5 to 4, 7 to 5), setOf(0, 5, 7), ChordFamily.SUSPENDED, ChordCategory.SUSPENDED,
        listOf("4", "(4)", "sus", "sus11"))
    val SIX = ChordQuality("6", "6", "com sexta", t(0 to 1, 4 to 3, 7 to 5, 9 to 6), setOf(0, 4, 9), ChordFamily.MAJOR, ChordCategory.SIXTH,
        listOf("(6)", "add6", "M6", "maj6"))
    val MIN6 = ChordQuality("m6", "m6", "menor com sexta", t(0 to 1, 3 to 3, 7 to 5, 9 to 6), setOf(0, 3, 9), ChordFamily.MINOR, ChordCategory.SIXTH,
        listOf("-6", "min6", "m(6)"))
    val SIX_NINE = ChordQuality("69", "6(9)", "com sexta e nona", t(0 to 1, 4 to 3, 7 to 5, 9 to 6, 14 to 9), setOf(0, 4, 9, 2), ChordFamily.MAJOR, ChordCategory.SIXTH,
        listOf("6/9", "69", "6add9"))
    val DOM7 = ChordQuality("7", "7", "com sétima", t(0 to 1, 4 to 3, 7 to 5, 10 to 7), setOf(0, 4, 10), ChordFamily.MAJOR, ChordCategory.SEVENTH,
        listOf("dom7", "(7)"))
    val MAJ7 = ChordQuality("maj7", "7M", "com sétima maior", t(0 to 1, 4 to 3, 7 to 5, 11 to 7), setOf(0, 4, 11), ChordFamily.MAJOR, ChordCategory.SEVENTH,
        listOf("maj7", "Maj7", "M7", "7+", "Δ", "Δ7", "∆", "∆7", "ma7", "(7M)"))
    val MIN7 = ChordQuality("m7", "m7", "menor com sétima", t(0 to 1, 3 to 3, 7 to 5, 10 to 7), setOf(0, 3, 10), ChordFamily.MINOR, ChordCategory.SEVENTH,
        listOf("-7", "min7", "mi7", "m(7)"))
    val MIN_MAJ7 = ChordQuality("mmaj7", "m7M", "menor com sétima maior", t(0 to 1, 3 to 3, 7 to 5, 11 to 7), setOf(0, 3, 11), ChordFamily.MINOR, ChordCategory.SEVENTH,
        listOf("mmaj7", "mM7", "m(maj7)", "m(7M)", "-maj7", "-7M", "minmaj7", "m7+", "m+7"))
    val HALF_DIM = ChordQuality("m7b5", "m7(b5)", "meio-diminuto", t(0 to 1, 3 to 3, 6 to 5, 10 to 7), setOf(0, 3, 6, 10), ChordFamily.DIMINISHED, ChordCategory.SEVENTH,
        listOf("ø", "ø7", "m7b5", "m7(5-)", "m75-", "-7b5", "min7b5"))
    val DIM7 = ChordQuality("dim7", "°7", "diminuto com sétima diminuta", t(0 to 1, 3 to 3, 6 to 5, 9 to 7), setOf(0, 3, 6, 9), ChordFamily.DIMINISHED, ChordCategory.SEVENTH,
        listOf("dim7", "º7", "°(7)"))
    val DOM7_SUS4 = ChordQuality("7sus4", "7sus4", "com sétima e quarta suspensa", t(0 to 1, 5 to 4, 7 to 5, 10 to 7), setOf(0, 5, 10), ChordFamily.SUSPENDED, ChordCategory.SUSPENDED,
        listOf("7(4)", "7/4", "74", "4(7)", "7sus", "7(sus4)"))
    val ADD9 = ChordQuality("add9", "add9", "com nona adicionada", t(0 to 1, 4 to 3, 7 to 5, 14 to 9), setOf(0, 4, 2), ChordFamily.MAJOR, ChordCategory.NINTH,
        listOf("(9)", "add2", "(add9)"))
    val MIN_ADD9 = ChordQuality("madd9", "m(add9)", "menor com nona adicionada", t(0 to 1, 3 to 3, 7 to 5, 14 to 9), setOf(0, 3, 2), ChordFamily.MINOR, ChordCategory.NINTH,
        listOf("m(9)", "madd9", "m(add9)", "-add9", "m2"))
    val DOM9 = ChordQuality("9", "9", "com sétima e nona", t(0 to 1, 4 to 3, 7 to 5, 10 to 7, 14 to 9), setOf(0, 4, 10, 2), ChordFamily.MAJOR, ChordCategory.NINTH,
        listOf("7(9)", "7/9", "79", "dom9"))
    val MAJ9 = ChordQuality("maj9", "7M(9)", "com sétima maior e nona", t(0 to 1, 4 to 3, 7 to 5, 11 to 7, 14 to 9), setOf(0, 4, 11, 2), ChordFamily.MAJOR, ChordCategory.NINTH,
        listOf("maj9", "M9", "7M9", "7M/9", "Δ9", "∆9", "maj7(9)"))
    val MIN9 = ChordQuality("m9", "m7(9)", "menor com sétima e nona", t(0 to 1, 3 to 3, 7 to 5, 10 to 7, 14 to 9), setOf(0, 3, 10, 2), ChordFamily.MINOR, ChordCategory.NINTH,
        listOf("m9", "-9", "min9", "m79", "m7/9"))
    val DOM7_B9 = ChordQuality("7b9", "7(b9)", "com sétima e nona menor", t(0 to 1, 4 to 3, 7 to 5, 10 to 7, 13 to 9), setOf(0, 4, 10, 1), ChordFamily.MAJOR, ChordCategory.ALTERED,
        listOf("7b9", "7(9-)", "79-", "7-9"))
    val DOM7_S9 = ChordQuality("7#9", "7(#9)", "com sétima e nona aumentada", t(0 to 1, 4 to 3, 7 to 5, 10 to 7, 15 to 9), setOf(0, 4, 10, 3), ChordFamily.MAJOR, ChordCategory.ALTERED,
        listOf("7#9", "7(9+)", "79+", "7+9"))
    val DOM11 = ChordQuality("11", "11", "com décima primeira (sétima, nona e onze)", t(0 to 1, 7 to 5, 10 to 7, 14 to 9, 17 to 11), setOf(0, 10, 2, 5), ChordFamily.SUSPENDED, ChordCategory.ELEVENTH,
        listOf("9sus4", "9(11)", "7(11)", "711", "7/11", "9sus"))
    val MIN11 = ChordQuality("m11", "m7(11)", "menor com sétima e décima primeira", t(0 to 1, 3 to 3, 7 to 5, 10 to 7, 14 to 9, 17 to 11), setOf(0, 3, 10, 5), ChordFamily.MINOR, ChordCategory.ELEVENTH,
        listOf("m11", "-11", "min11", "m711", "m7/11"))
    val MAJ7_S11 = ChordQuality("maj7#11", "7M(#11)", "com sétima maior e décima primeira aumentada", t(0 to 1, 4 to 3, 7 to 5, 11 to 7, 18 to 11), setOf(0, 4, 11, 6), ChordFamily.MAJOR, ChordCategory.ELEVENTH,
        listOf("maj7#11", "7M#11", "7M(11+)", "7M11+", "Δ#11"))
    val DOM13 = ChordQuality("13", "13", "com sétima e décima terceira", t(0 to 1, 4 to 3, 7 to 5, 10 to 7, 14 to 9, 21 to 13), setOf(0, 4, 10, 9), ChordFamily.MAJOR, ChordCategory.THIRTEENTH,
        listOf("7(13)", "713", "7/13", "7(9/13)", "dom13"))
    val MIN13 = ChordQuality("m13", "m7(13)", "menor com sétima e décima terceira", t(0 to 1, 3 to 3, 7 to 5, 10 to 7, 14 to 9, 21 to 13), setOf(0, 3, 10, 9), ChordFamily.MINOR, ChordCategory.THIRTEENTH,
        listOf("m13", "-13", "min13", "m713"))
    val DOM7_B13 = ChordQuality("7b13", "7(b13)", "com sétima e décima terceira menor", t(0 to 1, 4 to 3, 10 to 7, 20 to 13), setOf(0, 4, 10, 8), ChordFamily.MAJOR, ChordCategory.THIRTEENTH,
        listOf("7b13", "7(13-)", "713-"))
    val DOM7_S5 = ChordQuality("7#5", "7(#5)", "com sétima e quinta aumentada", t(0 to 1, 4 to 3, 8 to 5, 10 to 7), setOf(0, 4, 8, 10), ChordFamily.AUGMENTED, ChordCategory.ALTERED,
        listOf("7#5", "7(5+)", "75+", "7+5", "aug7", "+7", "7aug"))
    val DOM7_B5 = ChordQuality("7b5", "7(b5)", "com sétima e quinta diminuta", t(0 to 1, 4 to 3, 6 to 5, 10 to 7), setOf(0, 4, 6, 10), ChordFamily.MAJOR, ChordCategory.ALTERED,
        listOf("7b5", "7(5-)", "75-", "7-5"))

    /** Ordem usada nas sugestões do dicionário (das mais usuais para as menos usuais). */
    val ALL: List<ChordQuality> = listOf(
        MAJOR, POWER, SIX, DOM7, MAJ7, DOM9, DOM11, DOM13, MINOR, MIN6, MIN7, MIN_MAJ7, MIN9, MIN11, MIN13,
        DIM, DIM7, HALF_DIM, AUG, SUS2, SUS4, DOM7_SUS4, ADD9, MIN_ADD9, SIX_NINE, MAJ9,
        DOM7_B9, DOM7_S9, DOM7_S5, DOM7_B5, DOM7_B13, MAJ7_S11,
    )

    fun byId(id: String): ChordQuality? = ALL.firstOrNull { it.id == id }

    /** Mapa (sufixo normalizado → qualidade) que reconhece as várias nomenclaturas. */
    internal val SUFFIX_MAP: Map<String, ChordQuality> by lazy {
        val map = LinkedHashMap<String, ChordQuality>()
        for (q in ALL) {
            map.putIfAbsent(normalizeSuffix(q.symbol), q)
            map.putIfAbsent(normalizeSuffix(q.id), q)
            for (a in q.aliases) map.putIfAbsent(normalizeSuffix(a), q)
        }
        map
    }

    /** Mapa exato (antes de remover parênteses): distingue C(9) = add9 de C9 = C7(9). */
    internal val EXACT_MAP: Map<String, ChordQuality> by lazy {
        val map = LinkedHashMap<String, ChordQuality>()
        for (q in ALL) {
            map.putIfAbsent(lightNormalize(q.symbol), q)
            for (a in q.aliases) map.putIfAbsent(lightNormalize(a), q)
        }
        map
    }

    fun lightNormalize(raw: String): String = raw.trim().replace('♯', '#').replace('♭', 'b').replace('º', '°')
        .replace('∆', 'Δ').replace(" ", "")

    /**
     * Normaliza a escrita do sufixo: símbolos unicode, parênteses, barras de extensão e notações
     * "5-", "9+" (comuns no Brasil) viram uma forma única para comparação.
     */
    fun normalizeSuffix(raw: String): String {
        var s = raw.trim()
            .replace('♯', '#').replace('♭', 'b')
            .replace('º', '°').replace('∆', 'Δ')
            .replace('–', '-').replace('−', '-')
            .replace("(", "").replace(")", "").replace(",", "").replace(" ", "").replace("/", "")
        s = s.replace("13-", "b13").replace("11+", "#11").replace("9-", "b9").replace("9+", "#9")
            .replace("5-", "b5").replace("5+", "#5")
        // "add" e "sus" são case-insensitive na prática
        s = s.replace(Regex("(?i)add")) { "add" }.replace(Regex("(?i)sus")) { "sus" }
            .replace(Regex("(?i)dim")) { "dim" }.replace(Regex("(?i)aug")) { "aug" }
        return s
    }
}
