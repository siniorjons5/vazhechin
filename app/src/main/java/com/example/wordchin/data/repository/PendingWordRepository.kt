package com.example.wordchin.data.repository

import com.example.wordchin.data.db.dao.PendingWordDao
import com.example.wordchin.data.db.entity.PendingWordEntity
import com.example.wordchin.domain.validator.PersianNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repository managing user-saved newly discovered words in a dedicated table/bank.
 * Words saved here:
 * - Record the stage number where they were found (`foundAtStageNumber`).
 * - Do NOT grant points or enter the current stage's found words.
 * - Become eligible randomly after [DEFAULT_COOLDOWN_STAGES] stages as regular words only.
 */
interface PendingWordRepository {
    suspend fun savePendingWord(word: String, foundAtStageNumber: Long): Boolean
    suspend fun savePendingWords(words: Collection<String>, foundAtStageNumber: Long): Int
    suspend fun getAllPendingWords(): List<PendingWordEntity>
    fun observeAllPendingWords(): Flow<List<PendingWordEntity>>
    suspend fun getWord(word: String): PendingWordEntity?
    suspend fun contains(word: String): Boolean
    suspend fun getEligibleWords(currentStageNumber: Long, cooldownStages: Long = DEFAULT_COOLDOWN_STAGES): List<PendingWordEntity>
    suspend fun markWordUsed(word: String, usedAtStageNumber: Long)
    suspend fun unmarkWordsUsedForStage(stageNumber: Long)
    suspend fun deleteWords(words: Collection<String>): Int
    suspend fun resetAllUsage()
    suspend fun countAll(): Int

    companion object {
        /** Number of stages to wait before a saved word can randomly appear in future stages. */
        const val DEFAULT_COOLDOWN_STAGES = 3L
    }
}

class RoomPendingWordRepository(
    private val dao: PendingWordDao
) : PendingWordRepository {

    override suspend fun savePendingWord(word: String, foundAtStageNumber: Long): Boolean {
        val clean = PersianNormalizer.normalize(word)
        if (clean.isEmpty()) return false
        val rowId = dao.insertWord(
            PendingWordEntity(
                normalizedWord = clean,
                foundAtStageNumber = foundAtStageNumber.coerceAtLeast(1L)
            )
        )
        return rowId != -1L
    }

    override suspend fun savePendingWords(words: Collection<String>, foundAtStageNumber: Long): Int {
        var added = 0
        words.forEach { raw ->
            if (savePendingWord(raw, foundAtStageNumber)) added++
        }
        return added
    }

    override suspend fun getAllPendingWords(): List<PendingWordEntity> = dao.getAllPendingWords()

    override fun observeAllPendingWords(): Flow<List<PendingWordEntity>> = dao.observeAllPendingWords()

    override suspend fun getWord(word: String): PendingWordEntity? {
        val clean = PersianNormalizer.normalize(word)
        if (clean.isEmpty()) return null
        return dao.getWord(clean)
    }

    override suspend fun contains(word: String): Boolean = getWord(word) != null

    override suspend fun getEligibleWords(currentStageNumber: Long, cooldownStages: Long): List<PendingWordEntity> {
        val maxFoundStage = currentStageNumber - cooldownStages.coerceAtLeast(0L)
        if (maxFoundStage < 1L) return emptyList()
        return dao.getEligiblePendingWords(maxFoundStage)
    }

    override suspend fun markWordUsed(word: String, usedAtStageNumber: Long) {
        val clean = PersianNormalizer.normalize(word)
        if (clean.isNotEmpty()) {
            dao.markWordUsed(clean, usedAtStageNumber)
        }
    }

    override suspend fun unmarkWordsUsedForStage(stageNumber: Long) {
        dao.unmarkWordsUsedForStage(stageNumber)
    }

    override suspend fun deleteWords(words: Collection<String>): Int {
        val cleaned = words.map { PersianNormalizer.normalize(it) }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return 0
        var deleted = 0
        cleaned.chunked(500).forEach { chunk ->
            deleted += dao.deleteWords(chunk)
        }
        return deleted
    }

    override suspend fun resetAllUsage() {
        dao.resetAllUsage()
    }

    override suspend fun countAll(): Int = dao.countAll()
}

