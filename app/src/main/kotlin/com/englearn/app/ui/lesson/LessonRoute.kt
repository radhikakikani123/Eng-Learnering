package com.englearn.app.ui.lesson

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.englearn.app.content.loadDay
import com.englearn.app.speech.AndroidListener
import com.englearn.app.speech.AndroidSpeaker
import com.englearn.app.speech.VoiceStatus
import com.englearn.shared.Heard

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

    val listener = remember { AndroidListener(context.applicationContext) }
    var micBlocked by remember { mutableStateOf(false) }
    fun stopListening() {
        listener.cancel()
        lesson.stoppedListening()
    }

    fun startListening() {
        // So the phone does not hear its own voice.
        speaker.stop()
        val position = lesson.listening() ?: return
        listener.listen { heard ->
            if (heard == Heard.Unavailable) micBlocked = true
            lesson.heard(position, heard)
        }
    }

    val askForMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startListening() else micBlocked = true
    }
    LifecycleResumeEffect(listener) {
        // The learner may have allowed the microphone in Settings meanwhile.
        if (hasMicPermission(context)) micBlocked = false
        onPauseOrDispose { stopListening() }
    }
    val answered = (lesson.state as? LessonState.Playing)?.run?.answered
    LaunchedEffect(answered) { if (answered != null) listener.cancel() }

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
                mic = Mic(
                    available = listener.isAvailable && !micBlocked,
                    start = {
                        if (hasMicPermission(context)) startListening()
                        else askForMic.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    stop = ::stopListening,
                ),
                onExit = onExit,
                onContinue = onContinue,
            )
        }
    }
}

private fun hasMicPermission(context: Context) =
    context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

private fun openVoiceSettings(context: Context) {
    try {
        context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}
