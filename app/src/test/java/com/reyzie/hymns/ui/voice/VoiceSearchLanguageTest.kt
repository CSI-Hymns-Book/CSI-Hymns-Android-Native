package com.reyzie.hymns.ui.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceSearchLanguageTest {
    @Test
    fun `missing saved choice defaults to Kannada`() {
        assertEquals(VoiceSearchLanguage.KANNADA, VoiceSearchLanguage.fromStorage(null))
    }

    @Test
    fun `unknown saved choice defaults to Kannada`() {
        assertEquals(VoiceSearchLanguage.KANNADA, VoiceSearchLanguage.fromStorage("hindi"))
    }

    @Test
    fun `saved choices round trip`() {
        VoiceSearchLanguage.entries.forEach {
            assertEquals(it, VoiceSearchLanguage.fromStorage(it.storageValue))
        }
    }

    @Test
    fun `next toggles between the two languages`() {
        assertEquals(VoiceSearchLanguage.ENGLISH, VoiceSearchLanguage.KANNADA.next)
        assertEquals(VoiceSearchLanguage.KANNADA, VoiceSearchLanguage.ENGLISH.next)
    }

    @Test
    fun `Kannada uses the Kannada recognizer and English uses Indian English`() {
        assertEquals("kn-IN", VoiceSearchLanguage.KANNADA.localeTag)
        assertEquals("en-IN", VoiceSearchLanguage.ENGLISH.localeTag)
        assertEquals("ಕ", VoiceSearchLanguage.KANNADA.shortLabel)
        assertEquals("EN", VoiceSearchLanguage.ENGLISH.shortLabel)
    }
}
