package com.cifra.master

import android.app.Application
import android.net.Uri
import com.cifra.master.audio.ChordPlayer
import com.cifra.master.audio.MetronomeEngine
import com.cifra.master.audio.TunerEngine
import com.cifra.master.data.AppDatabase
import com.cifra.master.data.ChordRepository
import com.cifra.master.data.SettingsRepository
import com.cifra.master.data.SongRepository
import com.cifra.master.export.Exporter
import com.cifra.master.importer.SongImporter
import kotlinx.coroutines.flow.MutableStateFlow

/** Injeção de dependências manual: simples, explícita e sem bibliotecas extras. */
class AppContainer(app: Application) {
    val database = AppDatabase.create(app)
    val songs = SongRepository(database.songs())
    val chords = ChordRepository(database.chords())
    val settings = SettingsRepository(app)
    val importer = SongImporter(app)
    val exporter = Exporter(app)
    val player = ChordPlayer()
    val metronome = MetronomeEngine()
    val tuner = TunerEngine()

    /** Arquivo recebido de outro app (compartilhar / abrir com), aguardando importação. */
    val pendingImport = MutableStateFlow<Uri?>(null)
    val pendingText = MutableStateFlow<String?>(null)
}

class CifraMasterApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
