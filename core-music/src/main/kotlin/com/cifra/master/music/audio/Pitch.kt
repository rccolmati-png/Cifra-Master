package com.cifra.master.music.audio

import com.cifra.master.music.NoteName
import com.cifra.master.music.mod12
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/** Conversões entre frequência e nota (temperamento igual). */
object PitchMath {
    fun midiToFreq(midi: Double, a4: Double = 440.0): Double = a4 * 2.0.pow((midi - 69.0) / 12.0)
    fun freqToMidi(freq: Double, a4: Double = 440.0): Double = 69.0 + 12.0 * ln(freq / a4) / ln(2.0)

    data class Reading(val freq: Double, val midi: Int, val note: NoteName, val octave: Int, val cents: Double)

    fun read(freq: Double, a4: Double = 440.0): Reading {
        val m = freqToMidi(freq, a4)
        val nearest = m.roundToInt()
        return Reading(freq, nearest, NoteName.common(nearest), nearest / 12 - 1, (m - nearest) * 100.0)
    }

    fun noteLabel(midi: Int): String = NoteName.common(mod12(midi)).symbol + (midi / 12 - 1)
}

/**
 * Detecção de altura pelo algoritmo YIN (de Cheveigné & Kawahara, 2002), robusto para violão,
 * que tem harmônicos fortes. Retorna null quando o som não é periódico o bastante.
 */
class YinPitchDetector(private val sampleRate: Int, private val bufferSize: Int, private val threshold: Double = 0.12) {
    private val yin = DoubleArray(bufferSize / 2)

    var lastProbability: Double = 0.0
        private set

    fun detect(buffer: FloatArray, minFreq: Double = 60.0, maxFreq: Double = 1200.0): Double? {
        val half = bufferSize / 2
        // RMS mínimo (silêncio)
        var rms = 0.0
        for (i in 0 until bufferSize) rms += buffer[i] * buffer[i]
        rms = kotlin.math.sqrt(rms / bufferSize)
        if (rms < 0.01) { lastProbability = 0.0; return null }

        yin[0] = 1.0
        var runningSum = 0.0
        for (tau in 1 until half) {
            var sum = 0.0
            for (i in 0 until half) {
                val d = buffer[i] - buffer[i + tau]
                sum += d * d
            }
            runningSum += sum
            yin[tau] = if (runningSum == 0.0) 1.0 else sum * tau / runningSum
        }
        val minTau = (sampleRate / maxFreq).toInt().coerceAtLeast(2)
        val maxTau = (sampleRate / minFreq).toInt().coerceAtMost(half - 2)
        var tau = minTau
        var found = -1
        while (tau < maxTau) {
            if (yin[tau] < threshold) {
                while (tau + 1 < maxTau && yin[tau + 1] < yin[tau]) tau++
                found = tau
                break
            }
            tau++
        }
        if (found < 0) { lastProbability = 0.0; return null }
        lastProbability = 1.0 - yin[found]
        // interpolação parabólica para precisão sub-amostra
        val x0 = if (found < 1) found else found - 1
        val x2 = if (found + 1 < half) found + 1 else found
        val better = if (x0 == found || x2 == found) found.toDouble() else {
            val s0 = yin[x0]; val s1 = yin[found]; val s2 = yin[x2]
            val denom = 2 * (2 * s1 - s2 - s0)
            if (denom == 0.0) found.toDouble() else found + (s2 - s0) / denom
        }
        return sampleRate / better
    }
}
