package com.example.wordchin.data.repository

import com.example.wordchin.data.db.dao.StageDao
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.domain.validator.PersianNormalizer

interface StageRepository {
    suspend fun saveStageWithWords(
        stage: StageEntity,
        words: List<StageWordEntity>
    ): Long

    suspend fun getStage(id: Long): StageEntity?
    suspend fun getStageByNumber(stageNumber: Long): StageEntity?
    suspend fun getLatestUncompletedStage(): StageEntity?
    suspend fun getStageWords(stageId: Long): List<StageWordEntity>
    suspend fun getStageWord(stageId: Long, word: String): StageWordEntity?
    suspend fun addStageWord(stageWord: StageWordEntity) {}
    suspend fun markWordDiscovered(stageId: Long, word: String, reward: Long): Boolean
    suspend fun updateStageScore(stageId: Long, score: Long)
    suspend fun completeStage(stageId: Long, finalScore: Long)
    suspend fun getTotalScore(): Long
    suspend fun getHighestStageNumber(): Long
    suspend fun countCompletedStages(): Long
    suspend fun countDistinctDiscoveredWords(): Int = -1
    suspend fun deleteStage(stageId: Long) {}
    suspend fun resetAllStages() {}
}

class RoomStageRepository(
    private val stageDao: StageDao
) : StageRepository {

    override suspend fun saveStageWithWords(
        stage: StageEntity,
        words: List<StageWordEntity>
    ): Long {
        val stageId = stageDao.insertStage(stage)
        val wordsWithStageId = words.map {
            it.copy(
                stageId = stageId,
                normalizedWord = PersianNormalizer.normalize(it.normalizedWord)
            )
        }
        stageDao.insertStageWords(wordsWithStageId)
        return stageId
    }

    override suspend fun addStageWord(stageWord: StageWordEntity) {
        stageDao.insertStageWords(
            listOf(
                stageWord.copy(
                    normalizedWord = PersianNormalizer.normalize(stageWord.normalizedWord)
                )
            )
        )
    }

    override suspend fun getStage(id: Long): StageEntity? = stageDao.getStage(id)

    override suspend fun getStageByNumber(stageNumber: Long): StageEntity? =
        stageDao.getStageByNumber(stageNumber)

    override suspend fun getLatestUncompletedStage(): StageEntity? =
        stageDao.getLatestUncompletedStage()

    override suspend fun getStageWords(stageId: Long): List<StageWordEntity> =
        stageDao.getStageWords(stageId)

    override suspend fun getStageWord(stageId: Long, word: String): StageWordEntity? {
        val clean = PersianNormalizer.normalize(word)
        return stageDao.getStageWord(stageId, clean)
    }

    override suspend fun markWordDiscovered(stageId: Long, word: String, reward: Long): Boolean {
        val clean = PersianNormalizer.normalize(word)
        val updated = stageDao.markStageWordDiscovered(stageId, clean, reward)
        return updated > 0
    }

    override suspend fun updateStageScore(stageId: Long, score: Long) {
        stageDao.updateStageScore(stageId, score)
    }

    override suspend fun completeStage(stageId: Long, finalScore: Long) {
        stageDao.markStageCompleted(stageId, finalScore)
    }

    override suspend fun getTotalScore(): Long = stageDao.getTotalScore()

    override suspend fun getHighestStageNumber(): Long =
        stageDao.getHighestStage()?.stageNumber ?: 0L

    override suspend fun countCompletedStages(): Long = stageDao.countCompletedStages()

    override suspend fun countDistinctDiscoveredWords(): Int = stageDao.countDistinctDiscoveredWords()

    override suspend fun deleteStage(stageId: Long) {
        stageDao.deleteStageWords(stageId)
        stageDao.deleteStageById(stageId)
    }

    override suspend fun resetAllStages() {
        stageDao.deleteAllStageWords()
        stageDao.deleteAllStages()
    }
}
