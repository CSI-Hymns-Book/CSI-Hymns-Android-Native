package com.reyzie.hymns.ui.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What the voice button shows. */
sealed interface VoiceSearchState {
    data object Idle : VoiceSearchState
    data object Listening : VoiceSearchState
    data object PermissionDenied : VoiceSearchState
    data class Unavailable(val message: String) : VoiceSearchState
}

/**
 * Listens through the microphone with Android's speech recognizer and hands back what is said
 * while it is being said, so a search can update word by word. Stops by itself shortly after the
 * speaker goes quiet. Every call must be made on the main thread; the recognizer calls back there.
 */
class VoiceSearchController(context: Context) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val stopRunnable = Runnable { stop() }

    private var recognizer: SpeechRecognizer? = null
    private var onText: ((String) -> Unit)? = null
    private var language: VoiceSearchLanguage = VoiceSearchLanguage.DEFAULT
    private var lastHeard = ""

    var state: VoiceSearchState by mutableStateOf(VoiceSearchState.Idle)
        private set

    val isListening: Boolean get() = state == VoiceSearchState.Listening

    /**
     * Starts listening in [language], calling [onText] with the words heard so far each time they
     * change. The caller must already hold the RECORD_AUDIO permission.
     */
    fun start(language: VoiceSearchLanguage, onText: (String) -> Unit) {
        if (isListening) return
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            state = VoiceSearchState.Unavailable(VoiceSearchErrors.UNAVAILABLE_MESSAGE)
            return
        }
        try {
            val created = SpeechRecognizer.createSpeechRecognizer(appContext)
            created.setRecognitionListener(listener)
            recognizer = created
            this.onText = onText
            this.language = language
            lastHeard = ""
            state = VoiceSearchState.Listening
            created.startListening(recognizerIntent(language))
            scheduleStop(VoiceStopTiming.NO_SPEECH_TIMEOUT_MS)
        } catch (e: RuntimeException) {
            Log.e(TAG, "Could not start listening", e)
            tearDown()
            state = VoiceSearchState.Unavailable(VoiceSearchErrors.START_FAILED_MESSAGE)
        }
    }

    /** Stops listening, keeping whatever text was already handed back. */
    fun stop() {
        if (!isListening) return
        tearDown()
        state = VoiceSearchState.Idle
    }

    /** Clears a denied or unavailable state once it has been shown. */
    fun acknowledgeProblem() {
        if (!isListening) state = VoiceSearchState.Idle
    }

    /** Records that the microphone permission was refused, so the button can explain. */
    fun reportPermissionDenied() {
        tearDown()
        state = VoiceSearchState.PermissionDenied
    }

    /** Stops and frees the recognizer. Call when the screen goes away. */
    fun release() {
        tearDown()
        state = VoiceSearchState.Idle
    }

    private fun handleHeard(text: String?, isFinal: Boolean) {
        if (!isListening) return
        val delay = VoiceStopTiming.delayAfter(lastHeard, text)
        if (delay != null && text != null) {
            lastHeard = text.trim()
            onText?.invoke(lastHeard)
            scheduleStop(delay)
        }
        if (isFinal) stop()
    }

    private fun handleError(errorCode: Int) {
        if (!isListening) return
        val outcome = VoiceSearchErrors.outcomeFor(errorCode, language)
        if (outcome !is VoiceErrorOutcome.Quiet) Log.w(TAG, "Recognizer error $errorCode")
        tearDown()
        state = when (outcome) {
            VoiceErrorOutcome.Quiet -> VoiceSearchState.Idle
            VoiceErrorOutcome.PermissionDenied -> VoiceSearchState.PermissionDenied
            is VoiceErrorOutcome.Message -> VoiceSearchState.Unavailable(outcome.text)
        }
    }

    private fun scheduleStop(delayMs: Long) {
        handler.removeCallbacks(stopRunnable)
        handler.postDelayed(stopRunnable, delayMs)
    }

    private fun tearDown() {
        handler.removeCallbacks(stopRunnable)
        recognizer?.let {
            it.setRecognitionListener(null)
            it.cancel()
            it.destroy()
        }
        recognizer = null
        onText = null
    }

    private fun recognizerIntent(language: VoiceSearchLanguage): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_RESULTS)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
        }

    private val listener = object : RecognitionListener {
        override fun onPartialResults(partialResults: Bundle?) =
            handleHeard(partialResults.bestMatch(), isFinal = false)

        override fun onResults(results: Bundle?) = handleHeard(results.bestMatch(), isFinal = true)

        override fun onError(error: Int) = handleError(error)

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun Bundle?.bestMatch(): String? =
        this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()

    private companion object {
        const val TAG = "VoiceSearch"
        const val MAX_RESULTS = 3
    }
}
