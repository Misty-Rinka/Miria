package io.github.mistyrinka.miria.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

data class PkcePair(
    val verifier: String,
    val challenge: String
)

/**
 * OpenRouter OAuth PKCE (S256):
 * 1. Generate verifier + S256 challenge.
 * 2. Open https://openrouter.ai/auth?callback_url=miria://oauth/openrouter&code_challenge=...&code_challenge_method=S256
 * 3. Receive ?code=... on miria://oauth/openrouter
 * 4. POST /api/v1/auth/keys with {code, code_verifier, code_challenge_method} -> {"key": "sk-or-..."}
 */
class OpenRouterOAuth(
    private val client: OkHttpClient = defaultOkHttpClient(),
    private val baseUrl: String = "https://openrouter.ai"
) {
    fun authorizationUrl(challenge: String, callbackUrl: String = CALLBACK_URL): String {
        val cb = URLEncoder.encode(callbackUrl, "UTF-8")
        return "${baseUrl.trimEnd('/')}/auth?callback_url=$cb&code_challenge=$challenge&code_challenge_method=S256"
    }

    suspend fun exchangeCode(code: String, verifier: String): String = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("code", code)
            put("code_verifier", verifier)
            put("code_challenge_method", "S256")
        }.toString()
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/v1/auth/keys")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${body.take(160)}")
            val key = (MiriaJson.parseToJsonElement(body) as? JsonObject)?.get("key")?.jsonPrimitive?.contentOrNull
            if (key.isNullOrBlank()) throw IOException("OpenRouter response did not include a key")
            key.trim()
        }
    }

    companion object {
        const val CALLBACK_URL = "miria://oauth/openrouter"

        fun generatePkce(random: SecureRandom = SecureRandom()): PkcePair {
            val bytes = ByteArray(48)
            random.nextBytes(bytes)
            val verifier = base64Url(bytes)
            return PkcePair(verifier = verifier, challenge = challengeFor(verifier))
        }

        fun challengeFor(verifier: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
            return base64Url(digest)
        }

        private fun base64Url(bytes: ByteArray): String =
            Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
