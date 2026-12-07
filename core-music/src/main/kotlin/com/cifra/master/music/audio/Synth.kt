package com.cifra.master.music.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Síntese de cordas dedilhadas (Karplus-Strong estendido): gera som de violão sem amostras gravadas,
 * totalmente offline. Retorna PCM 16 bits mono.
 */
object StringSynth {

    enum class Timbre(val brightness: Double, val decay: Double) {
        NYLON(0.35, 0.9965),
        STEEL(0.6, 0.9978),
    }

    /** Uma corda pluck: [midi] nota, [startSec] atraso (para efeito de rasgueado). */
    data class Pluck(val midi: Int, val startSec: Double, val velocity: Double = 1.0)

    fun render(plucks: List<Pluck>, sampleRate: Int = 44100, durationSec: Double = 2.6, timbre: Timbre = Timbre.NYLON, seed: Int = 7): ShortArray {
        val total = (durationSec * sampleRate).toInt()
        val mix = DoubleArray(total)
        val rnd = Random(seed)
        for (p in plucks) {
            val freq = PitchMath.midiToFreq(p.midi.toDouble())
            val period = sampleRate / freq
            // o filtro de média introduz meio período de atraso: compensa para afinar corretamente
            val n = kotlin.math.round(period - 0.5).toInt().coerceAtLeast(2)
            val buf = DoubleArray(n) { rnd.nextDouble(-1.0, 1.0) }
            // pré-filtro passa-baixa: timbre mais quente (dedo/unha)
            var prev = 0.0
            for (i in buf.indices) { prev += timbre.brightness * (buf[i] - prev); buf[i] = prev }
            val start = (p.startSec * sampleRate).toInt()
            var idx = 0
            var last = 0.0
            // decaimento mais rápido para notas agudas
            val decay = timbre.decay - (p.midi - 40) * 0.00003
            for (t in start until total) {
                val cur = buf[idx]
                val next = buf[(idx + 1) % n]
                // filtro de média com fração (afinação fina) + perda
                val v = decay * (0.5 * cur + 0.5 * next)
                buf[idx] = v
                idx = (idx + 1) % n
                val attack = if (t - start < 40) (t - start) / 40.0 else 1.0
                last = 0.7 * last + 0.3 * cur
                mix[t] += last * p.velocity * attack
            }
        }
        // ressonância simples de corpo + normalização
        var peak = 1e-9
        for (i in mix.indices) if (kotlin.math.abs(mix[i]) > peak) peak = kotlin.math.abs(mix[i])
        val gain = 0.85 / peak
        val fadeStart = (total * 0.85).toInt()
        return ShortArray(total) { i ->
            val fade = if (i > fadeStart) 1.0 - (i - fadeStart).toDouble() / (total - fadeStart) else 1.0
            (mix[i] * gain * fade * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    /** Rasgueado: cordas tocadas da grave para a aguda com pequeno atraso. */
    fun strum(midiNotes: List<Int>, spreadSec: Double = 0.035, sampleRate: Int = 44100, timbre: Timbre = Timbre.NYLON): ShortArray =
        render(midiNotes.mapIndexed { i, m -> Pluck(m, i * spreadSec, 0.9) }, sampleRate, 2.8, timbre)

    /** Arpejo: uma corda de cada vez. */
    fun arpeggio(midiNotes: List<Int>, stepSec: Double = 0.22, sampleRate: Int = 44100, timbre: Timbre = Timbre.NYLON): ShortArray =
        render(midiNotes.mapIndexed { i, m -> Pluck(m, i * stepSec, 0.85) }, sampleRate, midiNotes.size * stepSec + 2.0, timbre)

    /** Clique de metrônomo (senoide amortecida). */
    fun click(freq: Double, sampleRate: Int = 44100, durationSec: Double = 0.03, amplitude: Double = 0.8): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 140)
            (sin(2 * PI * freq * t) * env * amplitude * Short.MAX_VALUE).toInt().toShort()
        }
    }

    /** Tom de referência (para afinar de ouvido). */
    fun tone(freq: Double, sampleRate: Int = 44100, durationSec: Double = 1.5): ShortArray =
        render(listOf(Pluck(PitchMath.freqToMidi(freq).let { kotlin.math.round(it).toInt() }, 0.0)), sampleRate, durationSec, Timbre.STEEL)
}
