package com.reyzie.hymns.ui.voice

/** What the button should do after the recognizer reports an error. */
sealed interface VoiceErrorOutcome {
    /** Nothing useful was heard: go back to idle without a message. */
    data object Quiet : VoiceErrorOutcome

    /** The microphone permission was taken away while listening. */
    data object PermissionDenied : VoiceErrorOutcome

    /** Something the person should know about. */
    data class Message(val text: String) : VoiceErrorOutcome
}

/**
 * Maps `SpeechRecognizer.ERROR_*` codes to what the person sees. The codes are copied as plain
 * numbers because some only exist on newer Android versions than this app supports.
 */
object VoiceSearchErrors {
    const val ERROR_NETWORK_TIMEOUT = 1
    const val ERROR_NETWORK = 2
    const val ERROR_AUDIO = 3
    const val ERROR_SERVER = 4
    const val ERROR_CLIENT = 5
    const val ERROR_SPEECH_TIMEOUT = 6
    const val ERROR_NO_MATCH = 7
    const val ERROR_RECOGNIZER_BUSY = 8
    const val ERROR_INSUFFICIENT_PERMISSIONS = 9
    const val ERROR_TOO_MANY_REQUESTS = 10
    const val ERROR_SERVER_DISCONNECTED = 11
    const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
    const val ERROR_LANGUAGE_UNAVAILABLE = 13
    const val ERROR_CANNOT_CHECK_SUPPORT = 14

    const val UNAVAILABLE_MESSAGE =
        "Voice search isn't available on this phone. Install or update the Google app to search by voice."
    const val START_FAILED_MESSAGE = "The microphone couldn't start. Please try again."

    private const val NETWORK_MESSAGE =
        "Voice search needs an internet connection. Check your connection and try again."
    private const val BUSY_MESSAGE = "Voice search is busy. Please try again in a moment."
    private const val AUDIO_MESSAGE = "The microphone couldn't be used. Please try again."
    private const val GENERIC_MESSAGE = "Voice search stopped unexpectedly. Please try again."

    fun outcomeFor(errorCode: Int, language: VoiceSearchLanguage): VoiceErrorOutcome = when (errorCode) {
        ERROR_NO_MATCH, ERROR_SPEECH_TIMEOUT, ERROR_CLIENT -> VoiceErrorOutcome.Quiet
        ERROR_INSUFFICIENT_PERMISSIONS -> VoiceErrorOutcome.PermissionDenied
        ERROR_NETWORK, ERROR_NETWORK_TIMEOUT, ERROR_SERVER, ERROR_SERVER_DISCONNECTED ->
            VoiceErrorOutcome.Message(NETWORK_MESSAGE)
        ERROR_RECOGNIZER_BUSY, ERROR_TOO_MANY_REQUESTS -> VoiceErrorOutcome.Message(BUSY_MESSAGE)
        ERROR_AUDIO -> VoiceErrorOutcome.Message(AUDIO_MESSAGE)
        ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE, ERROR_CANNOT_CHECK_SUPPORT ->
            VoiceErrorOutcome.Message(languageMessage(language))
        else -> VoiceErrorOutcome.Message(GENERIC_MESSAGE)
    }

    private fun languageMessage(language: VoiceSearchLanguage): String =
        "Voice search in ${language.displayName} isn't ready on this phone yet. " +
            "Tap ${language.shortLabel} to switch to ${language.next.displayName}, " +
            "or add ${language.displayName} in the Google app's voice settings."
}
