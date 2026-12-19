package com.reyzie.hymns.ui.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSearchErrorsTest {
    private val kannada = VoiceSearchLanguage.KANNADA

    @Test
    fun `nothing heard returns quietly to idle`() {
        listOf(VoiceSearchErrors.ERROR_NO_MATCH, VoiceSearchErrors.ERROR_SPEECH_TIMEOUT, VoiceSearchErrors.ERROR_CLIENT)
            .forEach { assertEquals(VoiceErrorOutcome.Quiet, VoiceSearchErrors.outcomeFor(it, kannada)) }
    }

    @Test
    fun `missing permission is reported as denied`() {
        assertEquals(
            VoiceErrorOutcome.PermissionDenied,
            VoiceSearchErrors.outcomeFor(VoiceSearchErrors.ERROR_INSUFFICIENT_PERMISSIONS, kannada),
        )
    }

    @Test
    fun `network errors mention the internet connection`() {
        listOf(
            VoiceSearchErrors.ERROR_NETWORK,
            VoiceSearchErrors.ERROR_NETWORK_TIMEOUT,
            VoiceSearchErrors.ERROR_SERVER,
            VoiceSearchErrors.ERROR_SERVER_DISCONNECTED,
        ).forEach {
            val outcome = VoiceSearchErrors.outcomeFor(it, kannada)
            assertTrue(outcome is VoiceErrorOutcome.Message && "internet" in outcome.text)
        }
    }

    @Test
    fun `unsupported language suggests switching to the other language`() {
        val outcome = VoiceSearchErrors.outcomeFor(VoiceSearchErrors.ERROR_LANGUAGE_NOT_SUPPORTED, kannada)
        assertTrue(outcome is VoiceErrorOutcome.Message)
        val text = (outcome as VoiceErrorOutcome.Message).text
        assertTrue("ಕನ್ನಡ" in text)
        assertTrue("English" in text)
    }

    @Test
    fun `unknown errors still give a message`() {
        assertTrue(VoiceSearchErrors.outcomeFor(999, kannada) is VoiceErrorOutcome.Message)
    }
}
