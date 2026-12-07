package com.cifra.master.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransposerTest {

    private fun tr(chords: String, from: String, to: String): String {
        val f = Key.parse(from)!!
        val t = Key.parse(to)!!
        val s = Transposer.semitonesBetween(f, t)
        return chords.split(" ").joinToString(" ") { Transposer.transposeSymbol(it, s, t) }
    }

    @Test fun `exemplo do enunciado D para A`() {
        assertEquals("A E F#m D", tr("D A Bm G", "D", "A"))
    }

    @Test fun `grafia coerente com o tom de destino`() {
        assertEquals("F Bb C Dm", tr("G C D Em", "G", "F"))
        assertEquals("Eb Ab Bb Cm", tr("C F G Am", "C", "Eb"))
        assertEquals("E A B C#m G#m", tr("C F G Am Em", "C", "E"))
        assertEquals("Db Gb Ab Bbm", tr("C F G Am", "C", "Db"))
        assertEquals("F# B C# D#m", tr("C F G Am", "C", "F#"))
        assertEquals("Bbm Gb Db Ab", tr("Am F C G", "Am", "Bbm"))
        assertEquals("F#m D A E", tr("Am F C G", "Am", "F#m"))
    }

    @Test fun `preserva sufixos extensoes e baixos`() {
        assertEquals("A7M(9) Bm7(b5) E7(b9)/G# F#m7 C#°", tr("D7M(9) Em7(b5) A7(b9)/C# Bm7 F#°", "D", "A"))
        assertEquals("Bb/D", tr("G/B", "G", "Bb"))
        assertEquals("Bbsus4 Bbadd9 Bb6(9)", tr("Gsus4 Gadd9 G6(9)", "G", "Bb"))
    }

    @Test fun `diminutos de passagem usam sustenido`() {
        // G  G#°  Am  (passagem cromática ascendente)
        assertEquals("A A#° Bm", tr("G G#° Am", "G", "A"))
        assertEquals("F F#° Gm", tr("C C#° Dm", "C", "F"))
    }

    @Test fun `acordes de emprestimo modal usam bemol`() {
        // bVII e bVI em C
        assertEquals("D C Bb", tr("C Bb Ab", "C", "D"))
    }

    @Test fun `subir e descer volta ao original em todas as tonalidades`() {
        val chords = listOf("C", "Dm7", "Em", "F7M", "G7", "Am", "Bm7(b5)", "C/E", "E7/G#", "Fm6")
        for (k in Key.ALL_MAJOR) {
            val s = Transposer.semitonesBetween(Key.parse("C")!!, k)
            for (c in chords) {
                val up = Transposer.transposeSymbol(c, s, k)
                val back = Transposer.transposeSymbol(up, -s, Key.parse("C")!!)
                assertEquals("$c via ${k.symbol}", ChordParser.parse(c)!!.soundKey, ChordParser.parse(back)!!.soundKey)
                assertEquals("$c via ${k.symbol}", c, back)
            }
        }
    }

    @Test fun `nunca mistura sustenidos e bemois no mesmo tom diatonico`() {
        val field = "C Dm Em F G Am Bdim"
        for (k in Key.ALL_MAJOR) {
            val s = Transposer.semitonesBetween(Key.parse("C")!!, k)
            val out = field.split(" ").map { Transposer.transposeSymbol(it, s, k) }
            val roots = out.map { ChordParser.parse(it)!!.root }
            assertFalse("${k.symbol}: $out", roots.any { it.accidental > 0 } && roots.any { it.accidental < 0 })
        }
    }

    @Test fun `transposicao de cifra preserva letra e alinhamento`() {
        val original = """
            [Intro] D  A  Bm  G

            D          A
            Hoje eu quero cantar
            Bm           G
            Uma nova canção
        """.trimIndent()
        val out = Transposer.transposeSheet(original, 7, Key.parse("A"))
        val expected = """
            [Intro] A  E  F#m D

            A          E
            Hoje eu quero cantar
            F#m          D
            Uma nova canção
        """.trimIndent()
        assertEquals(expected, out)
    }

    @Test fun `cifras mais longas nao se sobrepoem`() {
        val out = Transposer.transposeSheet("C G\nAmor da vida", 1, Key.parse("Db"))
        assertEquals("Db Ab\nAmor da vida", out)
        val out2 = Transposer.transposeSheet("C G\nAmor", 6, Key.parse("F#"))
        assertTrue(out2.startsWith("F# C#"))
    }

    @Test fun `plano com capotraste separa tom real e formas`() {
        val plan = TranspositionPlan(Key.parse("B")!!, semitones = 0, capo = 2)
        assertEquals("B", plan.soundingKey.symbol)
        assertEquals("A", plan.shapeKey.symbol)
        assertEquals("A E F#m D", "B F# G#m E".split(" ").joinToString(" ") { plan.applyChord(ChordParser.parse(it)!!).symbol })
    }
}
