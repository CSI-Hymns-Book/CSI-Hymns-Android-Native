package com.reyzie.hymns.ui.voice

/**
 * The language someone speaks a search in. Google's recognizer understands Kannada directly,
 * so Kannada speech comes back in Kannada script.
 */
enum class VoiceSearchLanguage(
    /** BCP 47 tag handed to the recognizer. */
    val localeTag: String,
    /** Fits beside the mic in a search bar. */
    val shortLabel: String,
    /** Shown to screen readers and in messages. */
    val displayName: String,
    /** What is saved in preferences; never change once shipped. */
    val storageValue: String,
) {
    KANNADA(localeTag = "kn-IN", shortLabel = "ಕ", displayName = "ಕನ್ನಡ", storageValue = "kannada"),
    ENGLISH(localeTag = "en-IN", shortLabel = "EN", displayName = "English", storageValue = "english");

    val next: VoiceSearchLanguage
        get() = if (this == KANNADA) ENGLISH else KANNADA

    companion object {
        val DEFAULT = KANNADA

        /** Reads a saved choice; anything unknown or missing falls back to Kannada. */
        fun fromStorage(raw: String?): VoiceSearchLanguage =
            entries.firstOrNull { it.storageValue == raw } ?: DEFAULT
    }
}
