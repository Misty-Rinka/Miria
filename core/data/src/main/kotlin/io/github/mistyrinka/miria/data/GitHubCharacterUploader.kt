package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.CharacterManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Base64
import java.util.concurrent.TimeUnit

private val Context.githubAccountDataStore by preferencesDataStore(name = "miria_github_account")

@Serializable
data class GitHubDeviceCodeResponse(
    @SerialName("device_code") val deviceCode: String,
    @SerialName("user_code") val userCode: String,
    @SerialName("verification_uri") val verificationUri: String = "https://github.com/login/device",
    @SerialName("expires_in") val expiresIn: Int = 900,
    val interval: Int = 5
)

sealed interface GitHubTokenPollResult {
    data class Authorized(val accessToken: String, val scope: String = "") : GitHubTokenPollResult
    data object Pending : GitHubTokenPollResult
    data class SlowDown(val nextIntervalSec: Int) : GitHubTokenPollResult
    data class Failed(val error: String, val description: String = "") : GitHubTokenPollResult
}

@Serializable
data class GitHubAccount(
    val login: String,
    @SerialName("avatar_url") val avatarUrl: String = "",
    @SerialName("html_url") val htmlUrl: String = ""
)

data class CharacterUploadPrResult(
    val prUrl: String,
    val prNumber: Int,
    val branchName: String,
    val forkOwner: String
)

/**
 * GitHub OAuth Device Flow (public_repo only, no client secret in app) +
 * Fork -> Branch -> Commit -> PR submission for Misty-Rinka/miria-characters.
 */
