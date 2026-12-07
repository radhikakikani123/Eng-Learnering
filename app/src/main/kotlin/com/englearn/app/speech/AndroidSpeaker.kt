package com.englearn.app.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.englearn.shared.Speaker
import java.util.Locale

enum class VoiceStatus { STARTING, READY, UNAVAILABLE }

/** [Speaker] on the phone's own text-to-speech, one accent (US English). */
class AndroidSpeaker(private val context: Context) : Speaker {
    var status by mutableStateOf(VoiceStatus.STARTING)
        private set

    // Engine callbacks can come on other threads, or before the constructor returns.
    private val main = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var initialised = false
    private var pending: Pair<String, Boolean>? = null

    init {
        start()
    }

    private fun start() {
        status = VoiceStatus.STARTING
        initialised = false
        engine = TextToSpeech(context) { result -> main.post { onReady(result) } }
    }

    private fun onReady(result: Int) {
        val tts = engine ?: return
        if (result != TextToSpeech.SUCCESS || tts.setLanguage(Locale.US) < TextToSpeech.LANG_AVAILABLE) {
            status = VoiceStatus.UNAVAILABLE
            return
        }
        tts.setOnUtteranceProgressListener(listener)
        initialised = true
        status = VoiceStatus.READY
        pending?.let { (text, slow) -> speak(text, slow) }
        pending = null
    }

    /** Text asked for while the engine is starting is spoken once it is ready. */
    override fun speak(text: String, slow: Boolean) {
        if (!initialised) {
            pending = text to slow
            return
        }
        engine?.setSpeechRate(if (slow) SLOW_RATE else 1f)
        if (engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, text) != TextToSpeech.SUCCESS) {
            status = VoiceStatus.UNAVAILABLE
        }
    }

    /** For when the learner comes back after installing a voice. */
    fun retryIfUnavailable() {
        if (status != VoiceStatus.UNAVAILABLE) return
        shutdown()
        start()
    }

    fun stop() {
        pending = null
        engine?.stop()
    }

    fun shutdown() {
        main.removeCallbacksAndMessages(null)
        engine?.shutdown()
        engine = null
        initialised = false
    }

    private companion object {
        const val SLOW_RATE = 0.6f
    }

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            main.post { status = VoiceStatus.READY }
        }

        override fun onDone(utteranceId: String?) = Unit

        @Deprecated("Required by the platform class")
        override fun onError(utteranceId: String?) {
            main.post { status = VoiceStatus.UNAVAILABLE }
        }

        // A voice that needs the network fails here when offline.
        override fun onError(utteranceId: String?, errorCode: Int) {
            main.post { status = VoiceStatus.UNAVAILABLE }
        }
    }
}
