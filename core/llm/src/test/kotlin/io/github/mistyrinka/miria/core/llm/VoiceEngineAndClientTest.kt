package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.VoiceConversationPhase
import io.github.mistyrinka.miria.core.model.VoiceSettings
import io.github.mistyrinka.miria.core.model.VoiceSttEngine
import io.github.mistyrinka.miria.core.model.VoiceTtsEngine
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VoiceEngineAndClientTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun onDeviceOnlyPrivacyOverridesCloudSelection() {
        val privateCloud = VoiceSettings(
            sttEngine = VoiceSttEngine.CLOUD_OPENAI,
            ttsEngine = VoiceTtsEngine.CLOUD_OPENAI,
            onDeviceOnlyPrivacy = true
        )
        assertEquals(VoiceSttEngine.ON_DEVICE, VoiceEngineSelector.resolveStt(privateCloud, hasCloudProvider = true))
        assertEquals(VoiceTtsEngine.ANDROID_TTS, VoiceEngineSelector.resolveTts(privateCloud, hasCloudProvider = true))

        val allowedCloud = privateCloud.copy(onDeviceOnlyPrivacy = false)
        assertEquals(VoiceSttEngine.CLOUD_OPENAI, VoiceEngineSelector.resolveStt(allowedCloud, hasCloudProvider = true))
        assertEquals(VoiceTtsEngine.CLOUD_OPENAI, VoiceEngineSelector.resolveTts(allowedCloud, hasCloudProvider = true))
        assertEquals(VoiceSttEngine.ON_DEVICE, VoiceEngineSelector.resolveStt(allowedCloud, hasCloudProvider = false))
    }

    @Test
    fun conversationStateMachineHandlesBargeInAndConfirmations() {
        val sm = VoiceConversationStateMachine()
        assertEquals(VoiceConversationPhase.IDLE, sm.phase)

        sm.startSession()
        assertEquals(VoiceConversationPhase.LISTENING, sm.phase)
        assertFalse(sm.onTranscriptFinalized("   "))
        assertTrue(sm.onTranscriptFinalized("明天台北會下雨嗎"))
        assertEquals(VoiceConversationPhase.THINKING, sm.phase)

        sm.onConfirmationRequired()
        assertEquals(VoiceConversationPhase.AWAITING_CONFIRMATION, sm.phase)

        sm.onAssistantReplyReady()
        assertEquals(VoiceConversationPhase.SPEAKING, sm.phase)

        // Barge-in interrupts speaking and returns to LISTENING
        assertTrue(sm.onUserBargeIn())
        assertEquals(VoiceConversationPhase.LISTENING, sm.phase)
        assertEquals(1, sm.interruptedSpeakCount)

        sm.endSession()
        assertEquals(VoiceConversationPhase.IDLE, sm.phase)
    }

    @Test
    fun cloudSttAndTtsEncodeOpenAiRequestsProperly() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"text":"早安 Miria"}"""))
        val audioReply = byteArrayOf(0x49, 0x44, 0x33, 0x03)
        server.enqueue(MockResponse().setBody(Buffer().write(audioReply)))

        val voiceClient = CloudVoiceClient()
        val base = server.url("/v1").toString()

        val transcript = voiceClient.transcribeAudio(base, "sk-test", byteArrayOf(1, 2, 3), language = "zh-TW")
        assertEquals("早安 Miria", transcript)
        val sttReq = server.takeRequest()
        assertEquals("/v1/audio/transcriptions", sttReq.path)
        assertEquals("Bearer sk-test", sttReq.getHeader("Authorization"))
        val sttBody = sttReq.body.readUtf8()
        assertTrue(sttBody.contains("whisper-1"))
        assertTrue(sttBody.contains("""name="language""""))

        val bytes = voiceClient.synthesizeSpeech(base, "sk-test", "今天氣溫 22 度", voice = "nova", speed = 1.2f)
        assertArrayEquals(audioReply, bytes)
        val ttsReq = server.takeRequest()
        assertEquals("/v1/audio/speech", ttsReq.path)
        val ttsBody = ttsReq.body.readUtf8()
        assertTrue(ttsBody.contains("nova"))
        assertTrue(ttsBody.contains("tts-1"))
        assertTrue(ttsBody.contains("今天氣溫 22 度"))
    }
}
