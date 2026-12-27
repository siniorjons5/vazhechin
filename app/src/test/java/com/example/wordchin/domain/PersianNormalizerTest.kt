package com.example.wordchin.domain

import com.example.wordchin.domain.validator.PersianNormalizer
import org.junit.Assert.assertEquals
import org.junit.Test

class PersianNormalizerTest {

    @Test
    fun testArabicYehConversion() {
        // Arabic Yeh (\u064A) -> Persian Yeh (\u06CC)
        val arabicYehWord = "على" // with alef maksura \u0649
        val normalized1 = PersianNormalizer.normalize(arabicYehWord)
        assertEquals("علی", normalized1)

        val arabicYehWord2 = "كتابي" // with Arabic Yeh \u064A
        val normalized2 = PersianNormalizer.normalize(arabicYehWord2)
        assertEquals("کتابی", normalized2)
    }

    @Test
    fun testArabicKafConversion() {
        // Arabic Kaf (\u0643) -> Persian Keheh (\u06A9)
        val arabicKafWord = "كتاب"
        val normalized = PersianNormalizer.normalize(arabicKafWord)
        assertEquals("کتاب", normalized)
        assertEquals('\u06A9', normalized[0])
    }

    @Test
    fun testWhitespaceNormalization() {
        // Leading, trailing, and duplicate spaces
        val messy = "   سلام    دوست   من   "
        val normalized = PersianNormalizer.normalize(messy)
        assertEquals("سلام دوست من", normalized)
    }

    @Test
    fun testZwnjHandling() {
        // Leading and trailing ZWNJ should be stripped
        val trailingZwnj = "\u200Cواژه‌چین\u200C"
        val normalized1 = PersianNormalizer.normalize(trailingZwnj)
        assertEquals("واژه‌چین", normalized1)

        // Multiple consecutive ZWNJs collapsed to single
        val multipleZwnj = "دانش\u200C\u200C\u200Cآموز"
        val normalized2 = PersianNormalizer.normalize(multipleZwnj)
        assertEquals("دانش\u200Cآموز", normalized2)

        // ZWNJ adjacent to whitespace resolved
        val spaceWithZwnj = "سلام \u200C جهان"
        val normalized3 = PersianNormalizer.normalize(spaceWithZwnj)
        assertEquals("سلام جهان", normalized3)
    }

    @Test
    fun testTashkeelRemoval() {
        // Strips Fatha, Damma, Kasra, Shadda, Sukun
        val withTashkeel = "سَلَامٌ"
        val normalized = PersianNormalizer.normalize(withTashkeel)
        assertEquals("سلام", normalized)
    }

    @Test
    fun testEmptyAndBlankStrings() {
        assertEquals("", PersianNormalizer.normalize(""))
        assertEquals("", PersianNormalizer.normalize("   "))
        assertEquals("", PersianNormalizer.normalize(null))
    }
}
