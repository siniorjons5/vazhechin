package com.example.wordchin.domain.validator

/**
 * Normalizes Persian and Arabic text according to standard orthographic rules.
 *
 * Rules:
 * - Converts Arabic ي (\u064A) and ى (\u0649) to Persian ی (\u06CC).
 * - Converts Arabic ك (\u0643) to Persian ک (\u06A9).
 * - Strips Tashkeel (Arabic diacritics / harakat).
 * - Consistently handles Zero-Width Non-Joiner (ZWNJ \u200C):
 *     - Strips leading and trailing ZWNJ.
 *     - Collapses consecutive ZWNJs into a single instance.
 *     - Resolves redundant ZWNJ surrounding spaces.
 * - Trims and normalizes multiple whitespace characters.
 */
object PersianNormalizer {
    const val ZWNJ = '\u200C'

    private const val ARABIC_YEH = '\u064A' // ي
    private const val ARABIC_ALEF_MAKSURA = '\u0649' // ى
    private const val PERSIAN_YEH = '\u06CC' // ی

    private const val ARABIC_KAF = '\u0643' // ك
    private const val PERSIAN_KEHEH = '\u06A9' // ک

    // Arabic tashkeel / diacritics: Tanwin, Fatha, Damma, Kasra, Shadda, Sukun, etc.
    private val TASHKEEL_REGEX = Regex("[\u064B-\u065F\u0670]")

    // Multiple consecutive ZWNJs
    private val MULTIPLE_ZWNJ_REGEX = Regex("\u200C{2,}")

    // Whitespace collapse
    private val MULTIPLE_WHITESPACE_REGEX = Regex("\\s+")

    /**
     * Normalizes a Persian word or text string.
     */
    fun normalize(rawText: String?): String {
        if (rawText.isNullOrBlank()) return ""

        var text = rawText

        // 1. Strip Tashkeel / diacritics
        text = text.replace(TASHKEEL_REGEX, "")

        // 2. Character mapping: Arabic Yeh -> Persian Yeh
        text = text.replace(ARABIC_YEH, PERSIAN_YEH)
        text = text.replace(ARABIC_ALEF_MAKSURA, PERSIAN_YEH)

        // 3. Character mapping: Arabic Kaf -> Persian Keheh
        text = text.replace(ARABIC_KAF, PERSIAN_KEHEH)

        // 4. Handle ZWNJ consistently:
        // Collapse multiple ZWNJ into a single one
        text = text.replace(MULTIPLE_ZWNJ_REGEX, ZWNJ.toString())

        // Remove ZWNJ immediately adjacent to spaces
        text = text.replace(Regex("\\s+\u200C"), " ")
        text = text.replace(Regex("\u200C\\s+"), " ")

        // 5. Normalize whitespace
        text = text.replace(MULTIPLE_WHITESPACE_REGEX, " ")

        // 6. Trim leading & trailing whitespace and ZWNJ
        text = text.trim { it.isWhitespace() || it == ZWNJ }

        return text
    }
}
