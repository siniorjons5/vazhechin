package com.example.wordchin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.wordchin.data.db.entity.PendingWordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingWordDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWord(entity: PendingWordEntity): Long

    @Query("SELECT * FROM pending_discovered_words ORDER BY foundAtStageNumber DESC, savedAt DESC, normalizedWord ASC")
    suspend fun getAllPendingWords(): List<PendingWordEntity>

    @Query("SELECT * FROM pending_discovered_words ORDER BY foundAtStageNumber DESC, savedAt DESC, normalizedWord ASC")
    fun observeAllPendingWords(): Flow<List<PendingWordEntity>>

    @Query("SELECT * FROM pending_discovered_words WHERE normalizedWord = :normalizedWord LIMIT 1")
    suspend fun getWord(normalizedWord: String): PendingWordEntity?

    @Query("SELECT * FROM pending_discovered_words WHERE isUsed = 0 AND foundAtStageNumber <= :maxFoundAtStage")
    suspend fun getEligiblePendingWords(maxFoundAtStage: Long): List<PendingWordEntity>

    @Query("UPDATE pending_discovered_words SET isUsed = 1, usedAtStageNumber = :usedAtStageNumber WHERE normalizedWord = :normalizedWord")
    suspend fun markWordUsed(normalizedWord: String, usedAtStageNumber: Long)

    @Query("UPDATE pending_discovered_words SET isUsed = 0, usedAtStageNumber = NULL WHERE usedAtStageNumber = :stageNumber")
    suspend fun unmarkWordsUsedForStage(stageNumber: Long)

    @Query("DELETE FROM pending_discovered_words WHERE normalizedWord IN (:words)")
    suspend fun deleteWords(words: List<String>): Int

    @Query("UPDATE pending_discovered_words SET isUsed = 0, usedAtStageNumber = NULL")
    suspend fun resetAllUsage()

    @Query("SELECT COUNT(*) FROM pending_discovered_words")
    suspend fun countAll(): Int
}
