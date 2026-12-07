package com.cifra.master.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Música salva na biblioteca. O texto é sempre guardado no tom original; a transposição é aplicada na exibição. */
@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String = "",
    val content: String,
    /** Tom original (ex.: "D", "Bm"); null se ainda não definido. */
    val originalKey: String? = null,
    /** O usuário confirmou/corrigiu o tom detectado. */
    val keyConfirmed: Boolean = false,
    /** Semitons de transposição em relação ao original (0..11). */
    val semitones: Int = 0,
    val capo: Int = 0,
    val capoEnabled: Boolean = false,
    val favorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = System.currentTimeMillis(),
    /** "text", "image" ou "pdf". */
    val sourceType: String = "text",
    /** Caminhos (armazenamento interno) das páginas originais renderizadas, separados por '\n'. */
    val sourcePages: String? = null,
    /** JSON com as caixas das cifras na imagem original (para exportação no estilo original). */
    val overlayJson: String? = null,
    /** Texto reconhecido na importação (para saber se a estrutura foi alterada depois). */
    val importedContent: String? = null,
    val scrollSpeed: Float = 1f,
)

@Entity(tableName = "favorite_chords")
data class FavoriteChordEntity(@PrimaryKey val symbol: String, val addedAt: Long = System.currentTimeMillis())

@Entity(tableName = "chord_history")
data class ChordHistoryEntity(@PrimaryKey val symbol: String, val viewedAt: Long = System.currentTimeMillis())

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY lastOpenedAt DESC")
    fun observeAll(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE favorite = 1 ORDER BY title COLLATE NOCASE")
    fun observeFavorites(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id = :id")
    fun observe(id: Long): Flow<SongEntity?>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun get(id: Long): SongEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(song: SongEntity): Long

    @Update
    suspend fun update(song: SongEntity)

    @Query("DELETE FROM songs WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE songs SET lastOpenedAt = :time WHERE id = :id")
    suspend fun touch(id: Long, time: Long = System.currentTimeMillis())
}

@Dao
interface ChordDao {
    @Query("SELECT * FROM favorite_chords ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteChordEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_chords WHERE symbol = :symbol)")
    fun isFavorite(symbol: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(f: FavoriteChordEntity)

    @Query("DELETE FROM favorite_chords WHERE symbol = :symbol")
    suspend fun removeFavorite(symbol: String)

    @Query("SELECT * FROM chord_history ORDER BY viewedAt DESC LIMIT :limit")
    fun observeHistory(limit: Int = 20): Flow<List<ChordHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addHistory(h: ChordHistoryEntity)

    @Query("DELETE FROM chord_history")
    suspend fun clearHistory()
}

@Database(entities = [SongEntity::class, FavoriteChordEntity::class, ChordHistoryEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songs(): SongDao
    abstract fun chords(): ChordDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "cifra-master.db").build()
    }
}
