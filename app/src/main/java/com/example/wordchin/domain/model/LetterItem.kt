package com.example.wordchin.domain.model

import java.util.UUID

/**
 * Represents a discrete Persian letter tile.
 *
 * Requirements:
 * - Each letter instance has a globally unique ID.
 * - Multiple identical letters can exist (e.g. two separate 'ا' instances).
 * - A letter instance can only be selected once.
 */
data class LetterItem(
    val id: String = UUID.randomUUID().toString(),
    val char: Char,
    val displayString: String = char.toString()
) {
    companion object {
        /**
         * Convenience factory to build a list of LetterItems from a Persian string
         * or sequence of characters, assigning unique IDs to each character instance.
         */
        fun fromCharacters(chars: Iterable<Char>): List<LetterItem> {
            return chars.map { c ->
                LetterItem(
                    id = UUID.randomUUID().toString(),
                    char = c,
                    displayString = c.toString()
                )
            }
        }

        fun fromString(text: String): List<LetterItem> {
            return text.filter { !it.isWhitespace() }.map { c ->
                LetterItem(
                    id = UUID.randomUUID().toString(),
                    char = c,
                    displayString = c.toString()
                )
            }
        }
    }
}
