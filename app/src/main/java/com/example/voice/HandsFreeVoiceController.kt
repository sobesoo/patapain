package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

enum class VoiceCommand {
    NEXT_STEP,
    TIME_LEFT,
    REPEAT,
    PAUSE,
    RESUME
}

class HandsFreeVoiceController(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.FRANCE)
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                if (!ttsReady) {
                    tts?.setLanguage(Locale.getDefault())
                    ttsReady = true
                }
            }
        }
    }

    fun speak(text: String) {
        if (!ttsReady) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "painlab_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun startListening(
        onCommand: (VoiceCommand) -> Unit,
        onError: (String) -> Unit,
        onListeningEnded: () -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Reconnaissance vocale indisponible sur cet appareil.")
            onListeningEnded()
            return
        }

        speechRecognizer?.destroy()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                onError("Commande non reconnue — dites « suivant », « temps » ou « répète ».")
                onListeningEnded()
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val joined = matches.joinToString(" ").lowercase(Locale.FRANCE)
                val matched = when {
                    joined.contains("suivant") || joined.contains("valide") || joined.contains("terminé") -> VoiceCommand.NEXT_STEP
                    joined.contains("temps") || joined.contains("combien") || joined.contains("reste") -> VoiceCommand.TIME_LEFT
                    joined.contains("répète") || joined.contains("relis") || joined.contains("quoi") -> VoiceCommand.REPEAT
                    joined.contains("pause") || joined.contains("stop") -> VoiceCommand.PAUSE
                    joined.contains("reprend") || joined.contains("lance") || joined.contains("démarre") -> VoiceCommand.RESUME
                    else -> null
                }
                if (matched != null) {
                    onCommand(matched)
                } else {
                    onError("Non compris : « ${matches.firstOrNull().orEmpty()} »")
                }
                onListeningEnded()
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        recognizer.startListening(intent)
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}
