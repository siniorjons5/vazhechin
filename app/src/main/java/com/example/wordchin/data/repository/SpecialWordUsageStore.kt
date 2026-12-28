package com.example.wordchin.data.repository

import android.content.Context

/**
 * Persists used special word sets per word length offline in SharedPreferences
 * so players do not see repeated special words across app restarts until a
 * length bucket is exhausted and automatically reset.
 */
interface SpecialWordUsageStore {
    fun loadUsedWords(length: Int): Set<String>
    fun saveUsedWords(length: Int, words: Set<String>)
    fun clearUsedWords(length: Int)
    fun clearAll()
}

class SharedPrefsSpecialWordUsageStore(
    context: Context?
) : SpecialWordUsageStore {

    private val prefs = context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val inMemoryFallback = HashMap<Int, MutableSet<String>>()

    override fun loadUsedWords(length: Int): Set<String> {
        val p = prefs ?: return inMemoryFallback[length]?.toSet().orEmpty()
        return p.getStringSet(keyFor(length), emptySet())?.toSet().orEmpty()
    }

    override fun saveUsedWords(length: Int, words: Set<String>) {
        val p = prefs
        if (p == null) {
            inMemoryFallback[length] = words.toMutableSet()
            return
        }
        p.edit().putStringSet(keyFor(length), HashSet(words)).apply()
    }

    override fun clearUsedWords(length: Int) {
        val p = prefs
        if (p == null) {
            inMemoryFallback.remove(length)
            return
        }
        p.edit().remove(keyFor(length)).apply()
    }

    override fun clearAll() {
        val p = prefs
        if (p == null) {
            inMemoryFallback.clear()
            return
        }
        val editor = p.edit()
        p.all.keys.filter { it.startsWith(KEY_PREFIX) }.forEach { editor.remove(it) }
        editor.apply()
    }

    private fun keyFor(length: Int): String = "$KEY_PREFIX$length"

    companion object {
        private const val PREFS_NAME = "wordchin_special_word_usage"
        private const val KEY_PREFIX = "used_len_"
    }
}
