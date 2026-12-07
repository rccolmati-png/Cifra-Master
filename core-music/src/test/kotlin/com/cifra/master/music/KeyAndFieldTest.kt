package com.cifra.master.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyAndFieldTest {

    private fun detect(s: String) = KeyDetector.detect(s.split(" ").map { ChordParser.parse(it)!! })!!.key.symbol

    @Test fun `deteccao de tom`() {
        assertEquals("G", detect("G D Em C G D C G"))
        assertEquals("D", detect("D A Bm G D A G D"))
        assertEquals("Am", detect("Am F C G Am F E7 Am"))
        assertEquals("C", detect("C Am F G7 C"))
        assertEquals("Em", detect("Em C D B7 Em"))
        assertEquals("E", detect("E B C#m A E B A E"))
        assertEquals("F", detect("F Dm Bb C7 F"))
        assertEquals("Bb", detect("Bb Gm Eb F7 Bb"))
    }

    private fun field(tonic: String, scale: ScaleType = ScaleType.MAJOR, tetrads: Boolean = false) =
        HarmonicFieldCalculator.build(NoteName.parse(tonic)!!, scale, tetrads)

    @Test fun `campo harmonico maior`() {
        assertEquals("G Am Bm C D Em F#dim", field("G").chords.joinToString(" ") { it.chord.symbol })
        assertEquals("D Em F#m G A Bm C#dim", field("D").chords.joinToString(" ") { it.chord.symbol })
        assertEquals("Bb Cm Dm Eb F Gm Adim", field("Bb").chords.joinToString(" ") { it.chord.symbol })
        assertEquals("I IIm IIIm IV V VIm VII°", field("C").chords.joinToString(" ") { it.roman })
    }

    @Test fun `campo harmonico com tetrades`() {
        assertEquals("C7M Dm7 Em7 F7M G7 Am7 Bm7(b5)", field("C", tetrads = true).chords.joinToString(" ") { it.chord.symbol })
        assertEquals("Am7 Bm7(b5) C7M Dm7 Em7 F7M G7", field("A", ScaleType.NATURAL_MINOR, true).chords.joinToString(" ") { it.chord.symbol })
        assertEquals("Am7M Bm7(b5) C7M(#5) Dm7 E7 F7M G#°7", field("A", ScaleType.HARMONIC_MINOR, true).chords.joinToString(" ") { it.chord.symbol })
    }

    @Test fun `campo harmonico menor natural`() {
        val f = field("A", ScaleType.NATURAL_MINOR)
        assertEquals("Am Bdim C Dm Em F G", f.chords.joinToString(" ") { it.chord.symbol })
        assertEquals("Im II° bIII IVm Vm bVI bVII", f.chords.joinToString(" ") { it.roman })
        assertEquals("F#m G#dim A Bm C#m D E", field("F#", ScaleType.NATURAL_MINOR).chords.joinToString(" ") { it.chord.symbol })
    }

    @Test fun `todos os campos maiores tem formacao valida`() {
        for (k in Key.ALL_MAJOR) {
            val f = field(k.tonic.symbol)
            val fams = f.chords.map { it.chord.quality.family }
            assertEquals(listOf(ChordFamily.MAJOR, ChordFamily.MINOR, ChordFamily.MINOR, ChordFamily.MAJOR, ChordFamily.MAJOR, ChordFamily.MINOR, ChordFamily.DIMINISHED), fams)
            assertEquals(7, f.notes.map { it.letter }.toSet().size)
            // todas as notas dos acordes pertencem à escala
            val scalePcs = f.notes.map { it.pc }.toSet()
            assertTrue(f.chords.all { scalePcs.containsAll(it.chord.pitchClasses) })
        }
    }

    @Test fun `comparacao G com D`() {
        val cmp = FieldComparator.compare(field("G"), field("D"))
        assertEquals(setOf("G", "Bm", "D", "Em"), cmp.common.map { it.chord.symbol }.toSet())
        assertEquals(listOf("Am", "C", "F#dim"), cmp.onlyFirst.map { it.chord.symbol })
        assertEquals(listOf("F#m", "A", "C#dim"), cmp.onlySecond.map { it.chord.symbol })
        assertEquals(7, cmp.distance.ascending)
        assertEquals(5, cmp.distance.descending)
        assertEquals(5, cmp.distance.shortest)
        assertEquals(1, cmp.distance.fifthsSteps)
        assertEquals(6, cmp.distance.commonNotes)
        assertEquals(listOf("C"), cmp.onlyFirstNotes.map { it.symbol })
        assertEquals(listOf("C#"), cmp.onlySecondNotes.map { it.symbol })
        assertTrue(cmp.relationship.startsWith("Tons vizinhos"))
        // graus equivalentes: Em é VIm em G e IIm em D
        val em = cmp.common.first { it.chord.symbol == "Em" }
        assertEquals("VIm", em.inFirst.roman)
        assertEquals("IIm", em.inSecond.roman)
    }

    @Test fun `relativos tem todos os acordes em comum`() {
        val cmp = FieldComparator.compare(field("C"), field("A", ScaleType.NATURAL_MINOR))
        assertEquals(7, cmp.common.size)
        assertTrue(cmp.relationship.startsWith("Tons relativos"))
        assertEquals(9, cmp.distance.ascending)
        assertEquals(3, cmp.distance.descending)
    }

    @Test fun `ciclo das quintas`() {
        assertEquals(1, CircleOfFifths.steps(0, 7))   // C -> G
        assertEquals(-1, CircleOfFifths.steps(0, 5))  // C -> F
        assertEquals(6, kotlin.math.abs(CircleOfFifths.steps(0, 6)))  // C -> F# (trítono)
        assertEquals(2, CircleOfFifths.steps(7, 9))   // G -> A
    }
}
