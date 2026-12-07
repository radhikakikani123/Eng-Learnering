package com.englearn.app

import androidx.test.platform.app.InstrumentationRegistry
import com.englearn.app.speech.AndroidListener
import com.englearn.app.speech.AndroidSpeaker
import com.englearn.app.speech.VoiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceTest {
    /** Checks the engine starts with US English. It does not check how it sounds. */
    @Test
    fun thePhoneHasAnEnglishVoice() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var speaker: AndroidSpeaker
        instrumentation.runOnMainSync { speaker = AndroidSpeaker(instrumentation.targetContext) }
        val deadline = System.currentTimeMillis() + 10_000
        while (speaker.status == VoiceStatus.STARTING && System.currentTimeMillis() < deadline) Thread.sleep(100)
        val status = speaker.status
        instrumentation.runOnMainSync { speaker.shutdown() }
        assertEquals(VoiceStatus.READY, status)
    }

    /** Only that a recognizer is installed. How well it hears needs a person. */
    @Test
    fun thePhoneHasASpeechRecognizer() {
        assertTrue(AndroidListener(InstrumentationRegistry.getInstrumentation().targetContext).isAvailable)
    }
}
