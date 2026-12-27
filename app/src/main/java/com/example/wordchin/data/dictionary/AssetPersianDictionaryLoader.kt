package com.example.wordchin.data.dictionary

import android.content.Context
import android.util.Log
import com.example.wordchin.domain.validator.PersianNormalizer
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * Streams a plain-text UTF-8 Persian word bank from Android assets without loading
 * the entire raw file string into memory.
 *
 * File location: app/src/main/assets/persian_words.txt
 * Format:
 * - One word per line (UTF-8).
 * - Blank lines and lines starting with '#' are ignored.
 * - Optional comma/tab/semicolon-separated entries are also supported.
 * - Words are automatically normalized via [PersianNormalizer].
 */
object AssetPersianDictionaryLoader {
    const val DEFAULT_ASSET_FILE = "persian_words.txt"
    private const val TAG = "WordchinDictLoader"
    private val LINE_DELIMITERS = charArrayOf(',', ';', '\t', '،', '؛')

    /**
     * Loads and normalizes unique words (length >= 2) from [assetFileName] in app assets.
     * Falls back to [MasterPersianDictionary.MASTER_VOCABULARY] if the file is missing or yields no words.
     */
    fun loadFromAssets(
        context: Context,
        assetFileName: String = DEFAULT_ASSET_FILE
    ): Set<String> {
        return try {
            context.assets.open(assetFileName).use { inputStream ->
                val loaded = readWords(inputStream)
                if (loaded.isNotEmpty()) {
                    Log.d(TAG, "Loaded ${loaded.size} words from assets/$assetFileName")
                    loaded
                } else {
                    Log.w(TAG, "assets/$assetFileName is empty; using built-in fallback vocabulary")
                    MasterPersianDictionary.MASTER_VOCABULARY.toCollection(LinkedHashSet())
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read assets/$assetFileName (${e.message}); using built-in fallback vocabulary")
            MasterPersianDictionary.MASTER_VOCABULARY.toCollection(LinkedHashSet())
        }
    }

    /**
     * Streams words from any UTF-8 [InputStream], skipping BOM, blank lines, and '#' comments.
     */
    fun readWords(inputStream: InputStream): Set<String> {
        val result = LinkedHashSet<String>()
        BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8), 32 * 1024).use { reader ->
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
