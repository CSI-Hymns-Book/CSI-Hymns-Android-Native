package com.reyzie.hymns.ui.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceStopTimingTest {
    @Test
    fun `new words restart the silence timer`() {
        assertEquals(VoiceStopTiming.SILENCE_TIMEOUT_MS, VoiceStopTiming.delayAfter("", "ಯೇಸು"))
        assertEquals(VoiceStopTiming.SILENCE_TIMEOUT_MS, VoiceStopTiming.delayAfter("ಯೇಸು", "ಯೇಸು ಕ್ರಿಸ್ತ"))
    }

    @Test
    fun `repeated text leaves the timer alone`() {
        assertNull(VoiceStopTiming.delayAfter("silent night", "silent night "))
    }

    @Test
    fun `empty or missing text leaves the timer alone`() {
        assertNull(VoiceStopTiming.delayAfter("", null))
        assertNull(VoiceStopTiming.delayAfter("", "  "))
    }

    @Test
    fun `silence timeout is shorter than the first-word timeout`() {
        assertEquals(1_600L, VoiceStopTiming.SILENCE_TIMEOUT_MS)
        assertEquals(5_000L, VoiceStopTiming.NO_SPEECH_TIMEOUT_MS)
    }
}
