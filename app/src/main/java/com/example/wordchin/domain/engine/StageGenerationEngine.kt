package com.example.wordchin.domain.engine

import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.dictionary.SpecialWordManager
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.PendingWordRepository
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
    private val minWordLength: Int = 3,
    private val specialWordManager: SpecialWordManager? = null,
    private val pendingWordRepository: PendingWordRepository? = null,
    private val pendingWordInclusionPercent: Int = 65
) {

    /**
     * Checks whether at least one valid replacement special word (or pair on stage 51+)
     * exists for [stageNumber] while excluding [excludedSpecialWords].
     */
    suspend fun hasReplacementSpecialWord(
        stageNumber: Long,
        excludedSpecialWords: Set<String>
    ): Boolean {
        val targetLength = requiredSpecialWordLength(stageNumber)
        val requiredSpecials = requiredSpecialWordCount(stageNumber)

        // Check curated JSON special word bank first (auto-resets if exhausted)
        if (specialWordManager != null) {
            specialWordManager.ensureLoaded()
            val (jsonEntries, _) = specialWordManager.getCandidatesForLength(
                length = targetLength,
                excludedWords = excludedSpecialWords
            )
            val validJsonCandidates = jsonEntries
                .map { it.word }
                .filter { extractUniqueVisibleChars(it).size <= MAX_WHEEL_SLOTS }
            if (validJsonCandidates.isNotEmpty()) {
                if (requiredSpecials <= 1) return true
                for (i in 0 until validJsonCandidates.size) {
                    val c1 = extractUniqueVisibleChars(validJsonCandidates[i])
                    for (j in i + 1 until validJsonCandidates.size) {
                        val c2 = extractUniqueVisibleChars(validJsonCandidates[j])
                        if ((c1 + c2).size <= MAX_WHEEL_SLOTS) return true
                    }
                }
            }
        }

        val masterWords = masterDictionary.getAllWords()
        lifecycleManager.recycleConsumedWordsIfNeeded(
            masterWords = masterWords,
            minWordLength = minWordLength,
            maxWheelSlots = MAX_WHEEL_SLOTS
        )
        val discoveredWords = lifecycleManager.getDiscoveredWords()
        val uniqueCharCache = HashMap<String, Set<Char>>()
        val candidates = ArrayList<String>()

        for (rawWord in masterWords) {
            if (rawWord.length < minWordLength) continue
            if (discoveredWords.contains(rawWord) || excludedSpecialWords.contains(rawWord)) continue
            val visibleLength = countVisibleChars(rawWord)
            if (visibleLength != targetLength) continue
            val uniqueChars = extractUniqueVisibleChars(rawWord)
            if (uniqueChars.size > MAX_WHEEL_SLOTS) continue
            uniqueCharCache[rawWord] = uniqueChars
            candidates.add(rawWord)
        }

        if (candidates.isEmpty()) return false
        if (requiredSpecials <= 1) return true

        // For stage 51+, verify a pair exists within 8 unique letters (or fallback to any single word)
        for (i in 0 until candidates.size) {
            val c1 = uniqueCharCache[candidates[i]] ?: continue
            for (j in i + 1 until candidates.size) {
                val c2 = uniqueCharCache[candidates[j]] ?: continue
                if ((c1 + c2).size <= MAX_WHEEL_SLOTS) return true
            }
        }
        return false
    }

    /**
     * Generates and persists the stage for [stageNumber] under the strict 8-slot rule:
     * - Special word length progresses every 10 stages:
     *     1-10: 4 letters, 11-20: 5, 21-30: 6, 31-40: 7, 41-50: 8, cycling every 50 stages.
     * - Stages 51+ include 2 Special words whose combined unique letters fit in <= 8 wheel slots.
     * - A random Bonus word is drawn; kept ONLY if union with Special word(s) <= 8 unique letters.
     * - NO random filler letters are added; leftover slots up to 8 are decorated with gemstones in UI.
     */
    suspend fun generateStage(
        stageNumber: Long,
        excludedSpecialWords: Set<String> = emptySet(),
        strictTargetLength: Boolean = false
    ): StageGenerationResult {
        require(stageNumber >= 1L) { "Stage number must be at least 1" }

        val targetLength = requiredSpecialWordLength(stageNumber)
        val requiredSpecials = requiredSpecialWordCount(stageNumber)
        val masterWords = masterDictionary.getAllWords()
        lifecycleManager.recycleConsumedWordsIfNeeded(
            masterWords = masterWords,
            minWordLength = minWordLength,
            maxWheelSlots = MAX_WHEEL_SLOTS
        )

        // Load curated special words for targetLength (auto-resets that length bucket if exhausted)
        val curatedSpecialCandidates: List<String> = if (specialWordManager != null) {
            specialWordManager.ensureLoaded()
            val (entries, _) = specialWordManager.getCandidatesForLength(
                length = targetLength,
                excludedWords = excludedSpecialWords
            )
            entries.map { it.word }.filter { extractUniqueVisibleChars(it).size <= MAX_WHEEL_SLOTS }
        } else {
            emptyList()
        }

        val discoveredWords = lifecycleManager.getDiscoveredWords()
        val allPendingWordsSet = pendingWordRepository?.getAllPendingWords()
            ?.mapTo(HashSet()) { it.normalizedWord }
            .orEmpty()
        val eligiblePendingWords = if (pendingWordRepository != null) {
            pendingWordRepository.getEligibleWords(
                currentStageNumber = stageNumber,
                cooldownStages = PendingWordRepository.DEFAULT_COOLDOWN_STAGES
            ).map { it.normalizedWord }
                .filter {
                    countVisibleChars(it) >= minWordLength &&
                        !discoveredWords.contains(it) &&
                        extractUniqueVisibleChars(it).size <= MAX_WHEEL_SLOTS
                }
        } else {
            emptyList()
        }

        val eligibleWords = ArrayList<String>()
        val exactLengthCandidates = ArrayList<String>()
        val uniqueCharCache = HashMap<String, Set<Char>>()
        val visibleLengthCache = HashMap<String, Int>()

        for (rawWord in masterWords) {
            if (rawWord.length < minWordLength) continue
            if (discoveredWords.contains(rawWord)) continue
            val visibleLength = countVisibleChars(rawWord)
            if (visibleLength < minWordLength) continue
            val uniqueChars = extractUniqueVisibleChars(rawWord)
            if (uniqueChars.size > MAX_WHEEL_SLOTS) continue
            uniqueCharCache[rawWord] = uniqueChars
            visibleLengthCache[rawWord] = visibleLength
            eligibleWords.add(rawWord)
            if (visibleLength == targetLength && !excludedSpecialWords.contains(rawWord)) {
                exactLengthCandidates.add(rawWord)
            }
        }

        // Ensure curated special words are always cached in uniqueCharCache & eligibleWords
        // even if the length bucket was just reset after full consumption.
        val curatedSet = curatedSpecialCandidates.toSet()
        for (word in curatedSpecialCandidates) {
            if (!uniqueCharCache.containsKey(word)) {
                uniqueCharCache[word] = extractUniqueVisibleChars(word)
                visibleLengthCache[word] = countVisibleChars(word)
            }
            if (!eligibleWords.contains(word)) {
                eligibleWords.add(word)
            }
        }

        if (eligibleWords.isEmpty() && curatedSpecialCandidates.isEmpty()) {
            return StageGenerationResult.VocabularyExhausted
        }

        val specialCandidates: List<String> = when {
            curatedSpecialCandidates.isNotEmpty() -> curatedSpecialCandidates
            exactLengthCandidates.isNotEmpty() -> exactLengthCandidates
            strictTargetLength -> return StageGenerationResult.Failure(
                reason = StageGenerationFailure.CANNOT_FIND_SPECIAL_WORD,
                attemptsCount = 1,
                diagnosticInfo = "No replacement special word of length $targetLength available for stage $stageNumber"
            )
            else -> {
                val nonExcluded = eligibleWords.filterNot { excludedSpecialWords.contains(it) }
                if (nonExcluded.isEmpty()) return StageGenerationResult.VocabularyExhausted
                // Pick the closest available word length so stages 41-50 still work when 8-letter words are absent
                val closestLength = nonExcluded.minOf {
                    kotlin.math.abs((visibleLengthCache[it] ?: targetLength) - targetLength)
                }
                nonExcluded.filter {
                    kotlin.math.abs((visibleLengthCache[it] ?: targetLength) - targetLength) == closestLength
                }
            }
        }

        // Pre-build shuffled candidate list so pairing search for stage 51+ is deterministic & thorough
        val shuffledSpecials = specialCandidates.toMutableList().apply { shuffle(random) }
        val nonExcludedEligible = eligibleWords.filterNot { excludedSpecialWords.contains(it) }

        var attempts = 0
        val maxSearch = maxOf(maxAttempts, shuffledSpecials.size)
        while (attempts < maxSearch) {
            attempts++

            // 1. Draw Primary Special Word
            val candidateSpecialWord = shuffledSpecials[(attempts - 1) % shuffledSpecials.size]
            val specialUniqueChars = uniqueCharCache[candidateSpecialWord] ?: continue

            // 2. For Stage 51+, draw a Second Special Word whose union with Special #1 fits <= 8 slots
            val candidateSecondSpecialWord = if (requiredSpecials >= 2) {
                val sameLengthPartnerPool = shuffledSpecials.filter { other ->
                    other != candidateSpecialWord &&
                        (specialUniqueChars + uniqueCharCache[other].orEmpty()).size <= MAX_WHEEL_SLOTS
                }
                when {
                    sameLengthPartnerPool.isNotEmpty() -> {
                        sameLengthPartnerPool[random.nextInt(sameLengthPartnerPool.size)]
                    }
                    !strictTargetLength -> {
                        val anyPartnerPool = nonExcludedEligible.filter { other ->
                            other != candidateSpecialWord &&
                                (specialUniqueChars + uniqueCharCache[other].orEmpty()).size <= MAX_WHEEL_SLOTS
                        }
                        if (anyPartnerPool.isNotEmpty()) {
                            anyPartnerPool[random.nextInt(anyPartnerPool.size)]
                        } else {
                            ""
                        }
                    }
                    else -> ""
                }
            } else {
                ""
            }

            // If we strictly need 2 specials and haven't found a pair yet, keep scanning shuffled candidates
            if (requiredSpecials >= 2 && candidateSecondSpecialWord.isEmpty() && attempts < shuffledSpecials.size) {
                continue
            }
            if (strictTargetLength && requiredSpecials >= 2 && candidateSecondSpecialWord.isEmpty()) {
                return StageGenerationResult.Failure(
                    reason = StageGenerationFailure.CANNOT_FIND_SPECIAL_WORD,
                    attemptsCount = attempts,
                    diagnosticInfo = "No valid dual special word pair found for stage $stageNumber"
                )
            }

            val combinedUniqueChars = LinkedHashSet<Char>(specialUniqueChars)
            if (candidateSecondSpecialWord.isNotEmpty()) {
                combinedUniqueChars.addAll(uniqueCharCache[candidateSecondSpecialWord].orEmpty())
            }
            if (combinedUniqueChars.isEmpty() || combinedUniqueChars.size > MAX_WHEEL_SLOTS) {
                continue
            }

            // 2.5 Randomly select an eligible user-saved pending word (post-cooldown) as a REGULAR word only
            val shouldAttemptPending = eligiblePendingWords.isNotEmpty() &&
                random.nextInt(100) < pendingWordInclusionPercent.coerceIn(0, 100)
            val chosenPendingWord = if (shouldAttemptPending) {
                val shuffledPending = eligiblePendingWords
                    .filter { it != candidateSpecialWord && it != candidateSecondSpecialWord }
                    .toMutableList()
                    .apply { shuffle(random) }
                shuffledPending.firstOrNull { pendingWord ->
                    val pendingChars = extractUniqueVisibleChars(pendingWord)
                    (combinedUniqueChars + pendingChars).size <= MAX_WHEEL_SLOTS
                } ?: ""
            } else {
                ""
            }
            if (chosenPendingWord.isNotEmpty()) {
                combinedUniqueChars.addAll(extractUniqueVisibleChars(chosenPendingWord))
            }

            // 3. Draw a random Bonus Word; filter fitting candidates FIRST so stages reliably get a Bonus word
            //    while keeping union with Special(s) <= MAX_WHEEL_SLOTS & strictly excluding user pending words
            val bonusPool = eligibleWords.filter {
                it != candidateSpecialWord &&
                    it != candidateSecondSpecialWord &&
                    it != chosenPendingWord &&
                    !allPendingWordsSet.contains(it)
            }
            val fittingBonusPool = bonusPool.filter { candidate ->
                val bonusUniqueChars = uniqueCharCache[candidate].orEmpty()
                (combinedUniqueChars + bonusUniqueChars).size <= MAX_WHEEL_SLOTS
            }
            val candidateBonusWord = if (fittingBonusPool.isNotEmpty()) {
                fittingBonusPool[random.nextInt(fittingBonusPool.size)]
            } else {
                ""
            }

            if (candidateBonusWord.isNotEmpty()) {
                combinedUniqueChars.addAll(uniqueCharCache[candidateBonusWord].orEmpty())
            }

            val lettersList = combinedUniqueChars.toMutableList()
            lettersList.shuffle(random)

            val letterItems = lettersList.map { char ->
                LetterItem(
                    id = UUID.randomUUID().toString(),
                    char = char,
                    displayString = char.toString()
                )
            }

            // 4. Find all valid dictionary words constructible from these unique wheel letters (reuse enabled)
            val effectiveDiscovered = if (curatedSet.isNotEmpty()) {
                val allowedRecycled = buildSet {
                    add(candidateSpecialWord)
                    if (candidateSecondSpecialWord.isNotEmpty()) add(candidateSecondSpecialWord)
                }
                discoveredWords - allowedRecycled
            } else {
                discoveredWords
            }
            val foundConstructible = discoveryEngine.findConstructibleWords(
                letters = letterItems,
                discoveredWords = effectiveDiscovered,
                allowReuse = true,
                minWordLength = minWordLength
            )
            val availableCharSet = lettersList.toSet()
            val constructiblePendingWords = eligiblePendingWords.filter { pendingWord ->
                pendingWord != candidateSpecialWord &&
                    pendingWord != candidateSecondSpecialWord &&
                    pendingWord != candidateBonusWord &&
                    !discoveredWords.contains(pendingWord) &&
                    discoveryEngine.canConstructWithReuse(pendingWord, availableCharSet)
            }
            val allConstructible = buildList {
                if (curatedSet.contains(candidateSpecialWord) && !foundConstructible.contains(candidateSpecialWord)) {
                    add(candidateSpecialWord)
                }
                if (candidateSecondSpecialWord.isNotEmpty() &&
                    curatedSet.contains(candidateSecondSpecialWord) &&
                    !foundConstructible.contains(candidateSecondSpecialWord) &&
                    candidateSecondSpecialWord != candidateSpecialWord
                ) {
                    add(candidateSecondSpecialWord)
                }
                addAll(foundConstructible)
                constructiblePendingWords.forEach { pendingWord ->
                    if (!contains(pendingWord)) add(pendingWord)
                }
            }

            if (!allConstructible.contains(candidateSpecialWord)) {
                continue
            }
            val verifiedSecondSpecial = if (
                candidateSecondSpecialWord.isNotEmpty() && allConstructible.contains(candidateSecondSpecialWord)
            ) {
                candidateSecondSpecialWord
            } else {
                ""
            }
            if (requiredSpecials >= 2 && strictTargetLength && verifiedSecondSpecial.isEmpty()) {
                continue
            }

            val pendingSet = constructiblePendingWords.toSet()
            val verifiedBonusWord = when {
                candidateBonusWord.isNotEmpty() &&
                    !allPendingWordsSet.contains(candidateBonusWord) &&
                    allConstructible.contains(candidateBonusWord) -> candidateBonusWord
                else -> {
                    val fallbackBonusCandidates = foundConstructible.filter { word ->
                        word != candidateSpecialWord &&
                            (verifiedSecondSpecial.isEmpty() || word != verifiedSecondSpecial) &&
                            !allPendingWordsSet.contains(word) &&
                            !pendingSet.contains(word)
                    }
                    if (fallbackBonusCandidates.isNotEmpty()) {
                        fallbackBonusCandidates[random.nextInt(fallbackBonusCandidates.size)]
                    } else {
                        ""
                    }
                }
            }

            val regularWords = allConstructible.filter {
                it != candidateSpecialWord &&
                    (verifiedSecondSpecial.isEmpty() || it != verifiedSecondSpecial) &&
                    (verifiedBonusWord.isEmpty() || it != verifiedBonusWord)
            }

            // 5. Persist Stage and Word Entities (zero schema change: both specials use WordRole.SPECIAL)
            val lettersRaw = letterItems.joinToString("") { it.char.toString() }
            val stageEntity = StageEntity(
                stageNumber = stageNumber,
                lettersRaw = lettersRaw,
                specialWord = candidateSpecialWord,
                bonusWord = verifiedBonusWord,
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
            if (verifiedSecondSpecial.isNotEmpty()) {
                stageWords.add(
                    StageWordEntity(
                        stageId = 0L,
                        normalizedWord = verifiedSecondSpecial,
                        wordRole = WordRole.SPECIAL
                    )
                )
            }
            if (verifiedBonusWord.isNotEmpty()) {
                stageWords.add(
                    StageWordEntity(
                        stageId = 0L,
                        normalizedWord = verifiedBonusWord,
                        wordRole = WordRole.BONUS
                    )
                )
            }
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
                lifecycleManager.registerVocabulary(allConstructible)
                lifecycleManager.markWordsActive(persistedStageId, allConstructible)
                if (specialWordManager != null) {
                    specialWordManager.markWordUsed(candidateSpecialWord)
                    if (verifiedSecondSpecial.isNotEmpty()) {
                        specialWordManager.markWordUsed(verifiedSecondSpecial)
                    }
                }
                if (pendingWordRepository != null && constructiblePendingWords.isNotEmpty()) {
                    val pendingUsedSet = constructiblePendingWords.toSet()
                    regularWords.forEach { regWord ->
                        if (pendingUsedSet.contains(regWord)) {
                            pendingWordRepository.markWordUsed(regWord, stageNumber)
                        }
                    }
                }

                StageGenerationResult.Success(
                    stageId = persistedStageId,
                    stageNumber = stageNumber,
                    letters = letterItems,
                    specialWord = candidateSpecialWord,
                    bonusWord = verifiedBonusWord,
                    regularWords = regularWords,
                    allConstructibleWords = allConstructible,
                    secondSpecialWord = verifiedSecondSpecial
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
            diagnosticInfo = "Exceeded max attempts ($maxSearch) generating stage $stageNumber"
        )
    }

    private fun extractUniqueVisibleChars(word: String): Set<Char> {
        val result = LinkedHashSet<Char>()
        for (i in 0 until word.length) {
            val c = word[i]
            if (c != PersianNormalizer.ZWNJ && !c.isWhitespace()) {
                result.add(c)
            }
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

    companion object {
        const val MAX_WHEEL_SLOTS = 8

        /**
         * Required visible letter count for the Special Word(s) on [stageNumber]:
         *  - 1..10  -> 4 letters
         *  - 11..20 -> 5 letters
         *  - 21..30 -> 6 letters
         *  - 31..40 -> 7 letters
         *  - 41..50 -> 8 letters
         *  - 51+    -> cycles back every 10 stages (51..60 -> 4, 61..70 -> 5, ...)
         */
        fun requiredSpecialWordLength(stageNumber: Long): Int {
            val tier = (((stageNumber - 1L).coerceAtLeast(0L)) % 50L) / 10L
            return 4 + tier.toInt()
        }

        /** Stages 1..50 have 1 special word; stages 51+ have 2 special words. */
        fun requiredSpecialWordCount(stageNumber: Long): Int =
            if (stageNumber >= 51L) 2 else 1

        /** Stages 1..50 grant 2 hints; stages 51+ grant 4 hints. */
        fun maxHintsForStage(stageNumber: Long): Int =
            if (stageNumber >= 51L) 4 else 2
    }
}
