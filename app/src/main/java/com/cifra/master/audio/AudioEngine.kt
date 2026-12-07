package com.cifra.master.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import com.cifra.master.music.Tuning
import com.cifra.master.music.Voicing
import com.cifra.master.music.audio.PitchMath
import com.cifra.master.music.audio.StringSynth
import com.cifra.master.music.audio.YinPitchDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SR = 44100

/** Reprodução de acordes e notas sintetizados (sem internet, sem amostras). */
class ChordPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var track: AudioTrack? = null
    var timbre: StringSynth.Timbre = StringSynth.Timbre.NYLON

    fun strum(voicing: Voicing) = play { StringSynth.strum(voicing.midi.filterNotNull(), timbre = timbre) }
    fun arpeggio(voicing: Voicing) = play { StringSynth.arpeggio(voicing.midi.filterNotNull(), timbre = timbre) }
    fun note(midi: Int) = play { StringSynth.render(listOf(StringSynth.Pluck(midi, 0.0)), durationSec = 2.0, timbre = timbre) }
    fun notes(midis: List<Int>) = play { StringSynth.strum(midis, spreadSec = 0.02, timbre = timbre) }
    fun referenceTone(midi: Int) = play { StringSynth.render(listOf(StringSynth.Pluck(midi, 0.0)), durationSec = 3.0, timbre = StringSynth.Timbre.STEEL) }

    private fun play(generate: () -> ShortArray) {
        scope.launch {
            val pcm = generate()
            withContext(Dispatchers.Main) { playPcm(pcm) }
        }
    }

    private fun playPcm(pcm: ShortArray) {
        runCatching { track?.stop(); track?.release() }
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(SR).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        t.write(pcm, 0, pcm.size)
        t.play()
        track = t
    }

    fun release() {
        runCatching { track?.stop(); track?.release() }
        track = null
    }
}

data class MetronomeState(
    val running: Boolean = false,
    val bpm: Int = 90,
    val beatsPerBar: Int = 4,
    val subdivision: Int = 1,
    val accentFirst: Boolean = true,
    val currentBeat: Int = -1,
    val currentSub: Int = 0,
)

/** Metrônomo com escrita contínua no AudioTrack (tempo preciso, sem depender de timers da UI). */
class MetronomeEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private val _state = MutableStateFlow(MetronomeState())
    val state: StateFlow<MetronomeState> = _state.asStateFlow()

    private val accent = StringSynth.click(1760.0, amplitude = 0.95)
    private val normal = StringSynth.click(1175.0, amplitude = 0.75)
    private val sub = StringSynth.click(880.0, amplitude = 0.4)

    fun configure(bpm: Int? = null, beats: Int? = null, subdivision: Int? = null, accentFirst: Boolean? = null) {
        _state.value = _state.value.copy(
            bpm = (bpm ?: _state.value.bpm).coerceIn(30, 260),
            beatsPerBar = beats ?: _state.value.beatsPerBar,
            subdivision = subdivision ?: _state.value.subdivision,
            accentFirst = accentFirst ?: _state.value.accentFirst,
        )
    }

    fun toggle() = if (_state.value.running) stop() else start()

    fun start() {
        if (job?.isActive == true) return
        _state.value = _state.value.copy(running = true)
        job = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(SR, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(SR).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf * 2)
                .build()
            track.play()
            var beat = 0
            var subIdx = 0
            try {
                while (isActive && _state.value.running) {
                    val s = _state.value
                    val subLen = (SR * 60.0 / s.bpm / s.subdivision).toInt()
                    val click = when {
                        subIdx > 0 -> sub
                        beat == 0 && s.accentFirst -> accent
                        else -> normal
                    }
                    val frame = ShortArray(subLen)
                    click.copyInto(frame, 0, 0, minOf(click.size, subLen))
                    _state.value = s.copy(currentBeat = beat, currentSub = subIdx)
                    track.write(frame, 0, frame.size)
                    subIdx++
                    if (subIdx >= s.subdivision) { subIdx = 0; beat = (beat + 1) % s.beatsPerBar }
                }
            } finally {
                runCatching { track.stop(); track.release() }
                _state.value = _state.value.copy(running = false, currentBeat = -1)
            }
        }
    }

    fun stop() {
        _state.value = _state.value.copy(running = false)
        job?.cancel()
    }
}

data class TunerReading(
    val freq: Double,
    val noteLabel: String,
    val octave: Int,
    val cents: Double,
    val targetString: Int?,
    val targetLabel: String?,
    val centsToTarget: Double?,
)

/** Afinador cromático: microfone + YIN, com indicação da corda mais próxima da afinação escolhida. */
class TunerEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private val _reading = MutableStateFlow<TunerReading?>(null)
    val reading: StateFlow<TunerReading?> = _reading.asStateFlow()
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    @SuppressLint("MissingPermission")
    fun start(tuning: Tuning, a4: Double = 440.0) {
        if (job?.isActive == true) return
        job = scope.launch {
            val size = 4096
            val minBuf = AudioRecord.getMinBufferSize(SR, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val rec = try {
                AudioRecord(MediaRecorder.AudioSource.MIC, SR, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, size * 2))
            } catch (e: Exception) { _running.value = false; return@launch }
            if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); _running.value = false; return@launch }
            val detector = YinPitchDetector(SR, size)
            val shorts = ShortArray(size)
            val floats = FloatArray(size)
            var smoothed = 0.0
            rec.startRecording()
            _running.value = true
            try {
                while (isActive) {
                    var read = 0
                    while (read < size && isActive) {
                        val n = rec.read(shorts, read, size - read)
                        if (n <= 0) break
                        read += n
                    }
                    for (i in 0 until size) floats[i] = shorts[i] / 32768f
                    val f = detector.detect(floats, 60.0, 1100.0)
                    if (f != null && detector.lastProbability > 0.85) {
                        smoothed = if (smoothed == 0.0 || kotlin.math.abs(PitchMath.freqToMidi(f, a4) - PitchMath.freqToMidi(smoothed, a4)) > 0.5) f else smoothed * 0.6 + f * 0.4
                        val r = PitchMath.read(smoothed, a4)
                        val midiF = PitchMath.freqToMidi(smoothed, a4)
                        val target = tuning.openMidi.withIndex().minBy { kotlin.math.abs(it.value - midiF) }
                        val toTarget = (midiF - target.value) * 100.0
                        val close = kotlin.math.abs(toTarget) < 250
                        _reading.value = TunerReading(
                            smoothed, r.note.symbol, r.octave, r.cents,
                            if (close) target.index else null,
                            if (close) PitchMath.noteLabel(target.value) else null,
                            if (close) toTarget else null,
                        )
                    }
                }
            } finally {
                runCatching { rec.stop(); rec.release() }
                _running.value = false
            }
        }
    }

    fun stop() {
        job?.cancel()
        _reading.value = null
    }
}
