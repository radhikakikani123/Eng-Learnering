package com.englearn.app.ui.lesson

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.englearn.app.speech.AndroidSpeaker
import com.englearn.app.speech.VoiceStatus

/** The phone's voice for one screen. */
@Composable
fun rememberPhoneSpeaker(): AndroidSpeaker {
    val context = LocalContext.current
    val speaker = remember { AndroidSpeaker(context.applicationContext) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    LifecycleResumeEffect(speaker) {
        speaker.retryIfUnavailable()
        onPauseOrDispose { speaker.stop() }
    }
    return speaker
}

fun AndroidSpeaker.asAudio(context: Context) = Audio(
    voiceMissing = status == VoiceStatus.UNAVAILABLE,
    play = ::speak,
    installVoice = { openVoiceSettings(context) },
)

/** Reports how long the screen was in front. Shown to the learner, never enforced. */
@Composable
fun CountTime(onSeconds: (Long) -> Unit) {
    LifecycleResumeEffect(Unit) {
        val start = SystemClock.elapsedRealtime()
        onPauseOrDispose { onSeconds((SystemClock.elapsedRealtime() - start) / 1000) }
    }
}

private fun openVoiceSettings(context: Context) {
    try {
        context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}
