package com.reyzie.hymns.ui.voice

/** When listening ends by itself. */
object VoiceStopTiming {
    /** How long to wait for the first word before giving up. */
    const val NO_SPEECH_TIMEOUT_MS = 5_000L

    /** How long a pause after new words ends the search. */
    const val SILENCE_TIMEOUT_MS = 1_600L

    /**
     * The delay to (re)start the stop timer with after the recognizer hands back [heard],
     * or `null` to leave the running timer alone because nothing new was said.
     */
    fun delayAfter(previous: String, heard: String?): Long? {
        val text = heard?.trim().orEmpty()
        if (text.isEmpty() || text == previous.trim()) return null
        return SILENCE_TIMEOUT_MS
    }
}
