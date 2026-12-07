package com.cifra.master.music

/**
 * Pesquisa inteligente do dicionário: entende notação brasileira e americana (G7M = Gmaj7),
 * nomes em solfejo (Sol7 = G7), enarmonia (C# = Db) e baixo invertido (G/B).
 */
object ChordSearch {

    private val SOLFEGE = listOf(
        "dó" to "C", "do" to "C", "ré" to "D", "re" to "D", "mi" to "E", "fá" to "F", "fa" to "F",
        "sol" to "G", "lá" to "A", "la" to "A", "si" to "B",
    )

    /** Converte "Sol#m7", "ré menor", "fá sustenido" etc. para a cifra. */
    fun normalizeQuery(raw: String): String {
        var q = raw.trim().replace('♯', '#').replace('♭', 'b')
        if (q.isEmpty()) return q
        val lower = q.lowercase()
        for ((name, letter) in SOLFEGE.sortedByDescending { it.first.length }) {
            if (lower.startsWith(name)) {
                val rest = q.substring(name.length)
                // evita confundir "Dm" (já cifra) com solfejo; solfejo exige nome completo
                if (rest.isEmpty() || !rest[0].isLetter() || rest.lowercase().startsWith("m") || rest.startsWith(" ")) {
                    q = letter + rest
                    break
                }
            }
        }
        q = q.replace(Regex("(?i)\\s*sustenido"), "#").replace(Regex("(?i)\\s*bemol"), "b")
            .replace(Regex("(?i)\\s*menor"), "m").replace(Regex("(?i)\\s*maior"), "")
            .replace(Regex("(?i)\\s*com sétima maior"), "7M").replace(Regex("(?i)\\s*com sétima"), "7")
            .replace(" ", "")
        if (q.isNotEmpty() && q[0].isLowerCase() && q[0] in "abcdefg") q = q[0].uppercaseChar() + q.substring(1)
        return q
    }

    fun suggest(raw: String, limit: Int = 40): List<Chord> {
        val q = normalizeQuery(raw)
        if (q.isEmpty()) return emptyList()
        val m = Regex("^([A-G])([#b]?)(.*)$").matchEntire(q) ?: return emptyList()
        val root = NoteName.parse(m.groupValues[1] + m.groupValues[2]) ?: return emptyList()
        var rest = m.groupValues[3]
        var bass: NoteName? = null
        val slash = rest.lastIndexOf('/')
        if (slash >= 0) {
            val b = rest.substring(slash + 1)
            val bn = NoteName.parse(b)
            if (bn != null) { bass = bn; rest = rest.substring(0, slash) }
            else if (b.isEmpty()) rest = rest.substring(0, slash)
        }
        val result = LinkedHashMap<String, Chord>()
        ChordParser.parse(q)?.let { result[it.canonicalSymbol] = it.copy(suffix = it.quality.symbol) }

        val norm = ChordQualities.normalizeSuffix(rest)
        val matching = ChordQualities.ALL.filter { qual ->
            norm.isEmpty() || listOf(qual.symbol, qual.id).plus(qual.aliases)
                .any { ChordQualities.normalizeSuffix(it).startsWith(norm) }
        }
        for (qual in matching) {
            val c = Chord(root, qual, bass)
            result.putIfAbsent(c.canonicalSymbol, c)
        }
        // Com apenas a letra digitada, sugerir também as variantes com acidente
        if (rest.isEmpty() && m.groupValues[2].isEmpty() && bass == null) {
            val sharpLetters = setOf(Letter.C, Letter.D, Letter.F, Letter.G, Letter.A)
            val alt = if (root.letter in sharpLetters) NoteName(root.letter, 1) else NoteName(root.letter, -1)
            for (qual in listOf(ChordQualities.MAJOR, ChordQualities.MINOR, ChordQualities.DOM7, ChordQualities.MIN7, ChordQualities.DIM)) {
                val c = Chord(alt, qual)
                result.putIfAbsent(c.canonicalSymbol, c)
            }
        }
        if (bass == null && rest.isEmpty() && result.isNotEmpty()) {
            // Inversões mais comuns no fim da lista
            inversions(Chord(root, ChordQualities.MAJOR)).forEach { result.putIfAbsent(it.canonicalSymbol, it) }
        }
        return result.values.take(limit)
    }

    /** Inversões: baixo na terça, na quinta e (se houver) na sétima. */
    fun inversions(chord: Chord): List<Chord> {
        val notes = chord.notesWithDegrees
        return notes.filter { it.second.degree in listOf(3, 5, 7) }
            .map { (n, _) -> Chord(chord.root, chord.quality, n.simplifiedForChords(), chord.quality.symbol) }
    }

    /** Outras formas de escrever o mesmo acorde (enarmonia e nomenclaturas). */
    fun equivalentNames(chord: Chord): List<String> {
        val names = LinkedHashSet<String>()
        val bassStr = chord.bass?.let { "/" + it.symbol } ?: ""
        val enh = enharmonic(chord.root)
        val roots = listOfNotNull(chord.root, enh)
        for (r in roots) {
            names += r.symbol + chord.quality.symbol + bassStr
            chord.quality.aliases.filter { it.isNotEmpty() && !it.startsWith("(") }.take(3).forEach { names += r.symbol + it + bassStr }
        }
        names.remove(chord.canonicalSymbol)
        return names.toList()
    }

    fun enharmonic(n: NoteName): NoteName? = when (n.accidental) {
        1 -> NoteName.simple(n.pc, true).takeIf { it != n }
        -1 -> NoteName.simple(n.pc, false).takeIf { it != n }
        else -> null
    }
}
