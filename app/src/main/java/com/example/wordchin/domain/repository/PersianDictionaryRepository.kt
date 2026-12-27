package com.example.wordchin.domain.repository

import com.example.wordchin.domain.validator.WordDictionary

/**
 * Authoritative Master Persian Dictionary contract.
 * Provides word verification, lookup, and vocabulary inspection.
 */
interface PersianDictionaryRepository : WordDictionary {
    /**
     * Checks if the word is in the dictionary after normalization.
     */
    override fun contains(normalizedWord: String): Boolean

    /**
     * Returns all normalized words currently registered in the master dictionary.
     */
    fun getAllWords(): Set<String>

    /**
     * Returns words matching a specific character length.
     */
    fun getWordsByLength(length: Int): List<String>

    /**
     * Adds a word to the dictionary, normalizing it first.
     * Returns true if added, false if already present or invalid.
     */
    fun addWord(word: String): Boolean

    /**
     * Adds multiple words to the dictionary.
     * Returns count of newly added words.
     */
    fun addAll(words: Collection<String>): Int

    /**
     * Removes multiple words from the dictionary after normalization.
     * Returns count of removed words.
     */
    fun removeWords(words: Collection<String>): Int = 0

    /**
     * Total number of unique words in the dictionary.
     */
    override fun size(): Int
}
