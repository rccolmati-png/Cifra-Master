package com.cifra.master.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicingAndCapoTest {

    private fun first(s: String) = VoicingGenerator.generate(ChordParser.parse(s)!!).first()

    @Test fun `posicao mais facil e a tradicional dos metodos de violao`() {
        val expected = mapOf(
            "C" to "x32010", "G" to "320003", "D" to "xx0232", "A" to "x02220", "E" to "022100",
            "Am" to "x02210", "Em" to "022000", "Dm" to "xx0231", "G7" to "320001", "C7" to "x32310",
            "A7" to "x02020", "E7" to "020100", "D7" to "xx0212", "B7" to "x21202", "Am7" to "x02010",
            "Em7" to "020000", "C7M" to "x32000", "Dsus4" to "xx0233", "Asus2" to "x02200", "E5" to "022xxx",
        )
        val wrong = expected.filter { (c, shape) -> first(c).shapeString != shape }
            .map { (c, shape) -> "$c: esperado $shape, obtido ${first(c).shapeString}" }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    @Test fun `dedilhado tradicional`() {
        assertEquals("x 3 2 0 1 0", first("C").fingeringString)
        assertEquals("x x 0 1 3 2", first("D").fingeringString)
        assertEquals("0 2 3 1 0 0", first("E").fingeringString)
        val bm = VoicingGenerator.generate(ChordParser.parse("Bm")!!).first { it.shapeString == "x24432" }
        assertEquals("x 1 3 4 2 1", bm.fingeringString)
        assertNotNull(bm.barre)
        val f = VoicingGenerator.generate(ChordParser.parse("F")!!).first { it.shapeString == "133211" }
        assertEquals("1 3 4 2 1 1", f.fingeringString)
        assertEquals(6, f.barre!!.size)
    }

    @Test fun `todas as posicoes geradas sao musicalmente validas`() {
        val tuning = Tuning.STANDARD
        var total = 0
        for (pc in 0 until 12) for (q in ChordQualities.ALL) {
            val chord = Chord(NoteName.common(pc), q)
            val voicings = VoicingGenerator.generate(chord, tuning)
            for (v in voicings) {
                total++
                val pcs = v.midi.filterNotNull().map { mod12(it) }
                assertTrue("${chord.symbol} ${v.shapeString}: nota estranha", pcs.all { it in chord.allPitchClasses })
                assertTrue("${chord.symbol} ${v.shapeString}: falta nota obrigatória", pcs.toSet().containsAll(chord.requiredPitchClasses))
                assertEquals("${chord.symbol} ${v.shapeString}: baixo", chord.bassPc, mod12(v.midi.first { it != null }!!))
                assertTrue("${chord.symbol} ${v.shapeString}: extensão", v.maxFret - v.minFret <= 3)
                assertTrue("${chord.symbol} ${v.shapeString}: dedos", v.fingers.all { it in 0..4 })
                // cada nota presa tem um dedo
                assertTrue(v.frets.indices.all { i -> (v.frets[i] > 0) == (v.fingers[i] > 0) })
                // no máximo 4 dedos distintos
                assertTrue(v.fingers.filter { it > 0 }.toSet().size <= 4)
            }
            if (q.tones.size <= 4) assertTrue("${chord.symbol} sem posições", voicings.isNotEmpty())
        }
        assertTrue(total > 3000)
    }

    @Test fun `variacoes ordenadas por dificuldade`() {
        val v = VoicingGenerator.generate(ChordParser.parse("G7")!!)
        assertTrue(v.size >= 5)
        assertEquals(v.map { it.score }.sorted(), v.map { it.score })
        assertEquals(Difficulty.EASY, v.first().difficulty.let { if (it == Difficulty.VERY_EASY) Difficulty.EASY else it })
    }

    @Test fun `acordes com baixo invertido`() {
        val list = VoicingGenerator.generate(ChordParser.parse("D/F#")!!)
        assertEquals(6, mod12(list.first().midi.first { it != null }!!))
        assertTrue(list.take(3).any { it.shapeString == "200232" || it.shapeString == "2x0232" })
        val g = VoicingGenerator.generate(ChordParser.parse("G/B")!!).first()
        assertEquals(11, mod12(g.midi.first { it != null }!!))
    }

    private fun song(s: String) = s.split(" ").map { ChordParser.parse(it)!! }

    @Test fun `capo simplifica musica em B`() {
        val chords = song("B F# G#m E B F# E B")
        val best = CapoAdvisor.best(chords, Key.parse("B")!!)!!
        assertTrue(best.capo in setOf(2, 4))
        assertEquals("B", best.soundingKey.symbol)
        assertTrue(best.barreChords == 0)
        assertTrue(best.improvement > 0.3)
        val options = CapoAdvisor.evaluate(chords, Key.parse("B")!!)
        val capo2 = options.first { it.capo == 2 }
        assertEquals("A E F#m D", capo2.shapes.joinToString(" ") { it.symbol })
        assertEquals("A", capo2.shapeKey.symbol)
        val capo4 = options.first { it.capo == 4 }
        assertEquals("G D Em C", capo4.shapes.joinToString(" ") { it.symbol })
    }

    @Test fun `nao sugere capo quando a musica ja e facil`() {
        assertEquals(null, CapoAdvisor.best(song("G C D Em G C D G"), Key.parse("G")!!))
        assertEquals(null, CapoAdvisor.best(song("C Am Dm G7 C"), Key.parse("C")!!))
    }

    @Test fun `capo em musica com bemois`() {
        val best = CapoAdvisor.best(song("Bb Gm Eb F Bb Eb F Bb"), Key.parse("Bb")!!)!!
        assertTrue(best.capo in setOf(1, 3, 6))
        assertTrue(best.openChords >= 3)
    }
}
