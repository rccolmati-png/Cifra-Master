package com.cifra.master.music

/** Resto positivo da divisão por 12 (classe de altura). */
fun mod12(x: Int): Int = ((x % 12) + 12) % 12

/** Diferença assinada mínima entre duas classes de altura, no intervalo -6..5. */
fun signedPcDiff(target: Int, from: Int): Int {
    val d = mod12(target - from)
    return if (d > 6) d - 12 else d
}

/** As sete letras musicais, com sua classe de altura natural e nome em português. */
enum class Letter(val pc: Int, val ptName: String) {
    C(0, "Dó"), D(2, "Ré"), E(4, "Mi"), F(5, "Fá"), G(7, "Sol"), A(9, "Lá"), B(11, "Si");

    fun shift(steps: Int): Letter = entries[((ordinal + steps) % 7 + 7) % 7]

    companion object {
        fun of(c: Char): Letter? = entries.firstOrNull { it.name[0] == c.uppercaseChar() }
    }
}

/**
 * Nome de nota com grafia (letra + acidente). Ex.: F# e Gb têm a mesma classe de altura,
 * mas grafias diferentes, o que importa para a escrita coerente das cifras.
 */
data class NoteName(val letter: Letter, val accidental: Int) {

    val pc: Int get() = mod12(letter.pc + accidental)

    val symbol: String get() = letter.name + accidentalSymbol(accidental)

    val ptName: String
        get() = letter.ptName + when (accidental) {
            1 -> " sustenido"
            -1 -> " bemol"
            2 -> " dobrado sustenido"
            -2 -> " dobrado bemol"
            else -> ""
        }

    /** Grafia simplificada para cifras: evita Cb, Fb, E#, B# e dobrados acidentes. */
    fun simplifiedForChords(preferFlats: Boolean = accidental < 0): NoteName {
        val awkward = accidental !in -1..1 ||
            (accidental == 1 && (letter == Letter.E || letter == Letter.B)) ||
            (accidental == -1 && (letter == Letter.C || letter == Letter.F))
        return if (awkward) simple(pc, preferFlats) else this
    }

    fun enharmonicEquals(other: NoteName) = pc == other.pc

    override fun toString(): String = symbol

    companion object {
        private val SHARPS = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        private val FLATS = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

        /** Grafia mais comum de cada classe de altura quando não há contexto de tonalidade. */
        private val COMMON = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")

        fun accidentalSymbol(acc: Int): String = when {
            acc > 0 -> "#".repeat(acc)
            acc < 0 -> "b".repeat(-acc)
            else -> ""
        }

        fun parse(text: String): NoteName? {
            if (text.isEmpty()) return null
            val letter = Letter.of(text[0]) ?: return null
            if (!text[0].isUpperCase()) return null
            var acc = 0
            for (c in text.substring(1)) {
                acc += when (c) {
                    '#', '♯' -> 1
                    'b', '♭' -> -1
                    else -> return null
                }
            }
            if (acc !in -2..2) return null
            return NoteName(letter, acc)
        }

        fun simple(pc: Int, preferFlats: Boolean): NoteName =
            parse((if (preferFlats) FLATS else SHARPS)[mod12(pc)])!!

        fun common(pc: Int): NoteName = parse(COMMON[mod12(pc)])!!

        /** Grafa a classe de altura [pc] usando obrigatoriamente a letra [letter]. */
        fun spell(letter: Letter, pc: Int): NoteName = NoteName(letter, signedPcDiff(pc, letter.pc))

        /** Nome em português da classe de altura, com as duas grafias quando houver acidente. */
        fun ptLabel(pc: Int): String {
            val s = simple(pc, false)
            val f = simple(pc, true)
            return if (s == f) s.ptName else "${s.ptName} / ${f.ptName}"
        }
    }
}
