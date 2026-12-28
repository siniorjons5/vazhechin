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
 * Streams plain-text UTF-8 Persian word banks from two unified single asset files:
 * - [PRIMARY_ASSET_FILE] (`persian_words.txt`): ~16k curated bank used to pick Special & Bonus words.
 * - [REFERENCE_ASSET_FILE] (`persian_reference_words.txt`): ~60k validation bank used to verify whether user-found words are valid Persian words.
 *
 * Format:
 * - One word per line (UTF-8).
 * - Blank lines and lines starting with '#' are ignored.
 * - Optional comma/tab/semicolon/space-separated entries are also supported.
 * - Words are automatically normalized via [PersianNormalizer].
 */
object AssetPersianDictionaryLoader {
    const val PRIMARY_ASSET_FILE = "persian_words.txt"
    const val REFERENCE_ASSET_FILE = "persian_reference_words.txt"
    const val DEFAULT_ASSET_FILE = PRIMARY_ASSET_FILE

    private const val TAG = "WordchinDictLoader"
    private val LINE_DELIMITERS = charArrayOf(',', ';', '\t', ' ', '،', '؛')

    /**
     * Loads the unified Primary (Special & Bonus) word bank from `assets/persian_words.txt`.
     * Falls back to [MasterPersianDictionary.MASTER_VOCABULARY] only if the asset is missing or unusable.
     */
    fun loadPrimaryFromAssets(context: Context): Set<String> {
        return loadFromAssets(context, PRIMARY_ASSET_FILE)
    }

    /**
     * Loads the unified Reference (validation) word bank from `assets/persian_reference_words.txt`.
     * Returns an empty set if the file is missing or contains only comments/blank lines
     * (so validation gracefully falls back to the primary bank until the user adds the 60k file).
     */
    fun loadReferenceFromAssets(context: Context): Set<String> {
        return readAssetIfPresent(context, REFERENCE_ASSET_FILE).also { loaded ->
            Log.d(TAG, "Loaded ${loaded.size} words from assets/$REFERENCE_ASSET_FILE")
        }
    }

    /**
     * Loads and normalizes unique words (length >= 2) from a single unified asset file.
     */
    fun loadFromAssets(
        context: Context,
        assetFileName: String = DEFAULT_ASSET_FILE
    ): Set<String> {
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
