package com.cifra.master.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordParserTest {

    private fun q(s: String) = ChordParser.parse(s)?.quality

    @Test fun `reconhece nomenclaturas equivalentes`() {
        assertEquals(ChordQualities.MAJ7, q("G7M"))
        assertEquals(ChordQualities.MAJ7, q("Gmaj7"))
        assertEquals(ChordQualities.MAJ7, q("GΔ"))
        assertEquals(ChordQualities.MAJ7, q("G7+"))
        assertEquals(ChordQualities.MIN7, q("Gm7"))
        assertEquals(ChordQualities.MIN7, q("G-7"))
        assertEquals(ChordQualities.HALF_DIM, q("Bm7(b5)"))
        assertEquals(ChordQualities.HALF_DIM, q("Bø"))
        assertEquals(ChordQualities.HALF_DIM, q("Bm7b5"))
        assertEquals(ChordQualities.HALF_DIM, q("Bm7(5-)"))
        assertEquals(ChordQualities.DIM7, q("B°7"))
        assertEquals(ChordQualities.DIM, q("Bdim"))
        assertEquals(ChordQualities.DIM, q("B°"))
        assertEquals(ChordQualities.SUS4, q("D4"))
        assertEquals(ChordQualities.SUS4, q("Dsus4"))
        assertEquals(ChordQualities.DOM7_SUS4, q("D7(4)"))
        assertEquals(ChordQualities.DOM7_SUS4, q("D7/4"))
        assertEquals(ChordQualities.SIX_NINE, q("C6/9"))
        assertEquals(ChordQualities.SIX_NINE, q("C6(9)"))
        assertEquals(ChordQualities.DOM9, q("A7(9)"))
        assertEquals(ChordQualities.DOM9, q("A9"))
        assertEquals(ChordQualities.ADD9, q("Cadd9"))
        assertEquals(ChordQualities.ADD9, q("C(9)"))
        assertEquals(ChordQualities.MAJ9, q("C7M(9)"))
        assertEquals(ChordQualities.MAJ9, q("Cmaj9"))
        assertEquals(ChordQualities.MIN9, q("Am7(9)"))
        assertEquals(ChordQualities.DOM7_B9, q("E7(b9)"))
        assertEquals(ChordQualities.DOM7_B9, q("E7(9-)"))
        assertEquals(ChordQualities.DOM7_S9, q("E7(#9)"))
        assertEquals(ChordQualities.DOM7_S5, q("G7(#5)"))
        assertEquals(ChordQualities.DOM7_S5, q("G7(5+)"))
        assertEquals(ChordQualities.AUG, q("Gaug"))
        assertEquals(ChordQualities.AUG, q("G+"))
        assertEquals(ChordQualities.MIN_MAJ7, q("Am7M"))
        assertEquals(ChordQualities.MIN_MAJ7, q("Am(maj7)"))
        assertEquals(ChordQualities.POWER, q("E5"))
        assertEquals(ChordQualities.DOM13, q("G13"))
        assertEquals(ChordQualities.DOM13, q("G7(13)"))
        assertEquals(ChordQualities.DOM11, q("G11"))
        assertEquals(ChordQualities.MIN11, q("Am7(11)"))
        assertEquals(ChordQualities.MAJ7_S11, q("F7M(#11)"))
    }

    @Test fun `baixo invertido e enarmonia`() {
        val c = ChordParser.parse("D/F#")!!
        assertEquals("F#", c.bass!!.symbol)
        assertEquals(ChordQualities.MAJOR, c.quality)
        val c2 = ChordParser.parse("G7M/B")!!
        assertEquals(ChordQualities.MAJ7, c2.quality)
        assertEquals("B", c2.bass!!.symbol)
        assertEquals(ChordParser.parse("C#m")!!.soundKey, ChordParser.parse("Dbm")!!.soundKey)
        assertEquals(ChordParser.parse("F#7")!!.soundKey, ChordParser.parse("Gb7")!!.soundKey)
        assertEquals(ChordQualities.SIX_NINE, ChordParser.parse("C6/9")!!.quality)
        assertNull(ChordParser.parse("C6/9")!!.bass)
    }

    @Test fun `nao confunde palavras com acordes`() {
        listOf("em", "Hoje", "eu", "quero", "cantar", "Amor", "Deus", "Cada", "Bem", "Gente", "Ela", "De", "Do", "Fé")
            .forEach { assertNull("'$it' não é acorde", ChordParser.parse(it)) }
        listOf("Em", "E", "A", "Am", "C#m7", "Bb", "Ab7M", "F#m7(b5)", "G#°", "Eb6", "Dbmaj7")
            .forEach { assertNotNull("'$it' é acorde", ChordParser.parse(it)) }
    }

    @Test fun `notas do acorde com grafia correta`() {
        assertEquals(listOf("G", "B", "D", "F"), ChordParser.parse("G7")!!.notes.map { it.symbol })
        assertEquals(listOf("F#", "A", "C"), ChordParser.parse("F#dim")!!.notes.map { it.symbol })
        assertEquals(listOf("Bb", "D", "F", "A"), ChordParser.parse("Bb7M")!!.notes.map { it.symbol })
        assertEquals(listOf("C#", "E", "G#", "B"), ChordParser.parse("C#m7")!!.notes.map { it.symbol })
        assertEquals(listOf("B", "D", "F", "Ab"), ChordParser.parse("B°7")!!.notes.map { it.symbol })
        assertEquals(listOf("C", "E", "G#"), ChordParser.parse("Caug")!!.notes.map { it.symbol })
        assertEquals(listOf("Eb", "Gb", "Bb", "Db"), ChordParser.parse("Ebm7")!!.notes.map { it.symbol })
        assertEquals(listOf("G", "B", "D", "F", "A"), ChordParser.parse("G9")!!.notes.map { it.symbol })
        assertEquals(listOf("E", "G#", "B", "D", "F"), ChordParser.parse("E7(b9)")!!.notes.map { it.symbol })
    }

    @Test fun `formacao de todos os tipos de acorde e coerente`() {
        // Toda qualidade: notas grafadas devem ter exatamente as classes de altura dos intervalos.
        for (root in (0 until 12).map { NoteName.common(it) }) for (qual in ChordQualities.ALL) {
            val c = Chord(root, qual)
            val spelled = c.notes.map { it.pc }.toSet()
            assertEquals("${c.symbol}", c.pitchClasses, spelled)
            assertTrue(c.notes.all { it.accidental in -2..2 })
            // cada letra usada uma vez por nota (grafia por terças)
            assertEquals(c.symbol, c.notes.size, c.notes.map { it.letter }.toSet().size)
        }
    }

    @Test fun `parse lenient corrige erros de OCR`() {
        assertEquals("C#m", ChordParser.parseLenient("C#rn")!!.symbol)
        assertEquals(ChordQualities.DIM, ChordParser.parseLenient("B0")!!.quality)
    }
}
