package com.example.wordchin.data.dictionary

import android.content.Context
import android.util.Log
import com.example.wordchin.domain.validator.PersianNormalizer
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * Streams plain-text UTF-8 Persian word banks from separate per-length Android asset files
 * so each length tier stays lightweight, easy to maintain, and fast to load.
 *
 * Asset files in app/src/main/assets/:
 * - persian_words_4.txt (4-letter words)
 * - persian_words_5.txt (5-letter words)
 * - persian_words_6.txt (6-letter words)
 * - persian_words_7.txt (7-letter words)
 * - persian_words_8.txt (8-letter words)
 *
 * Format:
 * - One word per line (UTF-8).
 * - Blank lines and lines starting with '#' are ignored.
 * - Optional comma/tab/semicolon-separated entries are also supported.
 * - Words are automatically normalized via [PersianNormalizer].
 */
object AssetPersianDictionaryLoader {
    const val DEFAULT_ASSET_FILE = "persian_words.txt"

    /** Dedicated per-length word bank files under app/src/main/assets/. */
    val LENGTH_ASSET_FILES: Map<Int, String> = mapOf(
        4 to "persian_words_4.txt",
        5 to "persian_words_5.txt",
        6 to "persian_words_6.txt",
        7 to "persian_words_7.txt",
        8 to "persian_words_8.txt"
    )

    private const val TAG = "WordchinDictLoader"
    private val LINE_DELIMITERS = charArrayOf(',', ';', '\t', ' ', '،', '؛')

    /** Dedicated per-length word bank file name convention (e.g. persian_words_4.txt). */
    fun fileNameForLength(length: Int): String = "persian_words_${length}.txt"

    /**
     * Streams ONLY the dedicated word bank file for a single word length (e.g. 4..8).
     */
    fun loadByLength(context: Context, length: Int): Set<String> {
        val fileName = LENGTH_ASSET_FILES[length] ?: return emptySet()
        return readAssetIfPresent(context, fileName)
    }

    /**
     * Loads and merges all separate per-length word bank files (`persian_words_4.txt` .. `persian_words_8.txt`).
     * Also checks optional `persian_words_3.txt` if present.
     * Falls back to legacy `persian_words.txt` or [MasterPersianDictionary.MASTER_VOCABULARY] only if split files are missing/empty.
     */
    fun loadFromLengthAssets(context: Context): Set<String> {
        val merged = LinkedHashSet<String>()
        var filesLoaded = 0

        val optionalThreeLetter = readAssetIfPresent(context, "persian_words_3.txt")
        if (optionalThreeLetter.isNotEmpty()) {
            merged.addAll(optionalThreeLetter)
            filesLoaded++
        }

        for ((length, fileName) in LENGTH_ASSET_FILES) {
            val words = readAssetIfPresent(context, fileName)
            if (words.isNotEmpty()) {
                merged.addAll(words)
                filesLoaded++
                Log.d(TAG, "Loaded ${words.size} words from assets/$fileName (len=$length)")
            }
        }

        val playableCount = merged.count { word -> countVisibleChars(word) >= MIN_PLAYABLE_WORD_LENGTH }
        if (playableCount >= MIN_PLAYABLE_WORDS_COUNT) {
            Log.d(TAG, "Loaded ${merged.size} total unique words from $filesLoaded split length file(s)")
            return merged
        }

        // Legacy single-file fallback if split assets were removed
        val legacyWords = readAssetIfPresent(context, DEFAULT_ASSET_FILE)
        if (legacyWords.isNotEmpty()) {
            merged.addAll(legacyWords)
            Log.w(TAG, "Split length files empty/missing; loaded ${legacyWords.size} words from legacy assets/$DEFAULT_ASSET_FILE")
            return merged
        }

        Log.w(TAG, "All asset word banks empty/missing; using built-in fallback vocabulary")
        return MasterPersianDictionary.MASTER_VOCABULARY.toCollection(LinkedHashSet())
    }

    /**
     * Loads and normalizes unique words (length >= 2) from split length banks by default,
     * or from a specific [assetFileName] if explicitly supplied.
     */
    fun loadFromAssets(
        context: Context,
        assetFileName: String = DEFAULT_ASSET_FILE
    ): Set<String> {
        if (assetFileName == DEFAULT_ASSET_FILE) {
            return loadFromLengthAssets(context)
        }
        return try {
            context.assets.open(assetFileName).use { inputStream ->
                val loaded = readWords(inputStream)
                val playableCount = loaded.count { word -> countVisibleChars(word) >= MIN_PLAYABLE_WORD_LENGTH }
                when {
                    playableCount >= MIN_PLAYABLE_WORDS_COUNT -> {
                        Log.d(TAG, "Loaded ${loaded.size} words from assets/$assetFileName")
                        loaded
                    }
                    loaded.isNotEmpty() -> {
                        Log.w(
                            TAG,
                            "assets/$assetFileName has only $playableCount playable word(s); merging built-in vocabulary so stages can generate"
                        )
                        LinkedHashSet<String>(loaded.size + MasterPersianDictionary.MASTER_VOCABULARY.size).apply {
                            addAll(loaded)
                            for (word in MasterPersianDictionary.MASTER_VOCABULARY) {
                                add(PersianNormalizer.normalize(word))
                            }
                        }
                    }
                    else -> {
                        Log.w(TAG, "assets/$assetFileName is empty; using built-in fallback vocabulary")
                        MasterPersianDictionary.MASTER_VOCABULARY.toCollection(LinkedHashSet())
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read assets/$assetFileName (${e.message}); using built-in fallback vocabulary")
            MasterPersianDictionary.MASTER_VOCABULARY.toCollection(LinkedHashSet())
        }
    }

    private fun readAssetIfPresent(context: Context, assetFileName: String): Set<String> {
        return try {
            context.assets.open(assetFileName).use { inputStream ->
                readWords(inputStream)
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    private const val MIN_PLAYABLE_WORD_LENGTH = 3
    private const val MIN_PLAYABLE_WORDS_COUNT = 2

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

    /**
     * Parses words from raw pasted or typed UTF-8 text.
     */
    fun parseWords(rawText: String): Set<String> {
        if (rawText.isBlank()) return emptySet()
        return readWords(ByteArrayInputStream(rawText.toByteArray(StandardCharsets.UTF_8)))
    }

    /**
     * Streams words from any UTF-8 [InputStream], skipping BOM, blank lines, and '#' comments.
     */
    fun readWords(inputStream: InputStream): Set<String> {
        val result = LinkedHashSet<String>()
        BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8), 8 * 1024).use { reader ->
            var isFirstLine = true
            var line: String? = reader.readLine()
            while (line != null) {
                val cleanedLine = if (isFirstLine) {
                    isFirstLine = false
                    line.removePrefix("\uFEFF")
                } else {
                    line
                }.trim()

                if (cleanedLine.isNotEmpty() && !cleanedLine.startsWith('#')) {
                    if (cleanedLine.indexOfAny(LINE_DELIMITERS) >= 0) {
                        val tokens = cleanedLine.split(*LINE_DELIMITERS)
                        for (token in tokens) {
                            addIfValid(token, result)
                        }
                    } else {
                        addIfValid(cleanedLine, result)
                    }
                }
                line = reader.readLine()
            }
        }
        return result
    }

    private fun addIfValid(raw: String, out: MutableSet<String>) {
        val normalized = PersianNormalizer.normalize(raw)
        if (normalized.length >= 2) {
            out.add(normalized)
        }
    }
}