class GitHubCharacterUploader(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
    private val oauthBaseUrl: String = "https://github.com",
    private val apiBaseUrl: String = "https://api.github.com",
    private val upstreamOwner: String = "Misty-Rinka",
    private val upstreamRepo: String = "miria-characters",
    private val upstreamBranch: String = "main"
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; prettyPrint = true; encodeDefaults = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    companion object {
        const val REQUIRED_SCOPE = "public_repo"
        const val TOKEN_VAULT_KEY = "github_oauth_token"
    }

    suspend fun requestDeviceCode(clientId: String): Result<GitHubDeviceCodeResponse> = withContext(Dispatchers.IO) {
        runCatching {
            require(clientId.isNotBlank()) { "GitHub OAuth Client ID is not configured" }
            val body = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("scope", REQUIRED_SCOPE)
                .build()
            val req = Request.Builder()
                .url("${oauthBaseUrl.trimEnd('/')}/login/device/code")
                .header("Accept", "application/json")
                .header("User-Agent", "Miria-Android")
                .post(body)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                require(resp.isSuccessful) { "GitHub device code request failed (HTTP ${resp.code}): $raw" }
                json.decodeFromString<GitHubDeviceCodeResponse>(raw)
            }
        }
    }

    suspend fun pollAccessTokenOnce(
        clientId: String,
        deviceCode: String,
        currentIntervalSec: Int = 5
    ): Result<GitHubTokenPollResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(clientId.isNotBlank()) { "GitHub OAuth Client ID is not configured" }
            val body = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("device_code", deviceCode)
                .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                .build()
            val req = Request.Builder()
                .url("${oauthBaseUrl.trimEnd('/')}/login/oauth/access_token")
                .header("Accept", "application/json")
                .header("User-Agent", "Miria-Android")
                .post(body)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                require(resp.isSuccessful) { "GitHub token poll failed (HTTP ${resp.code}): $raw" }
                val obj = json.parseToJsonElement(raw).jsonObject
                val token = obj["access_token"]?.jsonPrimitive?.content.orEmpty()
                if (token.isNotBlank()) {
                    return@runCatching GitHubTokenPollResult.Authorized(
                        accessToken = token,
                        scope = obj["scope"]?.jsonPrimitive?.content.orEmpty()
                    )
                }
                val err = obj["error"]?.jsonPrimitive?.content.orEmpty()
                val desc = obj["error_description"]?.jsonPrimitive?.content.orEmpty()
                when (err) {
                    "authorization_pending" -> GitHubTokenPollResult.Pending
                    "slow_down" -> {
                        val next = obj["interval"]?.jsonPrimitive?.intOrNull ?: (currentIntervalSec + 5)
                        GitHubTokenPollResult.SlowDown(next)
                    }
                    else -> GitHubTokenPollResult.Failed(err.ifBlank { "unknown_error" }, desc)
                }
            }
        }
    }

    suspend fun fetchAuthenticatedUser(accessToken: String): Result<GitHubAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val req = apiRequest(accessToken, "/user").get().build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                require(resp.isSuccessful) { "Failed to load GitHub user (HTTP ${resp.code}): $raw" }
                json.decodeFromString<GitHubAccount>(raw)
            }
        }
    }

    suspend fun uploadCharacterPackAndOpenPr(
        accessToken: String,
        manifest: CharacterManifest,
        extraFiles: Map<String, ByteArray>,
        timestampSuffix: Long = System.currentTimeMillis() / 1000L,
        forkPollDelayMs: Long = 1500L
    ): Result<CharacterUploadPrResult> = withContext(Dispatchers.IO) {
        runCatching {
            val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)
            val packFiles = linkedMapOf<String, ByteArray>("manifest.json" to manifestBytes)
            for ((rel, bytes) in extraFiles.toSortedMap()) {
                packFiles[rel] = bytes
            }

            val validation = CharacterManifestValidator.validate(manifest, packFiles)
            require(validation.valid) { "Pack validation failed: ${validation.errors.joinToString("; ")}" }

            val user = fetchAuthenticatedUser(accessToken).getOrThrow()
            val forkOwner = user.login

            // 1. Fork upstream repo to user's account (GitHub returns existing fork if already forked)
            val forkReq = apiRequest(accessToken, "/repos/$upstreamOwner/$upstreamRepo/forks")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(forkReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                require(resp.isSuccessful || resp.code == 202) {
                    "Failed to fork $upstreamOwner/$upstreamRepo (HTTP ${resp.code}): $raw"
                }
            }

            // 2. Resolve base main ref SHA on the user's fork (retry briefly while GitHub initializes fork)
            var baseSha: String? = null
            var lastRefError: Throwable? = null
            for (attempt in 0 until 6) {
                val refReq = apiRequest(accessToken, "/repos/$forkOwner/$upstreamRepo/git/ref/heads/$upstreamBranch")
                    .get()
                    .build()
                try {
                    httpClient.newCall(refReq).execute().use { resp ->
                        val raw = resp.body?.string().orEmpty()
                        if (resp.isSuccessful) {
                            val obj = json.parseToJsonElement(raw).jsonObject
                            baseSha = obj["object"]?.jsonObject?.get("sha")?.jsonPrimitive?.content
                        } else {
                            lastRefError = IllegalStateException("HTTP ${resp.code}: $raw")
                        }
                    }
                } catch (t: Throwable) {
                    lastRefError = t
                }
                if (!baseSha.isNullOrBlank()) break
                if (attempt < 5 && forkPollDelayMs > 0L) delay(forkPollDelayMs)
            }
            val resolvedBaseSha = baseSha ?: throw (lastRefError ?: IllegalStateException("Fork main branch not ready"))

            // 3. Create branch character/<id>-<timestamp>
            val branchName = "character/${manifest.id}-$timestampSuffix"
            val createBranchBody = buildJsonObject {
                put("ref", JsonPrimitive("refs/heads/$branchName"))
                put("sha", JsonPrimitive(resolvedBaseSha))
            }.toString()
            val branchReq = apiRequest(accessToken, "/repos/$forkOwner/$upstreamRepo/git/refs")
                .post(createBranchBody.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(branchReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                require(resp.isSuccessful) { "Failed to create branch $branchName (HTTP ${resp.code}): $raw" }
            }

            // 4. Commit each file under characters/<id>/ via Contents API
            for ((rel, bytes) in packFiles) {
                val repoPath = "characters/${manifest.id}/$rel"
                val existingSha = getExistingFileSha(accessToken, forkOwner, repoPath, branchName)
                val encoded = Base64.getEncoder().encodeToString(bytes)
                val putBody = buildJsonObject {
                    put("message", JsonPrimitive("Add ${manifest.id}: $rel"))
                    put("content", JsonPrimitive(encoded))
                    put("branch", JsonPrimitive(branchName))
                    if (!existingSha.isNullOrBlank()) {
                        put("sha", JsonPrimitive(existingSha))
                    }
                }.toString()
                val putReq = apiRequest(accessToken, "/repos/$forkOwner/$upstreamRepo/contents/$repoPath")
                    .put(putBody.toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(putReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    require(resp.isSuccessful) { "Failed to commit $repoPath (HTTP ${resp.code}): $raw" }
                }
            }

            // 5. Open PR to upstream Misty-Rinka/miria-characters main
            val displayName = manifest.name["en"] ?: manifest.name.values.firstOrNull() ?: manifest.id
            val prBody = buildPrBody(manifest, forkOwner)
            val prPayload = buildJsonObject {
                put("title", JsonPrimitive("Add character: $displayName (${manifest.id})"))
                put("head", JsonPrimitive("$forkOwner:$branchName"))
                put("base", JsonPrimitive(upstreamBranch))
                put("body", JsonPrimitive(prBody))
            }.toString()
            val prReq = apiRequest(accessToken, "/repos/$upstreamOwner/$upstreamRepo/pulls")
                .post(prPayload.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(prReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                require(resp.isSuccessful) { "Failed to create PR (HTTP ${resp.code}): $raw" }
                val obj = json.parseToJsonElement(raw).jsonObject
                val htmlUrl = obj["html_url"]?.jsonPrimitive?.content ?: error("Missing html_url in PR response")
                val number = obj["number"]?.jsonPrimitive?.intOrNull ?: 0
                CharacterUploadPrResult(
                    prUrl = htmlUrl,
                    prNumber = number,
                    branchName = branchName,
                    forkOwner = forkOwner
                )
            }
        }
    }

    private fun getExistingFileSha(accessToken: String, owner: String, repoPath: String, branch: String): String? {
        val req = apiRequest(accessToken, "/repos/$owner/$upstreamRepo/contents/$repoPath?ref=$branch")
            .get()
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                (json.parseToJsonElement(raw) as? JsonObject)?.get("sha")?.jsonPrimitive?.content
            }
        }.getOrNull()
    }

    private fun buildPrBody(manifest: CharacterManifest, submitter: String): String = buildString {
        appendLine("## Character Pack Submission")
        appendLine()
        appendLine("- **ID**: `${manifest.id}`")
        appendLine("- **Author**: ${manifest.author} (@$submitter)")
        appendLine("- **License**: ${manifest.license}")
        appendLine("- **Version**: ${manifest.version}")
        appendLine("- **Submitted via**: Miria Android App")
        appendLine()
        appendLine("## Checklist")
        appendLine("- [x] This character pack is my own original work or properly licensed under ${manifest.license}.")
        appendLine("- [x] I agree to the Miria Character Store Disclaimer and licensing terms.")
        appendLine("- [x] Pack validated locally against Miria manifest & size rules.")
    }

    private fun apiRequest(accessToken: String, path: String): Request.Builder {
        return Request.Builder()
            .url("${apiBaseUrl.trimEnd('/')}$path")
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Miria-Android")
    }
}

