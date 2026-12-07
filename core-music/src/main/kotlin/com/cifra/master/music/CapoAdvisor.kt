package com.cifra.master.music

/** Uma possibilidade de capotraste avaliada. */
data class CapoOption(
    val capo: Int,
    val soundingKey: Key,
    val shapeKey: Key,
    /** Acordes distintos da música, já convertidos para as formas tocadas com este capo (na ordem de aparição). */
    val shapes: List<Chord>,
    /** Custo médio ponderado pela frequência (menor = mais fácil). */
    val cost: Double,
    val openChords: Int,
    val barreChords: Int,
    val distinctChords: Int,
    /** Quanto mais fácil que tocar sem capo (0..1). */
    val improvement: Double,
) {
    val isNoCapo: Boolean get() = capo == 0
    val label: String get() = if (capo == 0) "Sem capotraste" else "Capotraste na ${capo}ª casa"
}

/**
 * Avalia todas as posições de capotraste e escolhe as que realmente simplificam a música.
 *
 * Para cada casa, converte os acordes para as formas tocadas e mede: dificuldade da posição mais
 * fácil de cada acorde (gerada pelo [VoicingGenerator]), quantidade de pestanas, uso de acordes
 * abertos e formas conhecidas, tudo ponderado pela frequência de cada acorde na música.
 */
object CapoAdvisor {

    /** Formas abertas consagradas, que qualquer violonista conhece. Recebem bônus extra. */
    private val FAMILIAR_SHAPES = setOf(
        "C", "D", "E", "G", "A", "Am", "Dm", "Em", "C7", "D7", "E7", "G7", "A7", "B7", "Am7", "Dm7", "Em7",
        "C7M", "F7M", "D7M", "G7M", "A7M", "Asus4", "Dsus4", "Esus4", "Asus2", "Dsus2", "Cadd9", "D/F#", "G/B", "C/G",
        "C/E", "Am/G", "A7sus4", "E7sus4", "D7sus4", "E5", "A5", "D5", "G5", "Em9", "Am9", "Esus2", "Gsus4", "Csus2",
        "C6", "D6", "G6", "A6", "E6", "Am6", "Em6", "Dm6", "Cadd9", "Gadd9",
    )

    fun evaluate(
        chordsInOrder: List<Chord>,
        soundingKey: Key,
        tuning: Tuning = Tuning.STANDARD,
        maxCapo: Int = 9,
    ): List<CapoOption> {
        if (chordsInOrder.isEmpty()) return emptyList()
        val freq = chordsInOrder.groupingBy { it.soundKey }.eachCount()
        val distinct = chordsInOrder.distinctBy { it.soundKey }
        val total = chordsInOrder.size.toDouble()
        val options = (0..maxCapo).map { capo ->
            val shapeKey = soundingKey.transpose(-capo)
            var weighted = 0.0
            var open = 0
            var barres = 0
            val shapes = distinct.map { c ->
                val shape = Transposer.transpose(c, -capo, shapeKey)
                val v = VoicingGenerator.easiest(shape, tuning)
                val weight = freq[c.soundKey]!! / total
                var cost = v?.score ?: 12.0
                val familiar = shape.canonicalSymbol in FAMILIAR_SHAPES || shape.symbol in FAMILIAR_SHAPES
                if (familiar) cost -= 0.8
                if (v != null && v.barre != null) barres++
                if (v != null && v.usesOpenStrings && v.barre == null && v.maxFret <= 4) open++
                weighted += cost.coerceAtLeast(0.0) * weight
                shape
            }
            // Capos muito altos encurtam o braço e mudam o timbre: pequena penalidade progressiva.
            val capoPenalty = when {
                capo == 0 -> 0.0
                capo <= 5 -> 0.08 * capo
                else -> 0.4 + 0.25 * (capo - 5)
            }
            CapoOption(capo, soundingKey, shapeKey, shapes, weighted + capoPenalty, open, barres, distinct.size, 0.0)
        }
        val base = options.first().cost
        return options
            .map { it.copy(improvement = if (base <= 0) 0.0 else ((base - it.cost) / base).coerceIn(0.0, 1.0)) }
            .sortedWith(compareBy<CapoOption> { it.cost }.thenBy { it.capo })
    }

    /** Melhor sugestão; null se nenhum capo simplifica de fato a música. */
    fun best(chordsInOrder: List<Chord>, soundingKey: Key, tuning: Tuning = Tuning.STANDARD): CapoOption? =
        evaluate(chordsInOrder, soundingKey, tuning).let { options ->
            val base = options.firstOrNull { it.capo == 0 } ?: return null
            options.firstOrNull()?.takeIf { best ->
                best.capo > 0 && best.improvement >= 0.12 &&
                    (best.barreChords < base.barreChords || (base.cost > 2.6 && best.improvement >= 0.25))
            }
        }
}
