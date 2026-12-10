package com.fretmaster.ui.learner

import com.fretmaster.data.model.ChordInstrument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnerStateTest {

    @Test
    fun `guitar favourites keep their existing bare names`() {
        val state = LearnerState(
            instrument = ChordInstrument.GUITAR,
            favourites = setOf("Am", "ukulele:C"),
        )
        assertEquals("Am", state.favouriteKey("Am"))
        assertTrue(state.isFavourite("Am"))
        assertFalse(state.isFavourite("C"))
        assertEquals(1, state.favouriteCount)
    }

    @Test
    fun `ukulele favourites never collide with guitar names`() {
        val state = LearnerState(
            instrument = ChordInstrument.UKULELE,
            favourites = setOf("Am", "ukulele:C"),
        )
        assertEquals("ukulele:C", state.favouriteKey("C"))
        assertTrue(state.isFavourite("C"))
        assertFalse(state.isFavourite("Am"))
        assertEquals(1, state.favouriteCount)
    }

    @Test
    fun `categories follow the selected instrument`() {
        assertEquals(
            ChordInstrument.GUITAR,
            LearnerState(instrument = ChordInstrument.GUITAR).instrument,
        )
        val uke = LearnerState(instrument = ChordInstrument.UKULELE)
        assertTrue(uke.categories.all { category -> category.chords.all { it.frets.size == 4 } })
    }
}