class GitHubAccountPreferences(private val context: Context) {
    private val vault by lazy { SecureKeyVault(context) }
    private val loginKey = stringPreferencesKey("github_login")
    private val avatarKey = stringPreferencesKey("github_avatar_url")
    private val htmlUrlKey = stringPreferencesKey("github_html_url")

    val boundAccountFlow: Flow<GitHubAccount?> = context.githubAccountDataStore.data.map { prefs ->
        val login = prefs[loginKey]?.takeIf { it.isNotBlank() } ?: return@map null
        GitHubAccount(
            login = login,
            avatarUrl = prefs[avatarKey].orEmpty(),
            htmlUrl = prefs[htmlUrlKey].orEmpty()
        )
    }

    suspend fun saveBinding(account: GitHubAccount, accessToken: String) {
        vault.saveApiKey(GitHubCharacterUploader.TOKEN_VAULT_KEY, accessToken)
        context.githubAccountDataStore.edit { prefs ->
            prefs[loginKey] = account.login
            prefs[avatarKey] = account.avatarUrl
            prefs[htmlUrlKey] = account.htmlUrl
        }
    }

    fun readAccessToken(): String? = vault.getApiKey(GitHubCharacterUploader.TOKEN_VAULT_KEY).takeIf { it.isNotBlank() }

    suspend fun unbind() {
        vault.deleteApiKey(GitHubCharacterUploader.TOKEN_VAULT_KEY)
        context.githubAccountDataStore.edit { prefs ->
            prefs.remove(loginKey)
            prefs.remove(avatarKey)
            prefs.remove(htmlUrlKey)
        }
    }
}
