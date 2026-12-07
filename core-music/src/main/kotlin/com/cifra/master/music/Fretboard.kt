package com.cifra.master.music

/** Afinação: notas MIDI das cordas soltas, da mais grave (6ª) para a mais aguda (1ª). */
data class Tuning(val id: String, val ptName: String, val openMidi: List<Int>) {
    val stringCount: Int get() = openMidi.size
    val openNotes: List<NoteName> get() = openMidi.map { NoteName.common(it) }
    val label: String get() = openNotes.joinToString(" ") { it.symbol }

    companion object {
        val STANDARD = Tuning("standard", "Padrão (E A D G B E)", listOf(40, 45, 50, 55, 59, 64))
        val DROP_D = Tuning("drop_d", "Drop D (D A D G B E)", listOf(38, 45, 50, 55, 59, 64))
        val HALF_DOWN = Tuning("half_down", "Meio tom abaixo (Eb)", listOf(39, 44, 49, 54, 58, 63))
        val WHOLE_DOWN = Tuning("whole_down", "Um tom abaixo (D)", listOf(38, 43, 48, 53, 57, 62))
        val OPEN_G = Tuning("open_g", "Open G (D G D G B D)", listOf(38, 43, 50, 55, 59, 62))
        val OPEN_D = Tuning("open_d", "Open D (D A D F# A D)", listOf(38, 45, 50, 54, 57, 62))
        val DADGAD = Tuning("dadgad", "DADGAD", listOf(38, 45, 50, 55, 57, 62))
        val OPEN_E = Tuning("open_e", "Open E (E B E G# B E)", listOf(40, 47, 52, 56, 59, 64))

        val ALL = listOf(STANDARD, DROP_D, HALF_DOWN, WHOLE_DOWN, OPEN_G, OPEN_D, DADGAD, OPEN_E)
        fun byId(id: String?) = ALL.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class Difficulty(val ptName: String, val level: Int) {
    VERY_EASY("Muito fácil", 1), EASY("Fácil", 2), INTERMEDIATE("Intermediário", 3), HARD("Difícil", 4), ADVANCED("Avançado", 5);

    companion object {
        fun fromScore(score: Double): Difficulty = when {
            score <= 1.6 -> VERY_EASY
            score <= 3.4 -> EASY
            score <= 5.6 -> INTERMEDIATE
            score <= 7.4 -> HARD
            else -> ADVANCED
        }
    }
}

/** Pestana: dedo 1 (ou outro) cobrindo várias cordas na mesma casa. Índices de corda: 0 = 6ª corda. */
data class Barre(val fret: Int, val fromString: Int, val toString: Int, val finger: Int = 1) {
    val size: Int get() = toString - fromString + 1
}

/**
 * Uma posição (digitação) de acorde.
 * [frets]: -1 = corda abafada, 0 = solta, n = casa. [fingers]: 0 = sem dedo, 1..4 = indicador..mínimo.
 */
data class Voicing(
    val frets: List<Int>,
    val fingers: List<Int>,
    val barre: Barre?,
    val score: Double,
    val midi: List<Int?>,
) {
    val difficulty: Difficulty get() = Difficulty.fromScore(score)

    val fretted: List<Int> get() = frets.filter { it > 0 }
    val minFret: Int get() = fretted.minOrNull() ?: 0
    val maxFret: Int get() = fretted.maxOrNull() ?: 0

    /** Primeira casa exibida no diagrama (1 = mostra a pestana do capotraste/pestana natural). */
    val baseFret: Int get() = if (maxFret <= 4) 1 else minFret

    val fingerCount: Int get() = fingers.filter { it > 0 }.toSet().size

    val playedStrings: Int get() = frets.count { it >= 0 }

    val usesOpenStrings: Boolean get() = frets.any { it == 0 }

    /** Ex.: "Casas 1–4 (região aberta)". */
    val regionLabel: String
        get() {
            if (fretted.isEmpty()) return "Cordas soltas"
            val lo = if (maxFret <= 4) 1 else minFret
            val hi = maxOf(lo + 3, maxFret)
            val region = when {
                maxFret <= 4 -> "região aberta"
                minFret <= 7 -> "região média"
                else -> "região aguda"
            }
            return "Casas $lo–$hi ($region)"
        }

    /** Notação compacta tipo "x32010". */
    val shapeString: String get() = frets.joinToString("") { if (it < 0) "x" else if (it > 9) "($it)" else it.toString() }

    val fingeringString: String get() = fingers.mapIndexed { i, f -> if (frets[i] < 0) "x" else if (f == 0) "0" else f.toString() }.joinToString(" ")

    fun notes(tuning: Tuning): List<NoteName?> = frets.mapIndexed { i, f -> if (f < 0) null else NoteName.common(tuning.openMidi[i] + f) }
}

/**
 * Gerador de posições de acordes a partir da teoria: percorre o braço buscando digitações que
 * contenham todas as notas exigidas, apenas notas do acorde, com o baixo correto, extensão de mão
 * possível e dedilhado viável (no máximo 4 dedos, pestana quando necessário). As posições são
 * ordenadas por dificuldade.
 *
 * Nada é inventado: cada posição é validada nota a nota contra a formação do acorde.
 */
object VoicingGenerator {

    private const val MAX_FRET = 15
    private const val MAX_SPAN = 3 // distância máxima entre a casa mais baixa e a mais alta (4 casas)

    private val cache = object : LinkedHashMap<String, List<Voicing>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Voicing>>?) = size > 300
    }

