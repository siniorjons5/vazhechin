package com.example.wordchin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity

@Dao
interface StageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStage(stage: StageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStageWords(words: List<StageWordEntity>)

    @Query("SELECT * FROM game_stages WHERE id = :id LIMIT 1")
    suspend fun getStage(id: Long): StageEntity?

    @Query("SELECT * FROM game_stages WHERE stageNumber = :stageNumber LIMIT 1")
    suspend fun getStageByNumber(stageNumber: Long): StageEntity?

    @Query("SELECT * FROM game_stages WHERE isCompleted = 0 ORDER BY stageNumber DESC LIMIT 1")
    suspend fun getLatestUncompletedStage(): StageEntity?

    @Query("SELECT * FROM game_stages ORDER BY stageNumber DESC LIMIT 1")
    suspend fun getHighestStage(): StageEntity?

    @Query("SELECT * FROM game_stages WHERE isCompleted = 1 ORDER BY stageNumber ASC")
    suspend fun getAllCompletedStages(): List<StageEntity>

    @Query("SELECT * FROM stage_words WHERE stageId = :stageId")
    suspend fun getStageWords(stageId: Long): List<StageWordEntity>

    @Query("SELECT * FROM stage_words WHERE stageId = :stageId AND normalizedWord = :word LIMIT 1")
    suspend fun getStageWord(stageId: Long, word: String): StageWordEntity?

    @Query("UPDATE stage_words SET isDiscovered = 1, discoveredAt = :timestamp, rewardAwarded = :reward WHERE stageId = :stageId AND normalizedWord = :word")
    suspend fun markStageWordDiscovered(
        stageId: Long,
        word: String,
        reward: Long,
        timestamp: Long = System.currentTimeMillis()
    ): Int

    @Query("UPDATE game_stages SET isCompleted = 1, scoreEarned = :finalScore, completedAt = :completedAt WHERE id = :stageId")
    suspend fun markStageCompleted(
        stageId: Long,
        finalScore: Long,
        completedAt: Long = System.currentTimeMillis()
    ): Int

    @Query("UPDATE game_stages SET scoreEarned = :score WHERE id = :stageId")
    suspend fun updateStageScore(stageId: Long, score: Long)

    @Update
    suspend fun updateStage(stage: StageEntity)

    @Query("SELECT COALESCE(SUM(scoreEarned), 0) FROM game_stages")
    suspend fun getTotalScore(): Long

    @Query("SELECT COUNT(*) FROM game_stages WHERE isCompleted = 1")
    suspend fun countCompletedStages(): Long

    @Query("SELECT COUNT(DISTINCT normalizedWord) FROM stage_words WHERE isDiscovered = 1")
    suspend fun countDistinctDiscoveredWords(): Int

    @Query("DELETE FROM stage_words WHERE stageId = :stageId")
    suspend fun deleteStageWords(stageId: Long)

    @Query("DELETE FROM game_stages WHERE id = :stageId")
    suspend fun deleteStageById(stageId: Long)

    @Query("DELETE FROM stage_words")
    suspend fun deleteAllStageWords()

    @Query("DELETE FROM game_stages")
    suspend fun deleteAllStages()
}
