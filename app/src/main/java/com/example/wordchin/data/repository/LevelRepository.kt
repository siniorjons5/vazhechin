package com.example.wordchin.data.repository

import com.example.wordchin.data.db.dao.LevelDao
import com.example.wordchin.data.db.entity.LevelEntity
import com.example.wordchin.data.db.entity.LevelWordEntity
import com.example.wordchin.domain.validator.PersianNormalizer

interface LevelRepository {
    suspend fun saveLevelWithWords(
        level: LevelEntity,
        activeWords: List<String>,
        reservedWords: List<String>
    ): Long

    suspend fun getLevel(id: Long): LevelEntity?
    suspend fun getLevelByNumber(levelNumber: Int): LevelEntity?
    suspend fun getLatestUncompletedLevel(): LevelEntity?
    suspend fun getLevelWords(levelId: Long): List<LevelWordEntity>
    suspend fun getActiveWordsForLevel(levelId: Long): List<String>
    suspend fun getReservedWordsForLevel(levelId: Long): List<String>
    suspend fun markWordDiscovered(levelId: Long, word: String): Boolean
    suspend fun updateLevelScore(levelId: Long, score: Int)
    suspend fun completeLevel(levelId: Long, finalScore: Int)
    suspend fun getTotalScore(): Int
    suspend fun getCompletedLevelsCount(): Int
}

class RoomLevelRepository(
    private val levelDao: LevelDao
) : LevelRepository {

    override suspend fun saveLevelWithWords(
        level: LevelEntity,
        activeWords: List<String>,
        reservedWords: List<String>
    ): Long {
        val levelId = levelDao.insertLevel(level)

        val activeEntities = activeWords.map { word ->
            LevelWordEntity(
                levelId = levelId,
                normalizedWord = PersianNormalizer.normalize(word),
                isActive = true,
                isDiscovered = false
            )
        }

        val reservedEntities = reservedWords.map { word ->
            LevelWordEntity(
                levelId = levelId,
                normalizedWord = PersianNormalizer.normalize(word),
                isActive = false,
                isDiscovered = false
            )
        }

        levelDao.insertLevelWords(activeEntities + reservedEntities)
        return levelId
    }

    override suspend fun getLevel(id: Long): LevelEntity? = levelDao.getLevel(id)

    override suspend fun getLevelByNumber(levelNumber: Int): LevelEntity? =
        levelDao.getLevelByNumber(levelNumber)

    override suspend fun getLatestUncompletedLevel(): LevelEntity? =
        levelDao.getLatestUncompletedLevel()

    override suspend fun getLevelWords(levelId: Long): List<LevelWordEntity> =
        levelDao.getLevelWords(levelId)

    override suspend fun getActiveWordsForLevel(levelId: Long): List<String> =
        levelDao.getActiveWordsForLevel(levelId).map { it.normalizedWord }

    override suspend fun getReservedWordsForLevel(levelId: Long): List<String> =
        levelDao.getReservedWordsForLevel(levelId).map { it.normalizedWord }

    override suspend fun markWordDiscovered(levelId: Long, word: String): Boolean {
        val clean = PersianNormalizer.normalize(word)
        val updated = levelDao.markLevelWordDiscovered(levelId, clean)
        return updated > 0
    }

    override suspend fun updateLevelScore(levelId: Long, score: Int) {
        levelDao.updateLevelScore(levelId, score)
    }

    override suspend fun completeLevel(levelId: Long, finalScore: Int) {
        levelDao.markLevelCompleted(levelId, finalScore)
    }

    override suspend fun getTotalScore(): Int = levelDao.getTotalScoreAllCompletedLevels()

    override suspend fun getCompletedLevelsCount(): Int = levelDao.countCompletedLevels()
}