    fun generate(chord: Chord, tuning: Tuning = Tuning.STANDARD, limit: Int = 16): List<Voicing> {
        val cacheKey = "${chord.soundKey}|${tuning.id}|$limit"
        synchronized(cache) { cache[cacheKey]?.let { return it } }
        val result = compute(chord, tuning, limit)
        synchronized(cache) { cache[cacheKey] = result }
        return result
    }

    fun easiest(chord: Chord, tuning: Tuning = Tuning.STANDARD): Voicing? = generate(chord, tuning, 4).firstOrNull()

    private fun compute(chord: Chord, tuning: Tuning, limit: Int): List<Voicing> {
        val allowed = chord.allPitchClasses
        val required = chord.requiredPitchClasses
        val bassPc = chord.bassPc
        val isPower = chord.quality == ChordQualities.POWER
        val minStrings = when {
            isPower -> 3
            chord.quality.tones.size >= 5 -> 4
            else -> 4
        }
        val strings = tuning.stringCount
        val found = HashMap<String, Voicing>()

        for (window in 0..MAX_FRET - MAX_SPAN) {
            val lo = maxOf(1, window)
            val hi = window + MAX_SPAN + (if (window == 0) 1 else 0)
            val options = (0 until strings).map { s ->
                val opts = mutableListOf(-1)
                if (window <= 5 && mod12(tuning.openMidi[s]) in allowed) opts += 0
                for (f in lo..minOf(hi, MAX_FRET)) if (mod12(tuning.openMidi[s] + f) in allowed) opts += f
                opts
            }
            val current = IntArray(strings)
            fun rec(s: Int) {
                if (s == strings) {
                    evaluate(current.toList(), chord, tuning, allowed, required, bassPc, minStrings, isPower)?.let { v ->
                        val existing = found[v.shapeString]
                        if (existing == null || existing.score > v.score) found[v.shapeString] = v
                    }
                    return
                }
                for (o in options[s]) {
                    current[s] = o
                    // Poda: a corda mais grave tocada deve ser o baixo
                    if (o >= 0) {
                        val firstPlayed = (0 until s).none { current[it] >= 0 }
                        if (firstPlayed && mod12(tuning.openMidi[s] + o) != bassPc) continue
                    }
                    rec(s + 1)
                }
            }
            rec(0)
        }
        val sorted = found.values.sortedWith(compareBy<Voicing> { it.score }.thenBy { it.minFret })
        return pruneRedundant(sorted).take(limit)
    }

    /** Remove posições que são apenas a mesma forma com cordas a menos, quando a completa não é mais difícil. */
    private fun pruneRedundant(list: List<Voicing>): List<Voicing> {
        val kept = mutableListOf<Voicing>()
        for (v in list) {
            val redundant = kept.any { k ->
                k.frets.indices.all { i -> v.frets[i] == -1 || v.frets[i] == k.frets[i] } && k.playedStrings > v.playedStrings
            }
            if (!redundant) kept += v
        }
        return kept
    }

