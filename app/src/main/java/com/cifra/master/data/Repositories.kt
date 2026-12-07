package com.cifra.master.data

import com.cifra.master.music.Chord
import com.cifra.master.music.ChordParser
import com.cifra.master.music.Key
import com.cifra.master.music.KeyDetector
import com.cifra.master.music.SheetParser
import kotlinx.coroutines.flow.Flow

class SongRepository(private val dao: SongDao) {
    val all: Flow<List<SongEntity>> = dao.observeAll()
    val favorites: Flow<List<SongEntity>> = dao.observeFavorites()
    fun recent(limit: Int = 5) = dao.observeRecent(limit)
    fun observe(id: Long) = dao.observe(id)
    suspend fun get(id: Long) = dao.get(id)
    suspend fun touch(id: Long) = dao.touch(id)
    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun save(song: SongEntity): Long =
        if (song.id == 0L) dao.insert(song) else { dao.update(song.copy(updatedAt = System.currentTimeMillis())); song.id }

    /** Cria uma música a partir de texto, detectando o tom automaticamente. */
    suspend fun createFromText(title: String, artist: String, content: String, key: Key? = null, sourceType: String = "text",
                               sourcePages: String? = null, overlayJson: String? = null, capo: Int = 0): Long {
        val detected = key ?: KeyDetector.detect(SheetParser.chordsOf(content))?.key
        return dao.insert(
            SongEntity(
                title = title.ifBlank { "Música sem título" }, artist = artist, content = content,
                originalKey = detected?.symbol, keyConfirmed = key != null, sourceType = sourceType,
                sourcePages = sourcePages, overlayJson = overlayJson, importedContent = content,
                capo = capo, capoEnabled = capo > 0,
            ),
        )
    }
}

class ChordRepository(private val dao: ChordDao) {
    val favorites = dao.observeFavorites()
    val history = dao.observeHistory(24)
    fun isFavorite(symbol: String) = dao.isFavorite(symbol)
    suspend fun toggleFavorite(symbol: String, currentlyFavorite: Boolean) =
        if (currentlyFavorite) dao.removeFavorite(symbol) else dao.addFavorite(FavoriteChordEntity(symbol))
    suspend fun recordView(chord: Chord) = dao.addHistory(ChordHistoryEntity(chord.canonicalSymbol))
    suspend fun clearHistory() = dao.clearHistory()

    companion object {
        fun parse(symbol: String): Chord? = ChordParser.parse(symbol)
    }
}
