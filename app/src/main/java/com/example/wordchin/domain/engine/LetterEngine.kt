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
    private val _selectedSlots = mutableListOf<LetterItem?>()

    init {
        setPool(initialPool)
    }

    /**
     * Resets the pool with new letter items and clears current selection.
     */
    fun setPool(letters: List<LetterItem>) {
        _availablePool.clear()
        _availablePool.addAll(letters)
        _selectedSlots.clear()
    }

    /**
     * Returns true if the letter instance exists in the pool and either reuse is allowed
     * or it has not yet been selected.
     */
    fun canSelect(letterId: String): Boolean {
        val exists = _availablePool.any { it.id == letterId }
        if (!exists) return false
        return allowReuse || _selectedSlots.none { it?.id == letterId }
    }

    /**
     * Selects a letter instance by its unique ID.
     * If there is currently an empty slot (from long-pressing a selected tile), fills that slot first;
     * otherwise appends to the end.
     */
    fun selectLetter(letterId: String): Boolean {
        if (!canSelect(letterId)) {
            return false
        }
        val item = _availablePool.firstOrNull { it.id == letterId } ?: return false
        val emptyIndex = _selectedSlots.indexOfFirst { it == null }
        if (emptyIndex != -1) {
            _selectedSlots[emptyIndex] = item
        } else {
            _selectedSlots.add(item)
        }
        return true
    }

    /**
     * Removes an individually selected letter instance by its ID (compacts list).
     * When [allowReuse] is true, removes the most recent matching occurrence.
     */
    fun removeSelectedLetter(letterId: String): Boolean {
        val index = if (allowReuse) {
            _selectedSlots.indexOfLast { it?.id == letterId }
        } else {
            _selectedSlots.indexOfFirst { it?.id == letterId }
        }
        if (index != -1) {
            _selectedSlots.removeAt(index)
            trimTrailingEmptySlots()
            return true
        }
        return false
    }

    /**
     * Empties the letter at [index] leaving a single placeholder hole so the next tapped
     * letter drops into it. Enforces the rule that at most one empty slot can exist at a time.
     * Returns false if there is already an empty slot elsewhere or index is out of bounds / empty.
     */
    fun clearSelectedSlot(index: Int): Boolean {
        if (index !in _selectedSlots.indices) return false
        if (_selectedSlots[index] == null) return false
        // Do not allow two empty slots simultaneously
        if (_selectedSlots.any { it == null }) return false
        _selectedSlots[index] = null
        return true
    }

    /**
     * Swaps the items (or item and placeholder hole) at [indexA] and [indexB].
     */
    fun swapSelectedSlots(indexA: Int, indexB: Int): Boolean {
        if (indexA !in _selectedSlots.indices || indexB !in _selectedSlots.indices) return false
        if (indexA == indexB) return false
        val tmp = _selectedSlots[indexA]
        _selectedSlots[indexA] = _selectedSlots[indexB]
        _selectedSlots[indexB] = tmp
        return true
    }

    /**
     * Returns true if any slot is currently emptied waiting for replacement.
     */
    fun hasEmptySlot(): Boolean = _selectedSlots.any { it == null }

    /**
     * Removes the most recently selected letter (backspace behavior).
     * Returns the removed LetterItem, or null if nothing was selected.
     */
    fun removeLastSelectedLetter(): LetterItem? {
        while (_selectedSlots.isNotEmpty() && _selectedSlots.last() == null) {
            _selectedSlots.removeAt(_selectedSlots.lastIndex)
        }
        if (_selectedSlots.isEmpty()) return null
        val removed = _selectedSlots.removeAt(_selectedSlots.lastIndex)
        trimTrailingEmptySlots()
        return removed
    }

    /**
     * Clears all currently selected letters and empty slots.
     */
    fun clearSelection() {
        _selectedSlots.clear()
    }

    /**
     * Returns the current word formed by the non-empty selected letters in order.
     */
    fun getSelectedWord(): String {
        return _selectedSlots.filterNotNull().joinToString(separator = "") { it.char.toString() }
    }

    /**
     * Checks if a specific letter instance is currently selected.
     */
    fun isSelected(letterId: String): Boolean {
        return _selectedSlots.any { it?.id == letterId }
    }

    /**
     * Read-only view of all available letters in the pool.
     */
    fun getAvailableLetters(): List<LetterItem> = _availablePool.toList()

    /**
     * Read-only view of the non-empty selected letters in order of selection.
     */
    fun getSelectedLetters(): List<LetterItem> = _selectedSlots.filterNotNull()

    /**
     * Read-only view of the selected slots including at most one null placeholder slot.
     */
    fun getSelectedSlots(): List<LetterItem?> = _selectedSlots.toList()

    private fun trimTrailingEmptySlots() {
        while (_selectedSlots.isNotEmpty() && _selectedSlots.last() == null) {
            _selectedSlots.removeAt(_selectedSlots.lastIndex)
        }
    }
}
