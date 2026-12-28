package com.example.wordchin.data.repository

import android.content.Context
import com.example.wordchin.domain.validator.PersianNormalizer
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

/**
 * Persists user-imported `.txt` / text-input words in a single unified UTF-8 file per word bank
 * (`primary_imported_words.txt` for the 16k Special/Bonus bank, `reference_imported_words.txt` for the 60k validation bank).
 */
class ImportedWordBankStore(
    context: Context?,
    private val fileName: String = PRIMARY_FILE_NAME
) {

    private val file: File? = context?.applicationContext?.let {
        File(it.filesDir, fileName)
    }
    private val inMemoryFallback = LinkedHashSet<String>()

    @Synchronized
    fun addWords(words: Collection<String>): Int {
        if (words.isEmpty()) return 0
        val existing = LinkedHashSet(loadAllImportedWords())
        val before = existing.size
        for (raw in words) {
            val clean = PersianNormalizer.normalize(raw)
            if (countVisibleChars(clean) >= MIN_WORD_LENGTH) {
                existing.add(clean)
            }
        }
        val addedCount = existing.size - before
        if (addedCount > 0) {
            persist(existing)
        }
        return addedCount
    }

    @Synchronized
    fun loadAllImportedWords(): Set<String> {
        val target = file ?: return inMemoryFallback.toSet()
        if (!target.exists()) return emptySet()
        return try {
            val result = LinkedHashSet<String>()
            BufferedReader(
                InputStreamReader(FileInputStream(target), StandardCharsets.UTF_8),
                32 * 1024
            ).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val clean = PersianNormalizer.normalize(line.trim())
                    if (countVisibleChars(clean) >= MIN_WORD_LENGTH) {
                        result.add(clean)
                    }
                    line = reader.readLine()
                }
            }
            result
        } catch (_: Exception) {
            emptySet()
        }
    }

    @Synchronized
    fun removeWords(words: Collection<String>): Int {
        if (words.isEmpty()) return 0
        val current = LinkedHashSet(loadAllImportedWords())
        var removed = 0
        for (raw in words) {
            val clean = PersianNormalizer.normalize(raw)
            if (clean.isNotEmpty() && current.remove(clean)) {
                removed++
            }
        }
        if (removed > 0) {
            persist(current)
        }
        return removed
    }

    private fun persist(words: Set<String>) {
        val target = file
        if (target == null) {
            inMemoryFallback.clear()
            inMemoryFallback.addAll(words)
            return
        }
        try {
            val tempFile = File(target.parentFile, "$fileName.tmp")
            BufferedWriter(
                OutputStreamWriter(FileOutputStream(tempFile, false), StandardCharsets.UTF_8),
                32 * 1024
            ).use { writer ->
                for (word in words) {
                    writer.write(word)
                    writer.newLine()
                }
            }
            if (target.exists()) {
                target.delete()
            }
            tempFile.renameTo(target)
        } catch (_: Exception) {
            // Keep existing file intact if write fails.
        }
    }

    companion object {
        const val PRIMARY_FILE_NAME = "primary_imported_words.txt"
        const val REFERENCE_FILE_NAME = "reference_imported_words.txt"
        private const val MIN_WORD_LENGTH = 2

        fun countVisibleChars(word: String): Int {
            var count = 0
            for (i in 0 until word.length) {
                val c = word[i]
                if (c != PersianNormalizer.ZWNJ && !c.isWhitespace()) {
                    count++
                }
            }
            return count
        }
    }
}
