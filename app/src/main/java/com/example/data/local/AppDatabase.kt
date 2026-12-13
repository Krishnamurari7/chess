package com.example.data.local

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_games")
data class LocalGameEntity(
    @PrimaryKey val id: String,
    val mode: String, // COMPUTER, OFFLINE_2P, ONLINE
    val whiteName: String,
    val blackName: String,
    val playerColor: String, // WHITE or BLACK
    val opponentName: String,
    val result: String, // IN_PROGRESS, WIN, LOSS, DRAW
    val termination: String,
    val timeControlKey: String,
    val difficultyKey: String,
    val durationSec: Long,
    val moveCount: Int,
    val pgn: String,
    val finalFen: String,
    val whiteTimeMs: Long,
    val blackTimeMs: Long,
    val finished: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_puzzle_progress")
data class LocalPuzzleProgressEntity(
    @PrimaryKey val puzzleId: String,
    val solved: Boolean,
    val attempts: Int,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_lesson_progress")
data class LocalLessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val completed: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_achievements")
data class LocalAchievementEntity(
    @PrimaryKey val achievementId: String,
    val unlockedAtMillis: Long
)

@Dao
interface LocalGameDao {
    @Query("SELECT * FROM local_games ORDER BY updatedAtMillis DESC")
    fun observeAllGames(): Flow<List<LocalGameEntity>>

    @Query("SELECT * FROM local_games WHERE finished = 1 ORDER BY updatedAtMillis DESC LIMIT :limit")
    fun observeCompletedGames(limit: Int = 50): Flow<List<LocalGameEntity>>

    @Query("SELECT * FROM local_games WHERE finished = 0 ORDER BY updatedAtMillis DESC LIMIT 1")
    fun observeLatestUnfinishedGame(): Flow<LocalGameEntity?>

    @Query("SELECT * FROM local_games WHERE id = :id LIMIT 1")
    suspend fun getGameById(id: String): LocalGameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGame(game: LocalGameEntity)

    @Query("DELETE FROM local_games WHERE id = :id")
    suspend fun deleteGame(id: String)

    @Query("DELETE FROM local_games")
    suspend fun clearAll()
}

@Dao
interface LocalProgressDao {
    @Query("SELECT * FROM local_puzzle_progress")
    fun observePuzzleProgress(): Flow<List<LocalPuzzleProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPuzzleProgress(item: LocalPuzzleProgressEntity)

    @Query("SELECT * FROM local_lesson_progress")
    fun observeLessonProgress(): Flow<List<LocalLessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(item: LocalLessonProgressEntity)

    @Query("SELECT * FROM local_achievements")
    fun observeAchievements(): Flow<List<LocalAchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockAchievement(item: LocalAchievementEntity)

    @Query("DELETE FROM local_puzzle_progress")
    suspend fun clearPuzzles()

    @Query("DELETE FROM local_lesson_progress")
    suspend fun clearLessons()

    @Query("DELETE FROM local_achievements")
    suspend fun clearAchievements()
}

@Database(
    entities = [
        LocalGameEntity::class,
        LocalPuzzleProgressEntity::class,
        LocalLessonProgressEntity::class,
        LocalAchievementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun localGameDao(): LocalGameDao
    abstract fun localProgressDao(): LocalProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "chessarena365_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class LocalChessRepository(private val db: AppDatabase) {
    val completedGames: Flow<List<LocalGameEntity>> = db.localGameDao().observeCompletedGames(50)
    val latestUnfinishedGame: Flow<LocalGameEntity?> = db.localGameDao().observeLatestUnfinishedGame()
    val puzzleProgress: Flow<List<LocalPuzzleProgressEntity>> = db.localProgressDao().observePuzzleProgress()
    val lessonProgress: Flow<List<LocalLessonProgressEntity>> = db.localProgressDao().observeLessonProgress()
    val achievements: Flow<List<LocalAchievementEntity>> = db.localProgressDao().observeAchievements()

    suspend fun saveGame(game: LocalGameEntity) = db.localGameDao().upsertGame(game)

    suspend fun deleteGame(id: String) = db.localGameDao().deleteGame(id)

    suspend fun recordPuzzleAttempt(puzzleId: String, solved: Boolean, previousAttempts: Int) {
        db.localProgressDao().upsertPuzzleProgress(
            LocalPuzzleProgressEntity(
                puzzleId = puzzleId,
                solved = solved,
                attempts = previousAttempts + 1,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun markLessonCompleted(lessonId: String) {
        db.localProgressDao().upsertLessonProgress(
            LocalLessonProgressEntity(
                lessonId = lessonId,
                completed = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun unlockAchievement(achievementId: String) {
        db.localProgressDao().unlockAchievement(
            LocalAchievementEntity(
                achievementId = achievementId,
                unlockedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearAllLocalData() {
        db.localGameDao().clearAll()
        db.localProgressDao().clearPuzzles()
        db.localProgressDao().clearLessons()
        db.localProgressDao().clearAchievements()
    }
}
