package io.github.mistyrinka.miria.voice

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import io.github.mistyrinka.miria.core.llm.CloudVoiceClient
import io.github.mistyrinka.miria.core.llm.VoiceEngineSelector
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.VoiceSettings
import io.github.mistyrinka.miria.core.model.VoiceTtsEngine
import io.github.mistyrinka.miria.data.UsageRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID

class MiriaVoiceController(
    private val context: Context,
    private val usageRepo: UsageRepository,
    private val cloudClient: CloudVoiceClient = CloudVoiceClient()
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
            }
        }
    }

    fun startListening(
        settings: VoiceSettings,
        onPartial: (String) -> Unit,
        onRms: (Float) -> Unit,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        mainHandler.post {
            stopListeningInternal()
            val recognizer = createBestSpeechRecognizer()
            if (recognizer == null) {
                onError("Speech recognition is not available on this device.")
                return@post
            }
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    val norm = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    onRms(norm)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    stopListeningInternal()
                    onError("Speech error code $error")
                }
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    stopListeningInternal()
                    if (text.isNotBlank()) onResult(text)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) onPartial(partial)
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, settings.languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                if (settings.onDeviceOnlyPrivacy) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }
            runCatching { recognizer.startListening(intent) }.onFailure { onError(it.message ?: "Failed to start STT") }
        }
    }

    private fun createBestSpeechRecognizer(): SpeechRecognizer? {
        if (Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            return runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }.getOrNull()
        }
        return if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else null
    }

    fun stopListening() {
        mainHandler.post { stopListeningInternal() }
    }

    private fun stopListeningInternal() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun speak(
        text: String,
        settings: VoiceSettings,
        activeProvider: ProviderConfig?,
        apiKey: String?,
        scope: CoroutineScope,
        onAmplitude: (Float) -> Unit = {},
        onFinished: () -> Unit = {}
    ) {
        if (text.isBlank()) return
        stopSpeaking()
        val resolved = VoiceEngineSelector.resolveTts(settings, activeProvider != null && !apiKey.isNullOrBlank())
        if (resolved == VoiceTtsEngine.CLOUD_OPENAI && activeProvider != null && !apiKey.isNullOrBlank()) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val bytes = cloudClient.synthesizeSpeech(
                        baseUrl = activeProvider.baseUrl,
                        apiKey = apiKey,
                        text = text,
                        voice = settings.cloudTtsVoice,
                        speed = settings.speechRate
                    )
                    // Track cloud TTS usage in UsageRepository
                    val estTokens = (text.length / 2).coerceAtLeast(10)
                    usageRepo.record(
                        providerId = activeProvider.id,
                        providerName = activeProvider.displayName,
                        model = "voice-tts/tts-1",
                        promptTokens = estTokens,
                        completionTokens = 0,
                        totalTokens = estTokens,
                        estimated = true
                    )
                    val tmp = File(context.cacheDir, "miria_tts_${UUID.randomUUID()}.mp3")
                    tmp.writeBytes(bytes)
                    mainHandler.post {
                        runCatching {
                            onAmplitude(0.7f)
                            mediaPlayer = MediaPlayer().apply {
                                setDataSource(tmp.absolutePath)
                                setOnCompletionListener {
                                    onAmplitude(0f)
                                    tmp.delete()
                                    onFinished()
                                }
                                prepare()
                                start()
                            }
                        }.onFailure {
                            tmp.delete()
                            onFinished()
                        }
                    }
                }.onFailure {
                    speakOnDevice(text, settings, onAmplitude, onFinished)
                }
            }
        } else {
            speakOnDevice(text, settings, onAmplitude, onFinished)
        }
    }

    private fun speakOnDevice(
        text: String,
        settings: VoiceSettings,
        onAmplitude: (Float) -> Unit,
        onFinished: () -> Unit
    ) {
        mainHandler.post {
            val engine = tts
            if (engine == null || !ttsReady) {
                onFinished()
                return@post
            }
            engine.language = Locale.forLanguageTag(settings.languageTag)
            engine.setSpeechRate(settings.speechRate.coerceIn(0.6f, 1.8f))
            if (settings.androidVoiceName.isNotBlank()) {
                engine.voices?.firstOrNull { it.name == settings.androidVoiceName }?.let { engine.voice = it }
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) { mainHandler.post { onAmplitude(0.65f) } }
                override fun onDone(utteranceId: String?) { mainHandler.post { onAmplitude(0f); onFinished() } }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { mainHandler.post { onAmplitude(0f); onFinished() } }
            })
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            runCatching { tts?.stop() }
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
