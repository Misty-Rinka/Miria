package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.VoiceConversationPhase
import io.github.mistyrinka.miria.core.model.VoiceSettings
import io.github.mistyrinka.miria.core.model.VoiceSttEngine
import io.github.mistyrinka.miria.core.model.VoiceTtsEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

object VoiceEngineSelector {
    fun resolveStt(settings: VoiceSettings, hasCloudProvider: Boolean): VoiceSttEngine {
        if (settings.onDeviceOnlyPrivacy) return VoiceSttEngine.ON_DEVICE
        return if (settings.sttEngine == VoiceSttEngine.CLOUD_OPENAI && hasCloudProvider) {
            VoiceSttEngine.CLOUD_OPENAI
        } else {
            VoiceSttEngine.ON_DEVICE
        }
    }

    fun resolveTts(settings: VoiceSettings, hasCloudProvider: Boolean): VoiceTtsEngine {
        if (settings.onDeviceOnlyPrivacy) return VoiceTtsEngine.ANDROID_TTS
        return if (settings.ttsEngine == VoiceTtsEngine.CLOUD_OPENAI && hasCloudProvider) {
            VoiceTtsEngine.CLOUD_OPENAI
        } else {
            VoiceTtsEngine.ANDROID_TTS
        }
    }
}

class VoiceConversationStateMachine(
    initialPhase: VoiceConversationPhase = VoiceConversationPhase.IDLE
) {
    var phase: VoiceConversationPhase = initialPhase
        private set
    var interruptedSpeakCount: Int = 0
        private set

    fun startSession() {
        phase = VoiceConversationPhase.LISTENING
    }

    fun onTranscriptFinalized(text: String): Boolean {
        if (text.isBlank()) return false
        phase = VoiceConversationPhase.THINKING
        return true
    }

    fun onConfirmationRequired() {
        phase = VoiceConversationPhase.AWAITING_CONFIRMATION
    }

    fun onAssistantReplyReady() {
        phase = VoiceConversationPhase.SPEAKING
    }

    fun onSpeakingFinished() {
        if (phase == VoiceConversationPhase.SPEAKING) {
            phase = VoiceConversationPhase.LISTENING
        }
    }

    /** Barge-in: immediately interrupts speaking and returns to listening. */
    fun onUserBargeIn(): Boolean {
        if (phase != VoiceConversationPhase.SPEAKING && phase != VoiceConversationPhase.THINKING) return false
        if (phase == VoiceConversationPhase.SPEAKING) interruptedSpeakCount++
        phase = VoiceConversationPhase.LISTENING
        return true
    }

    fun endSession() {
        phase = VoiceConversationPhase.IDLE
    }
}

class CloudVoiceClient(
    private val client: OkHttpClient = defaultOkHttpClient()
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** OpenAI-compatible POST /audio/transcriptions (Whisper-style multipart). */
    suspend fun transcribeAudio(
        baseUrl: String,
        apiKey: String,
        audioBytes: ByteArray,
        filename: String = "voice.wav",
        language: String = "zh",
        model: String = "whisper-1"
    ): String = withContext(Dispatchers.IO) {
        val url = baseUrl.trimEnd('/') + "/audio/transcriptions"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("model", model)
            .apply {
                if (language.isNotBlank()) addFormDataPart("language", language.substringBefore('-'))
            }
            .addFormDataPart("file", filename, audioBytes.toRequestBody("audio/wav".toMediaType()))
            .build()
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .post(body)
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Cloud STT HTTP ${resp.code}")
            val raw = resp.body?.string().orEmpty()
            runCatching { json.parseToJsonElement(raw).jsonObject["text"]?.jsonPrimitive?.contentOrNull }.getOrNull()
                ?: raw.trim()
        }
    }

    /** OpenAI-compatible POST /audio/speech returning MP3 audio bytes. */
    suspend fun synthesizeSpeech(
        baseUrl: String,
        apiKey: String,
        text: String,
        voice: String = "alloy",
        speed: Float = 1.0f,
        model: String = "tts-1"
    ): ByteArray = withContext(Dispatchers.IO) {
        val url = baseUrl.trimEnd('/') + "/audio/speech"
        val payload = buildJsonObject {
            put("model", model)
            put("input", text)
            put("voice", voice)
            put("speed", speed.coerceIn(0.5f, 2.0f).toDouble())
            put("response_format", "mp3")
        }.toString()
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Cloud TTS HTTP ${resp.code}")
            resp.body?.bytes() ?: ByteArray(0)
        }
    }
}
