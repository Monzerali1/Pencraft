package com.example.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import java.util.Locale

class SpeechHelper(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.US)
                isReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            } else {
                Log.w("SpeechHelper", "TextToSpeech initialization status: $status")
            }
        }
    }

    fun speak(text: String, slow: Boolean = false) {
        if (!isReady) return
        tts?.setSpeechRate(if (slow) 0.65f else 1.0f)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pencraft_tts_${System.currentTimeMillis()}")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

@Composable
fun rememberSpeechHelper(context: Context): SpeechHelper {
    val helper = remember(context.applicationContext) { SpeechHelper(context) }
    DisposableEffect(helper) {
        onDispose { helper.shutdown() }
    }
    return helper
}
