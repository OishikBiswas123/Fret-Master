package com.fretmaster.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceTypeTest {

    @Test
    fun `range matching a single voice type classifies cleanly`() {
        assertEquals("Bass", classifyVoiceType(40, 51)?.name)
        assertEquals("Baritone", classifyVoiceType(45, 57)?.name)
        assertEquals("Tenor", classifyVoiceType(48, 64)?.name)
        assertEquals("Alto", classifyVoiceType(53, 69)?.name)
        assertEquals("Mezzo-Soprano", classifyVoiceType(55, 72)?.name)
        assertEquals("Soprano", classifyVoiceType(60, 84)?.name)
    }

    @Test
    fun `wide range still resolves to a plausible voice type`() {
        val voice = classifyVoiceType(40, 84)
        assertNotNull(voice)
    }

    @Test
    fun `inverted range is rejected`() {
        assertNull(classifyVoiceType(60, 40))
    }
}
