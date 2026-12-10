package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.local.AppLanguage
import com.example.data.local.VoicePersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data class Listening(val partialText: String = "") : VoiceUiState
    data object Processing : VoiceUiState
    data class Speaking(val text: String) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
}

class IcomVoiceManager(context: Context) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _voiceState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (_voiceState.value is VoiceUiState.Speaking) {
                        _voiceState.value = VoiceUiState.Idle
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (_voiceState.value is VoiceUiState.Speaking) {
                        _voiceState.value = VoiceUiState.Idle
                    }
                }
            })
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startListening(
        language: AppLanguage,
        onFinalResult: (String) -> Unit
    ) {
        if (!isSpeechRecognitionAvailable()) {
            _voiceState.value = VoiceUiState.Error("Speech recognition service is unavailable on this device.")
            return
        }
        stopSpeaking()
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext)

        val localeTag = when (language) {
            AppLanguage.ARABIC -> "ar-DZ"
            AppLanguage.FRENCH -> "fr-FR"
            AppLanguage.ENGLISH -> "en-US"
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _voiceState.value = VoiceUiState.Listening()
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (_voiceState.value is VoiceUiState.Listening) {
                    _voiceState.value = VoiceUiState.Processing
                }
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "No speech detected. Tap the microphone to try again."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Microphone permission is required for voice input."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network error during speech recognition."
                    else -> "Voice input error ($error)."
                }
                _voiceState.value = VoiceUiState.Error(msg)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull().orEmpty().trim()
                if (text.isBlank()) {
                    _voiceState.value = VoiceUiState.Idle
                } else {
                    _voiceState.value = VoiceUiState.Processing
                    onFinalResult(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    _voiceState.value = VoiceUiState.Listening(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        _voiceState.value = VoiceUiState.Listening()
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        if (_voiceState.value is VoiceUiState.Listening) {
            _voiceState.value = VoiceUiState.Idle
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        persona: VoicePersona,
        speed: Float
    ) {
        if (_isMuted.value || !ttsReady || text.isBlank()) {
            _voiceState.value = VoiceUiState.Idle
            return
        }
        val cleanText = text
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace(Regex("[*_#>`~]"), "")
            .trim()
        val locale = when (language) {
            AppLanguage.ARABIC -> Locale.forLanguageTag("ar")
            AppLanguage.FRENCH -> Locale.FRENCH
            AppLanguage.ENGLISH -> Locale.US
        }
        tts?.language = locale
        tts?.setPitch(persona.pitch)
        tts?.setSpeechRate((speed * persona.rateMultiplier).coerceIn(0.5f, 2.0f))

        _voiceState.value = VoiceUiState.Speaking(cleanText)
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun setProcessing() {
        _voiceState.value = VoiceUiState.Processing
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        if (next) stopSpeaking()
    }

    fun stopSpeaking() {
        tts?.stop()
        if (_voiceState.value is VoiceUiState.Speaking) {
            _voiceState.value = VoiceUiState.Idle
        }
    }

    fun resetToIdle() {
        stopListening()
        stopSpeaking()
        _voiceState.value = VoiceUiState.Idle
    }

    fun release() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
