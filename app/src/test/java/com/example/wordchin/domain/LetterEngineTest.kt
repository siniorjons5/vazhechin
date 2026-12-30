package com.example.wordchin.domain

import com.example.wordchin.domain.engine.LetterEngine
import com.example.wordchin.domain.model.LetterItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LetterEngineTest {

    private lateinit var engine: LetterEngine
    private lateinit var letterA1: LetterItem
    private lateinit var letterA2: LetterItem
    private lateinit var letterB: LetterItem
    private lateinit var letterC: LetterItem

    @Before
    fun setUp() {
        // Two distinct instances of Persian letter 'ا'
        letterA1 = LetterItem(id = "alef_1", char = 'ا')
        letterA2 = LetterItem(id = "alef_2", char = 'ا')
        letterB = LetterItem(id = "beh_1", char = 'ب')
        letterC = LetterItem(id = "cheh_1", char = 'چ')

        engine = LetterEngine(listOf(letterA1, letterA2, letterB, letterC))
    }

    @Test
    fun testSelectLetter() {
        assertTrue(engine.canSelect("alef_1"))
        val selected = engine.selectLetter("alef_1")
        assertTrue("Letter should be successfully selected", selected)
        assertTrue(engine.isSelected("alef_1"))
        assertEquals(1, engine.getSelectedLetters().size)
        assertEquals('ا', engine.getSelectedLetters().first().char)
    }

    @Test
    fun testSelectDuplicateLetterInstances() {
        // Selecting two distinct instances of identical character 'ا'
        assertTrue(engine.selectLetter("alef_1"))
        assertTrue("Second instance of 'ا' should also be selectable", engine.selectLetter("alef_2"))

        val selected = engine.getSelectedLetters()
        assertEquals(2, selected.size)
        assertEquals("alef_1", selected[0].id)
        assertEquals("alef_2", selected[1].id)
        assertEquals("اا", engine.getSelectedWord())
    }

    @Test
    fun testPreventDuplicateSelectionOfSameInstance() {
        assertTrue(engine.selectLetter("alef_1"))
        assertFalse("Cannot select already selected letter instance", engine.canSelect("alef_1"))

        val secondSelectionResult = engine.selectLetter("alef_1")
        assertFalse("Selecting identical instance again must fail", secondSelectionResult)
        assertEquals("Selection count should remain 1", 1, engine.getSelectedLetters().size)
    }

    @Test
    fun testPreventSelectingNonExistentLetter() {
        assertFalse(engine.canSelect("non_existent_id"))
        assertFalse(engine.selectLetter("non_existent_id"))
        assertTrue(engine.getSelectedLetters().isEmpty())
    }

    @Test
    fun testRemoveSelectedLetters() {
        engine.selectLetter("alef_1")
        engine.selectLetter("beh_1")
        assertEquals(2, engine.getSelectedLetters().size)

        val removed = engine.removeSelectedLetter("alef_1")
        assertTrue("Selected letter must be successfully removed", removed)
        assertFalse(engine.isSelected("alef_1"))
        assertEquals(1, engine.getSelectedLetters().size)
        assertEquals("ب", engine.getSelectedWord())

        // Ensure removed letter can be re-selected
        assertTrue(engine.canSelect("alef_1"))
        assertTrue(engine.selectLetter("alef_1"))
        assertEquals("با", engine.getSelectedWord())
    }

    @Test
    fun testRemoveLastSelectedLetter() {
        engine.selectLetter("cheh_1")
        engine.selectLetter("beh_1")
        assertEquals("چب", engine.getSelectedWord())

        val lastRemoved = engine.removeLastSelectedLetter()
        assertNotNull(lastRemoved)
        assertEquals("beh_1", lastRemoved?.id)
        assertEquals("چ", engine.getSelectedWord())

        engine.removeLastSelectedLetter()
        assertEquals("", engine.getSelectedWord())

        val removeOnEmpty = engine.removeLastSelectedLetter()
        assertNull(removeOnEmpty)
    }

    @Test
    fun testClearSelection() {
        engine.selectLetter("alef_1")
        engine.selectLetter("alef_2")
        engine.selectLetter("beh_1")
        assertEquals(3, engine.getSelectedLetters().size)

        engine.clearSelection()
        assertTrue(engine.getSelectedLetters().isEmpty())
        assertEquals("", engine.getSelectedWord())
        assertFalse(engine.isSelected("alef_1"))
        assertTrue(engine.canSelect("alef_1"))
    }

    @Test
    fun testGenerateWordInSelectionOrder() {
        // Word: آب
        engine.selectLetter("alef_1")
        engine.selectLetter("beh_1")
        assertEquals("اب", engine.getSelectedWord())

        engine.clearSelection()

        // Reverse Order: با
        engine.selectLetter("beh_1")
        engine.selectLetter("alef_1")
        assertEquals("با", engine.getSelectedWord())
    }

    @Test
    fun testClearSelectedSlotAllowsOnlyOneEmptySlot() {
        engine.selectLetter("alef_1")
        engine.selectLetter("beh_1")
        engine.selectLetter("cheh_1")

        assertTrue(engine.clearSelectedSlot(1))
        assertTrue(engine.hasEmptySlot())
        assertEquals(listOf(letterA1, null, letterC), engine.getSelectedSlots())
        assertEquals("اچ", engine.getSelectedWord())

        // Clearing a second slot while one is empty must fail
        assertFalse(engine.clearSelectedSlot(0))
        assertFalse(engine.clearSelectedSlot(2))
        assertEquals(listOf(letterA1, null, letterC), engine.getSelectedSlots())
    }

    @Test
    fun testSelectLetterFillsEmptySlotBeforeAppending() {
        engine.selectLetter("alef_1")
        engine.selectLetter("beh_1")
        engine.selectLetter("cheh_1")

        assertTrue(engine.clearSelectedSlot(1))
        assertTrue(engine.selectLetter("alef_2"))
        assertFalse(engine.hasEmptySlot())
        assertEquals(listOf(letterA1, letterA2, letterC), engine.getSelectedSlots())
        assertEquals("ااچ", engine.getSelectedWord())

        // Next selection appends to the end once no empty slot remains
        assertTrue(engine.selectLetter("beh_1"))
        assertEquals(listOf(letterA1, letterA2, letterC, letterB), engine.getSelectedSlots())
        assertEquals("ااچب", engine.getSelectedWord())
    }

    @Test
    fun testSwapSelectedSlotsExchangesPositions() {
        engine.selectLetter("alef_1")
        engine.selectLetter("beh_1")
        engine.selectLetter("cheh_1")

        assertTrue(engine.swapSelectedSlots(0, 2))
        assertEquals(listOf(letterC, letterB, letterA1), engine.getSelectedSlots())
        assertEquals("چبا", engine.getSelectedWord())

        assertFalse(engine.swapSelectedSlots(1, 1))
        assertFalse(engine.swapSelectedSlots(-1, 0))
    }
}
