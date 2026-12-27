package com.example.wordchin.domain.engine

import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.StageRepository
import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.domain.model.StageGenerationFailure
import com.example.wordchin.domain.model.StageGenerationResult
import com.example.wordchin.domain.model.WordRole
import com.example.wordchin.domain.repository.PersianDictionaryRepository
import com.example.wordchin.domain.validator.PersianNormalizer
import java.util.Random
import java.util.UUID

/**
 * Dynamic Infinite Stage Generator for Wordchin.
 *
 * Requirements:
 * - Stage progression is infinite: 1, 2, ..., N.
 * - Chooses 5 to 8 letters per stage.
 * - Guaranteed constructibility: Letter pool is built specifically to accommodate
 *   both the Special Word and the Bonus Word.
 * - Special Word and Bonus Word are strictly different.
 * - All other constructible words from Master Dictionary are assigned as REGULAR words.
 * - Prevents reuse of previously DISCOVERED words.
 * - Reports VocabularyExhausted when no eligible words remain in the bank.
 */
class StageGenerationEngine(
    private val masterDictionary: PersianDictionaryRepository,
    private val discoveryEngine: WordDiscoveryEngine,
    private val lifecycleManager: VocabularyLifecycleManager,
    private val stageRepository: StageRepository,
    private val letterGenerator: LetterGenerator = LetterGenerator(),
    private val random: Random = Random(),
    private val maxAttempts: Int = 50,
    private val allowLetterReuse: Boolean = true,
    private val minWordLength: Int = 3
) {

    /**
     * Generates and persists the stage for [stageNumber].
     */
    suspend fun generateStage(stageNumber: Long): StageGenerationResult {
        require(stageNumber >= 1L) { "Stage number must be at least 1" }

        val discoveredWords = lifecycleManager.getDiscoveredWords()
        val eligibleWords = ArrayList<String>()
        val specialCandidates = ArrayList<String>()

        for (rawWord in masterDictionary.getAllWords()) {
            val word = if (rawWord.length >= minWordLength) rawWord else continue
            if (discoveredWords.contains(word)) continue
            val visibleLength = countVisibleChars(word)
            if (visibleLength < minWordLength) continue
            eligibleWords.add(word)
            if (visibleLength in minWordLength..7) {
                specialCandidates.add(word)
            }
        }

        // If no eligible words remain, vocabulary is exhausted
        if (eligibleWords.size < 2 || specialCandidates.isEmpty()) {
            return StageGenerationResult.VocabularyExhausted
        }

        var attempts = 0
        while (attempts < maxAttempts) {
            attempts++

            // Target letter count between 5 and 8
            val targetLetterCount = 5 + random.nextInt(4) // 5, 6, 7, or 8

            // 1. Select Special Word candidate
            val candidateSpecialWord = specialCandidates[random.nextInt(specialCandidates.size)]
            val specialFreq = WordDiscoveryEngine.computeLetterFrequencies(candidateSpecialWord.asIterable())
            val specialUniqueChars = specialFreq.keys
            val specialCharsCount = if (allowLetterReuse) specialUniqueChars.size else specialFreq.values.sum()

            if (specialCharsCount > targetLetterCount) {
                continue
            }

            // 2. Select distinct Bonus Word candidate (fast random sample first, full scan fallback)
            val candidateBonusWord = pickBonusCandidate(
                eligibleWords = eligibleWords,
                candidateSpecialWord = candidateSpecialWord,
                specialFreq = specialFreq,
                specialUniqueChars = specialUniqueChars,
                targetLetterCount = targetLetterCount
            ) ?: continue

            val bonusFreq = WordDiscoveryEngine.computeLetterFrequencies(candidateBonusWord.asIterable())

            // 3. Construct guaranteed letter pool
            val lettersList = mutableListOf<Char>()
            if (allowLetterReuse) {
                lettersList.addAll(specialUniqueChars + bonusFreq.keys)
                var fillerGuard = 0
                while (lettersList.size < targetLetterCount && fillerGuard < 40) {
                    fillerGuard++
                    val filler = letterGenerator.generateLetterCollection(1).first().char
                    if (!lettersList.contains(filler)) {
                        lettersList.add(filler)
                    }
                }
                // Safety fallback if pool still short
                while (lettersList.size < targetLetterCount) {
                    val filler = letterGenerator.generateLetterCollection(1).first().char
                    lettersList.add(filler)
                }
            } else {
                val combinedFreq = computeCombinedFrequencies(specialFreq, bonusFreq)
                for ((char, count) in combinedFreq) {
                    repeat(count) { lettersList.add(char) }
                }
                while (lettersList.size < targetLetterCount) {
                    val filler = letterGenerator.generateLetterCollection(1).first().char
                    lettersList.add(filler)
                }
            }

            // Shuffle letters to obscure direct word reading
            lettersList.shuffle(random)

            val letterItems = lettersList.map { char ->
                LetterItem(
                    id = UUID.randomUUID().toString(),
                    char = char,
                    displayString = char.toString()
                )
            }

            // 4. Find all valid dictionary words constructible from these letters
            val allConstructible = discoveryEngine.findConstructibleWords(
                letters = letterItems,
                discoveredWords = discoveredWords,
                allowReuse = allowLetterReuse,
                minWordLength = minWordLength
            )

            // Verify both Special and Bonus words are constructible
            if (!allConstructible.contains(candidateSpecialWord) || !allConstructible.contains(candidateBonusWord)) {
                continue
            }

            val regularWords = allConstructible.filter { it != candidateSpecialWord && it != candidateBonusWord }

            // 5. Build Stage and Word Entities
            val lettersRaw = letterItems.joinToString("") { it.char.toString() }
            val stageEntity = StageEntity(
                stageNumber = stageNumber,
                lettersRaw = lettersRaw,
                specialWord = candidateSpecialWord,
                bonusWord = candidateBonusWord,
                totalConstructibleWordsCount = allConstructible.size,
                scoreEarned = 0L,
                isCompleted = false
            )

            val stageWords = mutableListOf<StageWordEntity>()
            stageWords.add(
                StageWordEntity(
                    stageId = 0L,
                    normalizedWord = candidateSpecialWord,
                    wordRole = WordRole.SPECIAL
                )
            )
            stageWords.add(
                StageWordEntity(
                    stageId = 0L,
                    normalizedWord = candidateBonusWord,
                    wordRole = WordRole.BONUS
                )
            )
            regularWords.forEach { regWord ->
                stageWords.add(
                    StageWordEntity(
                        stageId = 0L,
                        normalizedWord = regWord,
                        wordRole = WordRole.REGULAR
                    )
                )
            }

            return try {
                val persistedStageId = stageRepository.saveStageWithWords(stageEntity, stageWords)
                lifecycleManager.markWordsActive(persistedStageId, allConstructible)

                StageGenerationResult.Success(
                    stageId = persistedStageId,
                    stageNumber = stageNumber,
                    letters = letterItems,
                    specialWord = candidateSpecialWord,
                    bonusWord = candidateBonusWord,
                    regularWords = regularWords,
                    allConstructibleWords = allConstructible
                )
            } catch (e: Exception) {
                StageGenerationResult.Failure(
                    reason = StageGenerationFailure.DATABASE_ERROR,
                    attemptsCount = attempts,
                    diagnosticInfo = "Database error persisting stage: ${e.message}"
                )
            }
        }

        return StageGenerationResult.Failure(
            reason = StageGenerationFailure.EXCEEDED_MAX_ATTEMPTS,
            attemptsCount = attempts,
            diagnosticInfo = "Exceeded max attempts ($maxAttempts) generating stage $stageNumber"
        )
    }

    private fun computeCombinedFrequencies(
        freq1: Map<Char, Int>,
        freq2: Map<Char, Int>
    ): Map<Char, Int> {
        val result = mutableMapOf<Char, Int>()
        val allKeys = freq1.keys + freq2.keys
        for (k in allKeys) {
            result[k] = maxOf(freq1.getOrDefault(k, 0), freq2.getOrDefault(k, 0))
        }
        return result
    }

    private fun countVisibleChars(word: String): Int {
        var count = 0
        for (i in 0 until word.length) {
            val c = word[i]
            if (c != PersianNormalizer.ZWNJ && !c.isWhitespace()) {
                count++
            }
        }
        return count
    }

    private fun pickBonusCandidate(
        eligibleWords: List<String>,
        candidateSpecialWord: String,
        specialFreq: Map<Char, Int>,
        specialUniqueChars: Set<Char>,
        targetLetterCount: Int
    ): String? {
        val sampleLimit = minOf(250, eligibleWords.size)
        for (i in 0 until sampleLimit) {
            val candidate = eligibleWords[random.nextInt(eligibleWords.size)]
            if (isEligibleBonusCandidate(candidate, candidateSpecialWord, specialFreq, specialUniqueChars, targetLetterCount)) {
                return candidate
            }
        }
        val fallback = eligibleWords.filter { word ->
            isEligibleBonusCandidate(word, candidateSpecialWord, specialFreq, specialUniqueChars, targetLetterCount)
        }
        if (fallback.isEmpty()) return null
        return fallback[random.nextInt(fallback.size)]
    }

    private fun isEligibleBonusCandidate(
        word: String,
        candidateSpecialWord: String,
        specialFreq: Map<Char, Int>,
        specialUniqueChars: Set<Char>,
        targetLetterCount: Int
    ): Boolean {
        if (word == candidateSpecialWord) return false
        val bonusFreq = WordDiscoveryEngine.computeLetterFrequencies(word.asIterable())
        val combinedCount = if (allowLetterReuse) {
            var uniqueCount = specialUniqueChars.size
            for (c in bonusFreq.keys) {
                if (!specialUniqueChars.contains(c)) uniqueCount++
            }
            uniqueCount
        } else {
            computeCombinedLetterCount(specialFreq, bonusFreq)
        }
        return combinedCount in 2..targetLetterCount
    }

    private fun computeCombinedLetterCount(
        freq1: Map<Char, Int>,
        freq2: Map<Char, Int>
    ): Int {
        val allKeys = freq1.keys + freq2.keys
        var total = 0
        for (k in allKeys) {
            total += maxOf(freq1.getOrDefault(k, 0), freq2.getOrDefault(k, 0))
        }
        return total
    }
}
