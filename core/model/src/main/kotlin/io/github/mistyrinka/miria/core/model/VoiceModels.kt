package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class VoiceSttEngine {
    ON_DEVICE,
    CLOUD_OPENAI
}

@Serializable
enum class VoiceTtsEngine {
    ANDROID_TTS,
    CLOUD_OPENAI
}

@Serializable
data class VoiceSettings(
    val sttEngine: VoiceSttEngine = VoiceSttEngine.ON_DEVICE,
    val ttsEngine: VoiceTtsEngine = VoiceTtsEngine.ANDROID_TTS,
    val languageTag: String = "zh-TW",
    val androidVoiceName: String = "",
    val cloudTtsVoice: String = "alloy",
    val speechRate: Float = 1.0f,
    val autoReadReplies: Boolean = false,
    val onDeviceOnlyPrivacy: Boolean = true
)

@Serializable
enum class VoiceConversationPhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    AWAITING_CONFIRMATION
}

data class VoiceRecorderUiState(
    val isRecording: Boolean = false,
    val partialTranscript: String = "",
    val amplitude: Float = 0f,
    val cancelHintActive: Boolean = false
)
