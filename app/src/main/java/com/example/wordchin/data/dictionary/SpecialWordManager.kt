package com.example.wordchin.data.dictionary

import android.content.Context
import android.util.Log
import com.example.wordchin.data.repository.SpecialWordUsageStore
import com.example.wordchin.domain.model.SpecialWordEntry
import com.example.wordchin.domain.validator.PersianNormalizer
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Random

/**
 * Offline-first Repository/Manager for `assets/special_words_clean.json`.
 *
 * Responsibilities:
 * - Loads the JSON file lazily and asynchronously **exactly once** using UTF-8 encoding
 *   and caches all entries in memory indexed by word and letter length.
 * - Selects random special words of a requested length without repetition until every word
 *   of that length has been consumed; upon exhaustion, resets that length's used list so
 *   gameplay never stalls.
 * - Supplies ordered clues (5 per word) for the sequential Hint system.
 */
class SpecialWordManager(
    private val jsonProvider: (() -> InputStream?)? = null,
    private val preloadedEntries: List<SpecialWordEntry>? = null,
    private val usageStore: SpecialWordUsageStore? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val random: Random = Random()
) {

    constructor(
        context: Context,
        assetFileName: String = DEFAULT_ASSET_FILE,
        usageStore: SpecialWordUsageStore? = null,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        random: Random = Random()
    ) : this(
        jsonProvider = {
            context.applicationContext.assets.open(assetFileName)
        },
        preloadedEntries = null,
        usageStore = usageStore,
        ioDispatcher = ioDispatcher,
        random = random
    )

    private val loadMutex = Mutex()
    private val stateLock = Any()

    @Volatile
    private var loaded: Boolean = false

    private var entriesByWord: Map<String, SpecialWordEntry> = emptyMap()
    private var entriesByLength: Map<Int, List<SpecialWordEntry>> = emptyMap()
    private val usedWordsByLength: MutableMap<Int, MutableSet<String>> = HashMap()

    /**
     * Returns true once the JSON bank has been parsed and cached in memory.
     */
    fun isLoaded(): Boolean = loaded

    /**
     * Lazily loads and caches `special_words_clean.json` once on [ioDispatcher].
     * Safe to call multiple times from concurrent coroutines.
     */
    suspend fun ensureLoaded() {
        if (loaded) return
        loadMutex.withLock {
            if (loaded) return
            val parsedEntries = withContext(ioDispatcher) {
                when {
                    preloadedEntries != null -> sanitizeEntries(preloadedEntries)
                    jsonProvider != null -> runCatching {
                        jsonProvider.invoke()?.use { stream ->
                            parseFromStream(stream)
                        }.orEmpty()
                    }.onFailure { error ->
                        Log.w(TAG, "Failed to load $DEFAULT_ASSET_FILE: ${error.message}")
                    }.getOrDefault(emptyList())
                    else -> emptyList()
                }
            }
            indexEntries(parsedEntries)
            loaded = true
        }
    }

    /**
     * Explicit alias for startup prefetching.
     */
    suspend fun preload() = ensureLoaded()

    /**
     * Returns total number of cached special word entries across all lengths.
     */
    fun getTotalCount(): Int = synchronized(stateLock) { entriesByWord.size }

    /**
     * Returns total number of cached special word entries for a specific letter [length].
     */
    fun getTotalCount(length: Int): Int = synchronized(stateLock) { entriesByLength[length]?.size ?: 0 }

    /**
     * Returns how many words of [length] are currently marked as used in the active cycle.
     */
    fun getUsedCount(length: Int): Int = synchronized(stateLock) { usedWordsByLength[length]?.size ?: 0 }

    /**
     * Returns all cached word strings (normalized UTF-8).
     */
    fun getAllWords(): Set<String> = synchronized(stateLock) { entriesByWord.keys.toSet() }

    /**
     * Returns all cached entries for [length].
     */
    fun getEntriesByLength(length: Int): List<SpecialWordEntry> =
        synchronized(stateLock) { entriesByLength[length]?.toList().orEmpty() }

    /**
     * Synchronous lookup for an entry once [ensureLoaded] has completed.
     */
    fun getEntryCached(word: String): SpecialWordEntry? {
        val clean = PersianNormalizer.normalize(word)
        return synchronized(stateLock) { entriesByWord[clean] }
    }

    /**
     * Looks up a special word entry by [word], loading the JSON cache first if needed.
     */
    suspend fun getEntry(word: String): SpecialWordEntry? {
        ensureLoaded()
        return getEntryCached(word)
    }

    /**
     * Returns a random unused [SpecialWordEntry] of exact [length], excluding [excludedWords].
     *
     * If every word of [length] has already been consumed, automatically resets the used list
     * for [length] so gameplay never stops (while still trying to avoid [excludedWords] if
     * more than one word exists).
     */
    suspend fun getRandomWordByLength(
        length: Int,
        excludedWords: Set<String> = emptySet(),
        markAsUsed: Boolean = true
    ): SpecialWordEntry? {
        ensureLoaded()
        val normalizedExcluded = excludedWords.map { PersianNormalizer.normalize(it) }.toSet()

        return synchronized(stateLock) {
            val bucket = entriesByLength[length]
            if (bucket.isNullOrEmpty()) return@synchronized null

            val used = usedWordsByLength.getOrPut(length) { HashSet() }
            var candidates = bucket.filter { entry ->
                !used.contains(entry.word) && !normalizedExcluded.contains(entry.word)
            }

            if (candidates.isEmpty()) {
                // All words of this length were exhausted: reset this length bucket and continue!
                used.clear()
                usageStore?.clearUsedWords(length)
                candidates = bucket.filterNot { normalizedExcluded.contains(it.word) }
                if (candidates.isEmpty()) {
                    candidates = bucket
                }
            }

            val selected = candidates[random.nextInt(candidates.size)]
            if (markAsUsed) {
                used.add(selected.word)
                usageStore?.saveUsedWords(length, used)
            }
            selected
        }
    }

    /**
     * Returns candidate entries for [length] prioritizing unused words.
     * If all unused words for [length] are consumed (or filtered out by [excludedWords]),
     * automatically resets the used list for [length] and returns the fresh pool.
     *
     * @return Pair of (candidates, didResetBucket).
     */
    suspend fun getCandidatesForLength(
        length: Int,
        excludedWords: Set<String> = emptySet()
    ): Pair<List<SpecialWordEntry>, Boolean> {
        ensureLoaded()
        val normalizedExcluded = excludedWords.map { PersianNormalizer.normalize(it) }.toSet()

        return synchronized(stateLock) {
            val bucket = entriesByLength[length]
            if (bucket.isNullOrEmpty()) return@synchronized (emptyList<SpecialWordEntry>() to false)

            val used = usedWordsByLength.getOrPut(length) { HashSet() }
            val unused = bucket.filter { entry ->
                !used.contains(entry.word) && !normalizedExcluded.contains(entry.word)
            }
            if (unused.isNotEmpty()) {
                return@synchronized (unused to false)
            }

            // Reset the exhausted length bucket so the player never hits a dead end
            used.clear()
            usageStore?.clearUsedWords(length)
            val refreshed = bucket.filterNot { normalizedExcluded.contains(it.word) }
                .ifEmpty { bucket }
            refreshed to true
        }
    }

    /**
     * Picks a random pair of distinct [SpecialWordEntry] items of [length] whose combined
     * unique characters fit inside [maxUniqueChars] wheel slots (used on stages 51+).
     */
    suspend fun getRandomUniquePairByLength(
        length: Int,
        maxUniqueChars: Int = 8,
        excludedWords: Set<String> = emptySet(),
        markAsUsed: Boolean = true
    ): Pair<SpecialWordEntry, SpecialWordEntry>? {
        val (candidates, _) = getCandidatesForLength(length, excludedWords)
        if (candidates.size < 2) return null

        val shuffled = candidates.toMutableList().apply { shuffle(random) }
        for (i in 0 until shuffled.size) {
            val first = shuffled[i]
            val firstChars = first.word.toSet()
            if (firstChars.size > maxUniqueChars) continue
            for (j in i + 1 until shuffled.size) {
                val second = shuffled[j]
                if ((firstChars + second.word.toSet()).size <= maxUniqueChars) {
                    if (markAsUsed) {
                        markWordUsed(first.word)
                        markWordUsed(second.word)
                    }
                    return first to second
                }
            }
        }
        return null
    }

    /**
     * Marks a special word as used in its corresponding length bucket (if present in the JSON bank).
     */
    fun markWordUsed(word: String) {
        val clean = PersianNormalizer.normalize(word)
        synchronized(stateLock) {
            val entry = entriesByWord[clean] ?: return
            val used = usedWordsByLength.getOrPut(entry.length) { HashSet() }
            if (used.add(entry.word)) {
                usageStore?.saveUsedWords(entry.length, used)
            }
        }
    }

    /**
     * Resets used-word tracking for a single [length], or for all lengths when [length] is null.
     */
    fun resetUsedWords(length: Int? = null) {
        synchronized(stateLock) {
            if (length != null) {
                usedWordsByLength[length]?.clear()
                usageStore?.clearUsedWords(length)
            } else {
                usedWordsByLength.clear()
                usageStore?.clearAll()
            }
        }
    }

    /**
     * Returns the ordered list of 5 Persian clues for [word] (lazy-loading the JSON if needed).
     */
    suspend fun getClues(word: String): List<String> {
        ensureLoaded()
        return getCluesCached(word)
    }

    /**
     * Synchronous clue lookup once [ensureLoaded] has completed.
     */
    fun getCluesCached(word: String): List<String> {
        val clean = PersianNormalizer.normalize(word)
        return synchronized(stateLock) { entriesByWord[clean]?.clues.orEmpty() }
    }

    /**
     * Returns the next sequential clue for [word] given how many clues ([revealedCount])
     * have already been displayed, or null if all clues have been shown.
     */
    fun getNextClue(word: String, revealedCount: Int): String? {
        val clues = getCluesCached(word)
        if (revealedCount < 0 || revealedCount >= clues.size) return null
        return clues[revealedCount]
    }

    private fun indexEntries(entries: List<SpecialWordEntry>) {
        val wordMap = LinkedHashMap<String, SpecialWordEntry>(entries.size)
        val lengthMap = HashMap<Int, MutableList<SpecialWordEntry>>()

        for (entry in entries) {
            if (!wordMap.containsKey(entry.word)) {
                wordMap[entry.word] = entry
                lengthMap.getOrPut(entry.length) { ArrayList() }.add(entry)
            }
        }

        synchronized(stateLock) {
            entriesByWord = wordMap
            entriesByLength = lengthMap
            usedWordsByLength.clear()
            for (length in lengthMap.keys) {
                val persisted = usageStore?.loadUsedWords(length).orEmpty()
                if (persisted.isNotEmpty()) {
                    val validOnly = persisted.filterTo(HashSet()) { wordMap[it]?.length == length }
                    if (validOnly.isNotEmpty()) {
                        usedWordsByLength[length] = validOnly
                    }
                }
            }
        }
    }

    companion object {
        const val DEFAULT_ASSET_FILE = "special_words_clean.json"
        private const val TAG = "SpecialWordManager"

        private val moshi: Moshi by lazy { Moshi.Builder().build() }
        private val listType = Types.newParameterizedType(List::class.java, SpecialWordEntry::class.java)
        private val listAdapter by lazy { moshi.adapter<List<SpecialWordEntry>>(listType) }

        /**
         * Parses a UTF-8 JSON [InputStream] containing a list of [SpecialWordEntry] objects.
         * Strips optional UTF-8 BOM and normalizes Persian characters (ي/ك -> ی/ک).
         */
        fun parseFromStream(inputStream: InputStream): List<SpecialWordEntry> {
            val rawJson = inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                .removePrefix("\uFEFF")
            return parseFromJson(rawJson)
        }

        /**
         * Parses a UTF-8 JSON string containing a list of [SpecialWordEntry] objects.
         */
        fun parseFromJson(rawJson: String): List<SpecialWordEntry> {
            if (rawJson.isBlank()) return emptyList()
            val decoded = listAdapter.fromJson(rawJson.removePrefix("\uFEFF")).orEmpty()
            return sanitizeEntries(decoded)
        }

        /**
         * Creates a pre-loaded [SpecialWordManager] directly from a JSON string (great for tests).
         */
        fun fromJson(
            rawJson: String,
            usageStore: SpecialWordUsageStore? = null,
            random: Random = Random()
        ): SpecialWordManager = SpecialWordManager(
            preloadedEntries = parseFromJson(rawJson),
            usageStore = usageStore,
            random = random
        )

        private fun sanitizeEntries(raw: List<SpecialWordEntry>): List<SpecialWordEntry> {
            val result = ArrayList<SpecialWordEntry>(raw.size)
            val seenWords = HashSet<String>(raw.size)
            for (item in raw) {
                val cleanWord = PersianNormalizer.normalize(item.word)
                if (cleanWord.isEmpty() || !seenWords.add(cleanWord)) continue
                val cleanClues = item.clues
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                result.add(
                    SpecialWordEntry(
                        word = cleanWord,
                        length = cleanWord.length,
                        clues = cleanClues
                    )
                )
            }
            return result
        }
    }
}
