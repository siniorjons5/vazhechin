package com.example.wordchin.data.repository

import android.content.Context
import com.example.wordchin.data.dictionary.AssetPersianDictionaryLoader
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
 * Persists user-imported `.txt` / text-input words in private app storage
 * (`filesDir/imported_word_bank/`), partitioned into dedicated per-length UTF-8 files
 * (`persian_words_3.txt`, `persian_words_4.txt`, `persian_words_5.txt`, ...).
 */
class ImportedWordBankStore(context: Context?) {

    private val bankDir: File? = context?.applicationContext?.let {
        File(it.filesDir, IMPORTED_BANK_DIR)
    }
    private val inMemoryByLength = LinkedHashMap<Int, LinkedHashSet<String>>()

    @Synchronized
    fun addWords(words: Collection<String>): Int {
        if (words.isEmpty()) return 0
        val groupedByLength = LinkedHashMap<Int, LinkedHashSet<String>>()
        for (raw in words) {
            val clean = PersianNormalizer.normalize(raw)
            val len = countVisibleChars(clean)
            if (len >= MIN_WORD_LENGTH) {
                groupedByLength.getOrPut(len) { LinkedHashSet() }.add(clean)
            }
        }

        var addedCount = 0
        for ((len, newWordsForLen) in groupedByLength) {
            val existing = LinkedHashSet(loadWordsByLength(len))
            val before = existing.size
            existing.addAll(newWordsForLen)
            val addedForLen = existing.size - before
            if (addedForLen > 0) {
                persistLength(len, existing)
                addedCount += addedForLen
            }
        }
        return addedCount
    }

    @Synchronized
    fun loadWordsByLength(length: Int): Set<String> {
        if (length < MIN_WORD_LENGTH) return emptySet()
        val dir = bankDir ?: return inMemoryByLength[length]?.toSet() ?: emptySet()
        val target = File(dir, AssetPersianDictionaryLoader.fileNameForLength(length))
        if (!target.exists()) return emptySet()
        return readFileWords(target)
    }

    @Synchronized
    fun loadAllImportedWords(): Set<String> {
        val dir = bankDir
        if (dir == null) {
            val merged = LinkedHashSet<String>()
            for (set in inMemoryByLength.values) {
                merged.addAll(set)
            }
            return merged
        }
        if (!dir.exists() || !dir.isDirectory) return emptySet()
        val files = dir.listFiles { file ->
            file.isFile && file.name.startsWith(FILE_PREFIX) && file.name.endsWith(FILE_SUFFIX)
        } ?: return emptySet()

        val merged = LinkedHashSet<String>()
        for (file in files.sortedBy { it.name }) {
            merged.addAll(readFileWords(file))
        }
        return merged
    }

    @Synchronized
    fun removeWords(words: Collection<String>): Int {
        if (words.isEmpty()) return 0
        val groupedByLength = HashMap<Int, MutableSet<String>>()
        for (raw in words) {
            val clean = PersianNormalizer.normalize(raw)
            val len = countVisibleChars(clean)
            if (len >= MIN_WORD_LENGTH) {
                groupedByLength.getOrPut(len) { HashSet() }.add(clean)
            }
        }
        var totalRemoved = 0
        for ((len, toRemove) in groupedByLength) {
            val current = LinkedHashSet(loadWordsByLength(len))
            val before = current.size
            current.removeAll(toRemove)
            val removed = before - current.size
            if (removed > 0) {
                persistLength(len, current)
                totalRemoved += removed
            }
        }
        return totalRemoved
    }

    private fun readFileWords(file: File): Set<String> {
        return try {
            val result = LinkedHashSet<String>()
            BufferedReader(
                InputStreamReader(FileInputStream(file), StandardCharsets.UTF_8),
                16 * 1024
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

    private fun persistLength(length: Int, words: Set<String>) {
        val dir = bankDir
        if (dir == null) {
            val set = inMemoryByLength.getOrPut(length) { LinkedHashSet() }
            set.clear()
            set.addAll(words)
            return
        }
        try {
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val fileName = AssetPersianDictionaryLoader.fileNameForLength(length)
            val target = File(dir, fileName)
            if (words.isEmpty()) {
                if (target.exists()) {
                    target.delete()
                }
                return
            }
            val tempFile = File(dir, "$fileName.tmp")
            BufferedWriter(
                OutputStreamWriter(FileOutputStream(tempFile, false), StandardCharsets.UTF_8),
                16 * 1024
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
        private const val IMPORTED_BANK_DIR = "imported_word_bank"
        private const val FILE_PREFIX = "persian_words_"
        private const val FILE_SUFFIX = ".txt"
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
