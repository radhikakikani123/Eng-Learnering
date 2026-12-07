package com.englearn.app.ui.lesson

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.englearn.app.content.loadDay
import com.englearn.app.speech.AndroidSpeaker
import com.englearn.app.speech.VoiceStatus

/** Connects the lesson to the bundled content and the phone's voice. */
@Composable
fun LessonRoute(day: Int, lessonIndex: Int, onExit: () -> Unit, onContinue: () -> Unit) {
    val context = LocalContext.current
    val assets = context.applicationContext.assets
    val lesson = viewModel { LessonViewModel(lessonIndex) { assets.loadDay(day) } }

    val speaker = remember { AndroidSpeaker(context.applicationContext) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    LifecycleResumeEffect(speaker) {
        speaker.retryIfUnavailable()
        onPauseOrDispose { speaker.stop() }
    }

    Scaffold { insets ->
        // imePadding keeps the Check button above the keyboard.
        Box(Modifier.padding(insets).consumeWindowInsets(insets).imePadding()) {
            LessonContent(
                viewModel = lesson,
                audio = Audio(
                    voiceMissing = speaker.status == VoiceStatus.UNAVAILABLE,
                    play = speaker::speak,
                    installVoice = { openVoiceSettings(context) },
                ),
                onExit = onExit,
                onContinue = onContinue,
            )
        }
    }
}

private fun openVoiceSettings(context: Context) {
    try {
        context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}