/**
 * In-memory implementation used when GameViewModel or StageGenerationEngine is run
 * in JVM unit tests without an Android Application/Room database.
 */
class InMemoryPendingWordRepository(
    initialEntries: List<PendingWordEntity> = emptyList()
) : PendingWordRepository {
    private val map = LinkedHashMap<String, PendingWordEntity>().apply {
        initialEntries.forEach { entry ->
            val clean = PersianNormalizer.normalize(entry.normalizedWord)
            if (clean.isNotEmpty()) {
                put(clean, entry.copy(normalizedWord = clean))
            }
        }
    }
    private val flow = MutableStateFlow(snapshotSorted())

    private fun snapshotSorted(): List<PendingWordEntity> =
        map.values.sortedWith(
            compareByDescending<PendingWordEntity> { it.foundAtStageNumber }
                .thenByDescending { it.savedAt }
                .thenBy { it.normalizedWord }
        )

    private fun emitSnapshot() {
        flow.value = snapshotSorted()
    }

    override suspend fun savePendingWord(word: String, foundAtStageNumber: Long): Boolean {
        val clean = PersianNormalizer.normalize(word)
        if (clean.isEmpty() || map.containsKey(clean)) return false
        map[clean] = PendingWordEntity(
            normalizedWord = clean,
            foundAtStageNumber = foundAtStageNumber.coerceAtLeast(1L)
        )
        emitSnapshot()
        return true
    }

    override suspend fun savePendingWords(words: Collection<String>, foundAtStageNumber: Long): Int {
        var added = 0
        words.forEach { raw ->
            val clean = PersianNormalizer.normalize(raw)
            if (clean.isNotEmpty() && !map.containsKey(clean)) {
                map[clean] = PendingWordEntity(
                    normalizedWord = clean,
                    foundAtStageNumber = foundAtStageNumber.coerceAtLeast(1L)
                )
                added++
            }
        }
        if (added > 0) emitSnapshot()
        return added
    }

    override suspend fun getAllPendingWords(): List<PendingWordEntity> = snapshotSorted()

    override fun observeAllPendingWords(): Flow<List<PendingWordEntity>> = flow.asStateFlow()

    override suspend fun getWord(word: String): PendingWordEntity? {
        val clean = PersianNormalizer.normalize(word)
        return if (clean.isEmpty()) null else map[clean]
    }

    override suspend fun contains(word: String): Boolean = getWord(word) != null

    override suspend fun getEligibleWords(currentStageNumber: Long, cooldownStages: Long): List<PendingWordEntity> {
        val maxFoundStage = currentStageNumber - cooldownStages.coerceAtLeast(0L)
        if (maxFoundStage < 1L) return emptyList()
        return map.values.filter { !it.isUsed && it.foundAtStageNumber <= maxFoundStage }
    }

    override suspend fun markWordUsed(word: String, usedAtStageNumber: Long) {
        val clean = PersianNormalizer.normalize(word)
        val existing = map[clean] ?: return
        map[clean] = existing.copy(isUsed = true, usedAtStageNumber = usedAtStageNumber)
        emitSnapshot()
    }

    override suspend fun unmarkWordsUsedForStage(stageNumber: Long) {
        var changed = false
        map.keys.toList().forEach { key ->
            val entry = map[key] ?: return@forEach
            if (entry.usedAtStageNumber == stageNumber) {
                map[key] = entry.copy(isUsed = false, usedAtStageNumber = null)
                changed = true
            }
        }
        if (changed) emitSnapshot()
    }

    override suspend fun deleteWords(words: Collection<String>): Int {
        var removed = 0
        words.forEach { raw ->
            val clean = PersianNormalizer.normalize(raw)
            if (map.remove(clean) != null) removed++
        }
        if (removed > 0) emitSnapshot()
        return removed
    }

    override suspend fun resetAllUsage() {
        map.keys.toList().forEach { key ->
            val entry = map[key] ?: return@forEach
            map[key] = entry.copy(isUsed = false, usedAtStageNumber = null)
        }
        emitSnapshot()
    }

    override suspend fun countAll(): Int = map.size
}
