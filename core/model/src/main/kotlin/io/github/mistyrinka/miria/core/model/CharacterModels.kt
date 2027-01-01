package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
data class CharacterVoiceHints(
    val preferredVoice: String = "nova",
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f
)

@Serializable
data class CharacterAvatarAssets(
    val body: String = "assets/body.png",
    val eyes: String = "assets/eyes.png",
    val mouth: String = "assets/mouth.png",
    val rive: String? = null
)

@Serializable
data class CharacterAccentColors(
    val primary: String = "#6F89C8",
    val surfaceTint: String = "#EBF0FC",
    val darkPrimary: String = "#9AB2EB"
)

@Serializable
data class CharacterManifest(
    val id: String,
    val name: Map<String, String>,
    val author: String,
    val license: String,
    val version: String = "1.0.0",
    val minAppVersion: String = "0.11.0",
    val description: Map<String, String>,
    val tags: List<String> = emptyList(),
    val isExample: Boolean = false,
    val personaSnippet: String,
    val greeting: Map<String, String>,
    val voiceHints: CharacterVoiceHints = CharacterVoiceHints(),
    val previewImage: String = "preview.png",
    val avatarAssets: CharacterAvatarAssets = CharacterAvatarAssets(),
    val accentColors: CharacterAccentColors = CharacterAccentColors()
) {
    fun localizedName(langTag: String): String =
        name[langTag] ?: name[langTag.substringBefore("-")] ?: name["zh-TW"] ?: name["en"] ?: id

    fun localizedDescription(langTag: String): String =
        description[langTag] ?: description[langTag.substringBefore("-")] ?: description["zh-TW"] ?: description["en"].orEmpty()

    fun localizedGreeting(langTag: String): String =
        greeting[langTag] ?: greeting[langTag.substringBefore("-")] ?: greeting["zh-TW"] ?: greeting["en"].orEmpty()
}

@Serializable
data class CharacterIndexEntry(
    val id: String,
    val name: Map<String, String>,
    val author: String,
    val license: String,
    val version: String,
    val minAppVersion: String = "0.11.0",
    val description: Map<String, String>,
    val tags: List<String> = emptyList(),
    val isExample: Boolean = false,
    val isDefault: Boolean = false,
    val manifestPath: String = "characters/$id/manifest.json",
    val previewPath: String = "characters/$id/preview.png",
    val sha256: String = "",
    val packSizeBytes: Long = 0L
) {
    fun localizedName(langTag: String): String =
        name[langTag] ?: name[langTag.substringBefore("-")] ?: name["zh-TW"] ?: name["en"] ?: id

    fun localizedDescription(langTag: String): String =
        description[langTag] ?: description[langTag.substringBefore("-")] ?: description["zh-TW"] ?: description["en"].orEmpty()
}

@Serializable
data class CharacterIndex(
    val schemaVersion: Int = 1,
    val repository: String = "Misty-Rinka/miria-characters",
    val characters: List<CharacterIndexEntry> = emptyList()
)

@Serializable
data class InstalledCharacter(
    val manifest: CharacterManifest,
    val localDirPath: String? = null,
    val installedAtMs: Long = 0L,
    val isDefault: Boolean = false,
    val isLocalCustom: Boolean = false,
    val sha256: String = ""
)

fun defaultMiriaManifest(): CharacterManifest = CharacterManifest(
    id = "miria",
    name = mapOf("en" to "Miria", "zh-TW" to "Miria", "zh-CN" to "Miria", "ko" to "미리아 (Miria)"),
    author = "Misty-Rinka",
    license = "GPL-3.0",
    version = "1.0.0",
    minAppVersion = "0.11.0",
    description = mapOf(
        "en" to "The default Miria personal AI companion — calm, thoughtful, and attentive.",
        "zh-TW" to "Miria 預設角色 — 溫和、細心、條理分明的個人 AI 夥伴。",
        "zh-CN" to "Miria 默认角色 — 温和、细心、条理分明的个人 AI 伙伴。",
        "ko" to "기본 Miria 개인 AI 파트너 — 차분하고 세심하며 명료하게 도와줍니다."
    ),
    tags = listOf("default", "calm", "assistant"),
    isExample = false,
    personaSnippet = "Speak in a calm, warm, concise, and helpful tone as Miria, a thoughtful personal companion.",
    greeting = mapOf(
        "en" to "Hello! I'm Miria. What would you like to work on today?",
        "zh-TW" to "你好！我是 Miria，今天有什麼需要我幫忙的嗎？",
        "zh-CN" to "你好！我是 Miria，今天有什么需要我帮忙的吗？",
        "ko" to "안녕하세요! Miria입니다. 오늘 무엇을 도와드릴까요?"
    ),
    accentColors = CharacterAccentColors(primary = "#6F89C8", surfaceTint = "#EBF0FC", darkPrimary = "#9AB2EB")
)

fun defaultMiriaInstalled(): InstalledCharacter = InstalledCharacter(
    manifest = defaultMiriaManifest(),
    isDefault = true,
    isLocalCustom = false
)
