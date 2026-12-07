package com.cifra.master.ui.songs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cifra.master.AppContainer
import com.cifra.master.data.SongEntity
import com.cifra.master.music.CapoAdvisor
import com.cifra.master.music.CapoOption
import com.cifra.master.music.Chord
import com.cifra.master.music.Key
import com.cifra.master.music.KeyCandidate
import com.cifra.master.music.KeyDetector
import com.cifra.master.music.KeyMode
import com.cifra.master.music.SheetLine
import com.cifra.master.music.SheetParser
import com.cifra.master.music.TranspositionPlan
import com.cifra.master.music.mod12
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado derivado de uma música, pronto para a interface. */
data class SongUi(
    val song: SongEntity,
    val originalKey: Key,
    val keyDetected: KeyCandidate?,
    val plan: TranspositionPlan,
    val displayText: String,
    val lines: List<SheetLine>,
    val suspiciousCount: Int,
    val chordCount: Int,
) {
    val soundingKey: Key get() = plan.soundingKey
    val shapeKey: Key get() = plan.shapeKey
    val capoActive: Boolean get() = plan.capo > 0
}

@OptIn(FlowPreview::class)
class SongViewModel(private val c: AppContainer, private val songId: Long) : ViewModel() {

    private val songFlow = c.songs.observe(songId)

    val ui: StateFlow<SongUi?> = songFlow.filterNotNull().map { s -> withContext(Dispatchers.Default) { derive(s) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val missing: StateFlow<Boolean> = songFlow.map { it == null }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _capoOptions = MutableStateFlow<List<CapoOption>?>(null)
    val capoOptions: StateFlow<List<CapoOption>?> = _capoOptions.asStateFlow()

    private var saveJob: Job? = null

    init {
        viewModelScope.launch { c.songs.touch(songId) }
    }

    private fun derive(s: SongEntity): SongUi {
        val chords = SheetParser.chordsOf(s.content)
        val ranked = if (s.keyConfirmed && s.originalKey != null) null else KeyDetector.rank(chords).firstOrNull()
        val original = s.originalKey?.let { Key.parse(it) } ?: ranked?.key ?: Key.parse("C")!!
        val plan = TranspositionPlan(original, mod12(s.semitones), if (s.capoEnabled) s.capo else 0)
        val text = plan.apply(s.content, lenient = true)
        val lines = SheetParser.parse(text, lenient = true)
        return SongUi(s, original, ranked, plan, text, lines, lines.sumOf { it.suspicious.size }, chords.size)
    }

    private fun update(transform: (SongEntity) -> SongEntity) {
        viewModelScope.launch {
            val cur = c.songs.get(songId) ?: return@launch
            c.songs.save(transform(cur))
        }
    }

    /** Escolhe o novo tom (tônica em classe de altura); mantém o modo do original. */
    fun setTargetKey(pc: Int) = update { s ->
        val orig = s.originalKey?.let { Key.parse(it) } ?: ui.value?.originalKey ?: return@update s
        s.copy(semitones = mod12(pc - orig.tonic.pc))
    }

    fun shift(delta: Int) = update { it.copy(semitones = mod12(it.semitones + delta)) }
    fun resetKey() = update { it.copy(semitones = 0) }

    fun setOriginalKey(key: Key) = update { s ->
        // mantém o tom atual escolhido, se possível
        val currentSounding = ui.value?.soundingKey
        val newSemis = if (currentSounding != null && s.semitones != 0) mod12(currentSounding.tonic.pc - key.tonic.pc) else 0
        s.copy(originalKey = key.symbol, keyConfirmed = true, semitones = newSemis)
    }

    fun confirmDetectedKey() = ui.value?.let { setOriginalKey(it.originalKey) }

    fun computeCapoOptions() {
        val u = ui.value ?: return
        _capoOptions.value = null
        viewModelScope.launch(Dispatchers.Default) {
            val plan0 = u.plan.copy(capo = 0)
            val sounding = SheetParser.chordsOf(u.song.content).map { plan0.applyChord(it) }
            _capoOptions.value = CapoAdvisor.evaluate(sounding, plan0.soundingKey, c.settings.state.value.tuning)
        }
    }

    fun applyCapo(capo: Int) = update { it.copy(capo = capo, capoEnabled = capo > 0) }
    fun setCapoEnabled(enabled: Boolean) = update { it.copy(capoEnabled = enabled && it.capo > 0) }

    fun updateContent(text: String) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(600)
            val cur = c.songs.get(songId) ?: return@launch
            c.songs.save(cur.copy(content = text))
        }
    }

    fun rename(title: String, artist: String) = update { it.copy(title = title.ifBlank { it.title }, artist = artist) }
    fun toggleFavorite() = update { it.copy(favorite = !it.favorite) }
    fun setScrollSpeed(v: Float) = update { it.copy(scrollSpeed = v) }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            c.songs.get(songId)?.sourcePages?.lines()?.firstOrNull()?.let { java.io.File(it).parentFile?.deleteRecursively() }
            c.songs.delete(songId)
            onDone()
        }
    }

    /** Acorde exibido (forma tocada) → para o diagrama ao tocar numa cifra. */
    fun displayedChord(chord: Chord): Chord = chord

    companion object {
        /** Rótulos dos 12 tons para o seletor, com a grafia preferida para o modo. */
        fun keyOptions(mode: KeyMode): List<Key> = (0 until 12).map { Key.preferred(it, mode) }

        fun keyLabel(k: Key): String = if (k.mode == KeyMode.MAJOR && k.tonic.pc == 1) "Db/C#" else k.symbol
    }
}
