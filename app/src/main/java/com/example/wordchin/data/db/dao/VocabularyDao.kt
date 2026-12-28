package com.example.wordchin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.wordchin.data.db.entity.WordLifecycleEntity
import com.example.wordchin.domain.model.VocabularyStatus

@Dao
interface VocabularyDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOrIgnoreWords(words: List<WordLifecycleEntity>)

    @Query("SELECT * FROM vocabulary_lifecycle WHERE normalizedWord = :word LIMIT 1")
    suspend fun getWordLifecycle(word: String): WordLifecycleEntity?

    @Query("SELECT normalizedWord FROM vocabulary_lifecycle WHERE status = 'DISCOVERED'")
    suspend fun getDiscoveredWords(): List<String>

    @Query(
        "SELECT * FROM vocabulary_lifecycle WHERE status = 'DISCOVERED' " +
            "ORDER BY COALESCE(discoveredAtTimestamp, updatedAt) ASC, updatedAt ASC, normalizedWord ASC"
    )
    suspend fun getDiscoveredWordsOrdered(): List<WordLifecycleEntity>

    @Query("SELECT normalizedWord FROM vocabulary_lifecycle WHERE status = 'ACTIVE'")
    suspend fun getActiveWords(): List<String>

    @Query("SELECT normalizedWord FROM vocabulary_lifecycle WHERE status = 'AVAILABLE'")
    suspend fun getAvailableWords(): List<String>

    @Query("SELECT COUNT(*) FROM vocabulary_lifecycle WHERE status = :status")
    suspend fun countByStatus(status: VocabularyStatus): Int

    @Query("UPDATE vocabulary_lifecycle SET status = :status, activeStageId = :activeStageId, activeLevelId = :activeStageId, updatedAt = :updatedAt WHERE normalizedWord = :word")
    suspend fun updateWordStatus(
        word: String,
        status: VocabularyStatus,
        activeStageId: Long?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE vocabulary_lifecycle SET status = :status, activeStageId = :activeStageId, activeLevelId = :activeStageId, updatedAt = :updatedAt WHERE normalizedWord IN (:words)")
    suspend fun updateWordsStatus(
        words: List<String>,
        status: VocabularyStatus,
        activeStageId: Long?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE vocabulary_lifecycle SET status = 'AVAILABLE', activeStageId = NULL, activeLevelId = NULL, updatedAt = :updatedAt WHERE (activeStageId = :stageId OR activeLevelId = :stageId) AND status = 'ACTIVE'")
    suspend fun returnActiveWordsToAvailable(stageId: Long, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE vocabulary_lifecycle SET status = 'DISCOVERED', activeStageId = NULL, activeLevelId = NULL, discoveredAtTimestamp = :timestamp, updatedAt = :timestamp WHERE normalizedWord IN (:words)")
    suspend fun markWordsDiscovered(words: List<String>, timestamp: Long = System.currentTimeMillis()): Int

    @Query(
        "UPDATE vocabulary_lifecycle SET status = 'AVAILABLE', activeStageId = NULL, activeLevelId = NULL, " +
            "discoveredAtTimestamp = NULL, updatedAt = :updatedAt " +
            "WHERE status = 'DISCOVERED' AND normalizedWord IN (:words)"
    )
    suspend fun recycleDiscoveredWordsToAvailable(
        words: List<String>,
        updatedAt: Long = System.currentTimeMillis()
    ): Int

    @Query("DELETE FROM vocabulary_lifecycle WHERE normalizedWord IN (:words)")
    suspend fun deleteWords(words: List<String>): Int

    @Query("UPDATE vocabulary_lifecycle SET status = 'AVAILABLE', activeStageId = NULL, activeLevelId = NULL, discoveredAtTimestamp = NULL, updatedAt = :updatedAt")
    suspend fun resetAllWordsToAvailable(updatedAt: Long = System.currentTimeMillis()): Int

    @Transaction
    suspend fun transitionWordsToActive(stageId: Long, words: List<String>) {
        updateWordsStatus(
            words = words,
            status = VocabularyStatus.ACTIVE,
            activeStageId = stageId,
            updatedAt = System.currentTimeMillis()
        )
    }
}
