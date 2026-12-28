package com.example.wordchin.domain.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Represents a single curated special word entry from `assets/special_words_clean.json`.
 *
 * Each entry contains:
 * - [word]: Clean, unique normalized Persian word (no spaces or ZWNJ).
 * - [length]: Exact letter count matching [word] (2..8).
 * - [clues]: Ordered list of 5 single-word Persian clues used sequentially by the Hint system.
 */
@JsonClass(generateAdapter = true)
data class SpecialWordEntry(
    @Json(name = "word") val word: String,
    @Json(name = "length") val length: Int,
    @Json(name = "clues") val clues: List<String>
)
