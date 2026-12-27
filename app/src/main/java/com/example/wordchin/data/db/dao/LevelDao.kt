package com.example.wordchin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.wordchin.data.db.entity.LevelEntity
import com.example.wordchin.data.db.entity.LevelWordEntity

@Dao
interface LevelDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLevel(level: LevelEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLevelWords(words: List<LevelWordEntity>)

    @Query("SELECT * FROM game_levels WHERE id = :id LIMIT 1")
    suspend fun getLevel(id: Long): LevelEntity?

    @Query("SELECT * FROM game_levels WHERE levelNumber = :levelNumber LIMIT 1")
    suspend fun getLevelByNumber(levelNumber: Int): LevelEntity?

    @Query("SELECT * FROM game_levels WHERE isCompleted = 0 ORDER BY levelNumber DESC LIMIT 1")
    suspend fun getLatestUncompletedLevel(): LevelEntity?

    @Query("SELECT * FROM game_levels ORDER BY levelNumber DESC LIMIT 1")
    suspend fun getHighestLevel(): LevelEntity?

    @Query("SELECT * FROM game_levels WHERE isCompleted = 1 ORDER BY levelNumber ASC")
    suspend fun getAllCompletedLevels(): List<LevelEntity>

    @Query("SELECT * FROM level_words WHERE levelId = :levelId")
    suspend fun getLevelWords(levelId: Long): List<LevelWordEntity>

    @Query("SELECT * FROM level_words WHERE levelId = :levelId AND isActive = 1")
    suspend fun getActiveWordsForLevel(levelId: Long): List<LevelWordEntity>

    @Query("SELECT * FROM level_words WHERE levelId = :levelId AND isActive = 0")
    suspend fun getReservedWordsForLevel(levelId: Long): List<LevelWordEntity>

    @Query("UPDATE level_words SET isDiscovered = 1, discoveredAt = :timestamp WHERE levelId = :levelId AND normalizedWord = :word")
    suspend fun markLevelWordDiscovered(
        levelId: Long,
        word: String,
        timestamp: Long = System.currentTimeMillis()
    ): Int

    @Query("UPDATE game_levels SET isCompleted = 1, scoreEarned = :finalScore, completedAt = :completedAt WHERE id = :levelId")
    suspend fun markLevelCompleted(
        levelId: Long,
        finalScore: Int,
        completedAt: Long = System.currentTimeMillis()
    ): Int

    @Query("UPDATE game_levels SET scoreEarned = :score WHERE id = :levelId")
    suspend fun updateLevelScore(levelId: Long, score: Int)

    @Update
    suspend fun updateLevel(level: LevelEntity)

    @Query("SELECT COALESCE(SUM(scoreEarned), 0) FROM game_levels WHERE isCompleted = 1")
    suspend fun getTotalScoreAllCompletedLevels(): Int

    @Query("SELECT COUNT(*) FROM game_levels WHERE isCompleted = 1")
    suspend fun countCompletedLevels(): Int
}