    private fun evaluate(
        frets: List<Int>, chord: Chord, tuning: Tuning, allowed: Set<Int>, required: Set<Int>, bassPc: Int,
        minStrings: Int, isPower: Boolean,
    ): Voicing? {
        val played = frets.indices.filter { frets[it] >= 0 }
        if (played.size < minStrings) return null
        if (isPower && played.size > 4) return null
        val first = played.first()
        val last = played.last()
        val interiorMutes = (first..last).count { frets[it] < 0 }
        if (interiorMutes > 1) return null
        if (interiorMutes == 1 && played.size < 4) return null
        val midi = frets.mapIndexed { i, f -> if (f < 0) null else tuning.openMidi[i] + f }
        val pcs = midi.filterNotNull().map { mod12(it) }
        if (mod12(midi[first]!!) != bassPc) return null
        if (!pcs.toSet().containsAll(required)) return null
        if (pcs.any { it !in allowed }) return null
        // Baixo invertido: a nota do baixo não deve se repetir abaixo de outras de forma ambígua (ok)
        val fretted = frets.filter { it > 0 }
        if (fretted.isNotEmpty() && fretted.max() - fretted.min() > MAX_SPAN) return null
        // Cordas soltas misturadas com casas muito altas são impraticáveis
        if (frets.any { it == 0 } && fretted.isNotEmpty() && fretted.max() > 7) return null

        val fingering = assignFingers(frets) ?: return null
        val (fingers, barre) = fingering
        val score = score(frets, fingers, barre, chord, pcs)
        return Voicing(frets, fingers, barre, score, midi)
    }

    /**
     * Atribui os dedos: tenta sem pestana (até 4 notas presas); se não for possível, usa pestana
     * com o indicador na casa mais baixa, cobrindo cordas contínuas até a mais aguda presa.
     */
    internal fun assignFingers(frets: List<Int>): Pair<List<Int>, Barre?>? {
        val fretted = frets.indices.filter { frets[it] > 0 }
        if (fretted.isEmpty()) return frets.map { 0 } to null
        val noBarre = if (fretted.size <= 4) fingersFor(frets, fretted, 1) else null
        if (noBarre != null && fretted.size <= 3) return noBarre to null

        val minF = fretted.minOf { frets[it] }
        val atMin = fretted.filter { frets[it] == minF }
        if (atMin.size >= 2) {
            val from = atMin.first()
            val to = atMin.last()
            if ((from..to).all { frets[it] >= minF }) {
                val rest = fretted.filter { frets[it] > minF }
                if (rest.size <= 3) {
                    val f = fingersFor(frets, rest, 2)
                    if (f != null) {
                        val fingers = f.toMutableList()
                        for (i in from..to) if (frets[i] == minF) fingers[i] = 1
                        return fingers to Barre(minF, from, to, 1)
                    }
                }
            }
        }
        return noBarre?.let { it to null }
    }

    /** Um dedo por casa quando possível, em ordem de casa e, na mesma casa, da corda grave para a aguda. */
    private fun fingersFor(frets: List<Int>, strings: List<Int>, firstFinger: Int): List<Int>? {
        val fingers = MutableList(frets.size) { 0 }
        val sorted = strings.sortedWith(compareBy({ frets[it] }, { it }))
        if (sorted.isEmpty()) return fingers
        var finger = firstFinger - 1
        var prevFret = -1
        val available = 4 - firstFinger + 1
        if (sorted.size > available) return null
        val baseFret = frets[sorted.first()]
        for ((idx, s) in sorted.withIndex()) {
            val f = frets[s]
            val remainingNotes = sorted.size - idx
            val ideal = firstFinger + (f - baseFret) // um dedo por casa
            finger = if (prevFret == -1) firstFinger else finger + 1
            // pula um dedo se a distância de casas permitir, mantendo dedos para as notas restantes
            while (finger < ideal && 4 - finger >= remainingNotes) finger++
            if (finger > 4) return null
            fingers[s] = finger
            prevFret = f
        }
        return fingers
    }

    private fun isPowerChord(c: Chord) = c.quality == ChordQualities.POWER

