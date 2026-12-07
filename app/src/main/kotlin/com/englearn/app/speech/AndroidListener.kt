package com.englearn.app.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.englearn.shared.Heard
import com.englearn.shared.Listener

/**
 * [Listener] on the phone's own speech recognizer. Depending on the phone, the
 * recognizer may send the audio to its maker's servers. Main thread only.
 */
class AndroidListener(private val context: Context) : Listener {
    private var recognizer: SpeechRecognizer? = null

    val isAvailable get() = SpeechRecognizer.isRecognitionAvailable(context)

    override fun listen(onResult: (Heard) -> Unit) {
        cancel()
        val current = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = current

        fun finish(heard: Heard) {
            // A cancelled recognizer may still report. That is ignored.
            if (recognizer !== current) return
            cancel()
            onResult(heard)
        }

        current.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val guesses = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                finish(if (guesses.isEmpty()) Heard.Silence else Heard.Words(guesses))
            }

            override fun onError(error: Int) = finish(problem(error))

            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        current.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5),
        )
    }

    override fun cancel() {
        val current = recognizer ?: return
        recognizer = null
        current.cancel()
        current.destroy()
    }

    // Some codes are newer than minSdk. They are plain numbers, so older phones never send them.
    @Suppress("InlinedApi")
    private fun problem(error: Int): Heard = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> Heard.Silence
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
        SpeechRecognizer.ERROR_SERVER, SpeechRecognizer.ERROR_SERVER_DISCONNECTED,
        -> Heard.NoConnection
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
        -> Heard.Unavailable
        else -> Heard.Failed
    }
}
