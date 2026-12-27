package com.example.wordchin.domain.engine

import com.example.wordchin.domain.model.LetterItem

/**
 * LetterEngine manages letter pools, unique selections, order preservation,
 * and word composition from selected letters.
 *
 * Requirements:
 * - Each letter has a unique ID.
 * - Multiple identical letters are supported (e.g., two distinct 'ا' instances).
 * - A letter instance can only be selected once.
 * - Selection order is strictly preserved.
 * - Selected letters can be removed individually or cleared completely.
 * - Prevents selecting more copies than available in the pool.
 * - Generates the assembled word in selection order.
 */
class LetterEngine(
    initialPool: List<LetterItem> = emptyList(),
    val allowReuse: Boolean = false
) {
    private val _availablePool = mutableListOf<LetterItem>()
    private val _selectedLetters = mutableListOf<LetterItem>()

    init {
        setPool(initialPool)
    }

    /**
     * Resets the pool with new letter items and clears current selection.
     */
    fun setPool(letters: List<LetterItem>) {
        _availablePool.clear()
        _availablePool.addAll(letters)
        _selectedLetters.clear()
    }

    /**
     * Returns true if the letter instance exists in the pool and either reuse is allowed
     * or it has not yet been selected.
     */
    fun canSelect(letterId: String): Boolean {
        val exists = _availablePool.any { it.id == letterId }
        if (!exists) return false
        return allowReuse || _selectedLetters.none { it.id == letterId }
    }

    /**
     * Selects a letter instance by its unique ID.
     * Preserves selection order.
     * When [allowReuse] is true, the same letter instance may be selected multiple times.
     * Returns true if selected, false if selection is rejected.
     */
    fun selectLetter(letterId: String): Boolean {
        if (!canSelect(letterId)) {
            return false
        }
        val item = _availablePool.firstOrNull { it.id == letterId } ?: return false
        _selectedLetters.add(item)
        return true
    }

    /**
     * Removes an individually selected letter instance by its ID.
     * When [allowReuse] is true, removes the most recent matching occurrence.
     * Returns true if removed, false if it was not selected.
     */
    fun removeSelectedLetter(letterId: String): Boolean {
        val index = if (allowReuse) {
            _selectedLetters.indexOfLast { it.id == letterId }
        } else {
            _selectedLetters.indexOfFirst { it.id == letterId }
        }
        if (index != -1) {
            _selectedLetters.removeAt(index)
            return true
        }
        return false
    }

    /**
     * Removes the most recently selected letter (backspace behavior).
     * Returns the removed LetterItem, or null if nothing was selected.
     */
    fun removeLastSelectedLetter(): LetterItem? {
        if (_selectedLetters.isEmpty()) return null
        return _selectedLetters.removeAt(_selectedLetters.lastIndex)
    }

    /**
     * Clears all currently selected letters.
     */
    fun clearSelection() {
        _selectedLetters.clear()
    }

    /**
     * Returns the current word formed by the selected letters in their exact selection order.
     */
    fun getSelectedWord(): String {
        return _selectedLetters.joinToString(separator = "") { it.char.toString() }
    }

    /**
     * Checks if a specific letter instance is currently selected.
     */
    fun isSelected(letterId: String): Boolean {
        return _selectedLetters.any { it.id == letterId }
    }

    /**
     * Read-only view of all available letters in the pool.
     */
    fun getAvailableLetters(): List<LetterItem> = _availablePool.toList()

    /**
     * Read-only view of the selected letters in order of selection.
     */
    fun getSelectedLetters(): List<LetterItem> = _selectedLetters.toList()
}
