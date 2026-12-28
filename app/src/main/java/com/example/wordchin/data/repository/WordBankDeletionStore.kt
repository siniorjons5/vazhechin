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
 * Persists user-deleted words from a unified word bank in a single private UTF-8 file
 * so deletions survive app restarts even though bundled asset text files are read-only.
 */
class WordBankDeletionStore(
    context: Context?,
    private val fileName: String = PRIMARY_FILE_NAME
) {

    private val file: File? = context?.applicationContext?.let {
        File(it.filesDir, fileName)
    }
    private val inMemoryFallback = LinkedHashSet<String>()

    @Synchronized
    fun loadDeletedWords(): Set<String> {
        val target = file ?: return inMemoryFallback.toSet()
        if (!target.exists()) return emptySet()
        return try {
            val result = LinkedHashSet<String>()
            BufferedReader(
                InputStreamReader(FileInputStream(target), StandardCharsets.UTF_8),
                16 * 1024
            ).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val clean = PersianNormalizer.normalize(line.trim())
                    if (clean.length >= 2) {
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
    fun addDeletedWords(words: Collection<String>): Int {
        if (words.isEmpty()) return 0
        val current = LinkedHashSet(loadDeletedWords())
        var added = 0
        for (raw in words) {
            val clean = PersianNormalizer.normalize(raw)
            if (clean.length >= 2 && current.add(clean)) {
                added++
            }
        }
        if (added > 0) {
            persist(current)
        }
        return added
    }

    @Synchronized
    fun removeDeletedWords(words: Collection<String>): Int {
        if (words.isEmpty()) return 0
        val current = LinkedHashSet(loadDeletedWords())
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

    @Synchronized
    fun restoreAll() {
        val target = file
        if (target == null) {
            inMemoryFallback.clear()
            return
        }
        try {
            if (target.exists()) {
                target.delete()
            }
        } catch (_: Exception) {
            persist(emptySet())
        }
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
        const val PRIMARY_FILE_NAME = "deleted_words.txt"
        const val REFERENCE_FILE_NAME = "reference_deleted_words.txt"
    }
}
