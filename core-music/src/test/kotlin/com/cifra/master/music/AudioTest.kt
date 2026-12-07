package com.cifra.master.music

import com.cifra.master.music.audio.PitchMath
import com.cifra.master.music.audio.StringSynth
import com.cifra.master.music.audio.YinPitchDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class AudioTest {
    @Test fun `conversao de frequencia para nota`() {
        val r = PitchMath.read(440.0)
        assertEquals("A", r.note.symbol); assertEquals(4, r.octave); assertEquals(0.0, r.cents, 0.01)
        val e = PitchMath.read(82.41)
        assertEquals("E", e.note.symbol); assertEquals(2, e.octave)
        assertTrue(kotlin.math.abs(PitchMath.read(445.0).cents - 19.6) < 0.5)
    }

    @Test fun `yin detecta cordas do violao`() {
        val sr = 44100
        val det = YinPitchDetector(sr, 4096)
        for (f in listOf(82.41, 110.0, 146.83, 196.0, 246.94, 329.63)) {
            // som com harmônicos
            val buf = FloatArray(4096) { i ->
                val t = i.toDouble() / sr
                (0.5 * sin(2 * PI * f * t) + 0.3 * sin(4 * PI * f * t) + 0.2 * sin(6 * PI * f * t)).toFloat()
            }
            val got = det.detect(buf)
            assertNotNull(got)
            assertTrue("$f -> $got", kotlin.math.abs(PitchMath.freqToMidi(got!!) - PitchMath.freqToMidi(f)) < 0.1)
        }
    }

    @Test fun `sintese gera o tom correto`() {
        val pcm = StringSynth.render(listOf(StringSynth.Pluck(57, 0.0)), durationSec = 0.5)
        val buf = FloatArray(4096) { pcm[2000 + it] / 32768f }
        val f = YinPitchDetector(44100, 4096).detect(buf)!!
        assertEquals(57.0, PitchMath.freqToMidi(f), 0.12)
    }
}