    private fun score(frets: List<Int>, fingers: List<Int>, barre: Barre?, chord: Chord, pcs: List<Int>): Double {
        val fretted = frets.filter { it > 0 }
        val fingerCount = fingers.filter { it > 0 }.toSet().size
        val played = frets.count { it >= 0 }
        val opens = frets.count { it == 0 }
        val span = if (fretted.isEmpty()) 0 else fretted.max() - fretted.min()
        val minFret = fretted.minOrNull() ?: 0
        var s = fingerCount * 0.7
        if (barre != null) {
            s += 1.2 + (barre.size - 2) * 0.15
        }
        s += span * 0.6
        if (span == 3 && fingerCount == 4) s += 0.6
        if (minFret > 1) s += (minFret - 1) * 0.12
        if (minFret <= 4) s -= opens * 0.3
        s += maxOf(0, 5 - played) * 0.45
        val first = frets.indexOfFirst { it >= 0 }
        val last = frets.indexOfLast { it >= 0 }
        if ((first..last).any { frets[it] < 0 }) s += 2.0
        // Cordas agudas abafadas são incomuns em acordes abertos
        if (!isPowerChord(chord)) s += (frets.size - 1 - last) * 0.6
        // Corda solta junto com casas altas exige abertura incômoda
        if (opens > 0 && fretted.isNotEmpty()) s += maxOf(0, fretted.max() - 3) * 1.2
        // Corda solta "ensanduichada" entre dedos em casas altas (conta uma vez)
        val sandwiched = (1 until frets.size - 1).any { i ->
            frets[i] == 0 && run {
                val l = (0 until i).lastOrNull { frets[it] > 0 }?.let { frets[it] } ?: 0
                val r = (i + 1 until frets.size).firstOrNull { frets[it] > 0 }?.let { frets[it] } ?: 0
                l > 0 && r > 0 && maxOf(l, r) >= 3
            }
        }
        if (sandwiched) s += 0.6
        if (opens > 0 && (first..last).any { frets[it] < 0 }) s += 1.5
        // Formas consagradas dos métodos de violão (CAGED e derivadas) recebem prioridade
        if (ShapeTemplates.matches(frets, chord.quality)) s -= 1.6
        // Saltos de 2+ casas entre cordas vizinhas presas
        for (i in 0 until frets.size - 1) if (frets[i] > 0 && frets[i + 1] > 0 && kotlin.math.abs(frets[i] - frets[i + 1]) >= 2) s += 0.3
        // Acorde incompleto (sem notas opcionais como a quinta) é levemente menos preferido
        val missingOptional = chord.pitchClasses.count { it !in pcs }
        s += missingOptional * 0.35
        // Dedos 3 e 4 em cordas trocadas (cruzamento) dificultam
        for (i in frets.indices) for (j in i + 1 until frets.size) {
            if (fingers[i] > 0 && fingers[j] > 0 && frets[i] == frets[j] && fingers[i] > fingers[j] && barre == null) s += 0.3
        }
        // Tônica no agudo deixa o acorde mais "redondo"
        return s.coerceAtLeast(0.0)
    }
}

/**
 * Formas de referência dos métodos tradicionais (sistema CAGED e formas abertas clássicas),
 * descritas com cordas soltas = 0. Uma posição que seja uma destas formas transportada pelo braço
 * (com pestana no lugar das cordas soltas) é considerada familiar.
 */
object ShapeTemplates {
    private fun p(s: String): List<Int> = s.map { if (it == 'x') -1 else it.digitToInt() }

    private val TEMPLATES: Map<String, List<List<Int>>> = mapOf(
        "maj" to listOf("022100", "x02220", "x32010", "xx0232", "320003"),
        "min" to listOf("022000", "x02210", "xx0231"),
        "7" to listOf("020100", "x02020", "x32310", "xx0212", "320001", "022130"),
        "m7" to listOf("020000", "x02010", "xx0211", "022030"),
        "maj7" to listOf("021100", "x02120", "x32000", "xx0222"),
        "mmaj7" to listOf("021000", "x02110"),
        "m7b5" to listOf("x0101x", "0x001x"),
        "dim7" to listOf("x0101x", "1x010x", "xx0101"),
        "sus4" to listOf("022200", "x02230", "xx0233"),
        "sus2" to listOf("x02200", "xx0230"),
        "7sus4" to listOf("020200", "x02030", "xx0213"),
        "6" to listOf("x02222", "xx0202", "022120"),
        "m6" to listOf("x02212", "xx0201", "022020"),
        "9" to listOf("x2122x".let { "x1011x" }, "020102"),
        "add9" to listOf("x32030", "xx0230".let { "x02420" }),
        "5" to listOf("022xxx", "x022xx", "xx022x"),
        "aug" to listOf("x03221", "xx0332"),
        "dim" to listOf("x0121x", "xx0131"),
    ).mapValues { (_, v) -> v.map { p(it) } }

    fun matches(frets: List<Int>, quality: ChordQuality): Boolean {
        val list = TEMPLATES[quality.id] ?: return false
        return list.any { t -> fits(frets, t) }
    }

    private fun fits(frets: List<Int>, t: List<Int>): Boolean {
        if (t.size != frets.size) return false
        var offset: Int? = null
        for (i in t.indices) {
            if ((t[i] < 0) != (frets[i] < 0)) return false
            if (t[i] < 0) continue
            val o = frets[i] - t[i]
            if (offset == null) offset = o else if (offset != o) return false
        }
        return offset != null && offset >= 0
    }
}
