package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.CharacterAvatarAssets
import io.github.mistyrinka.miria.core.model.CharacterManifest
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class GitHubCharacterUploaderTest {

    @Test
    fun deviceFlowRequestsCodePollsAndLoadsUser() = runBlocking {
        val oauthServer = MockWebServer()
        val apiServer = MockWebServer()
        oauthServer.start()
        apiServer.start()
        try {
            oauthServer.enqueue(
                MockResponse().setBody(
                    """{"device_code":"dev_123","user_code":"ABCD-1234","verification_uri":"https://github.com/login/device","expires_in":900,"interval":5}"""
                )
            )
            oauthServer.enqueue(MockResponse().setBody("""{"error":"authorization_pending"}"""))
            oauthServer.enqueue(MockResponse().setBody("""{"error":"slow_down","interval":10}"""))
            oauthServer.enqueue(MockResponse().setBody("""{"access_token":"gho_test_token_xyz","scope":"public_repo"}"""))
            apiServer.enqueue(
                MockResponse().setBody(
                    """{"login":"test-creator","avatar_url":"https://avatars.githubusercontent.com/u/1","html_url":"https://github.com/test-creator"}"""
                )
            )

            val uploader = GitHubCharacterUploader(
                oauthBaseUrl = oauthServer.url("/").toString(),
                apiBaseUrl = apiServer.url("/").toString()
            )

            val codeRes = uploader.requestDeviceCode("Iv1.demoClientId").getOrThrow()
            assertEquals("ABCD-1234", codeRes.userCode)
            assertEquals("dev_123", codeRes.deviceCode)

            val req1 = oauthServer.takeRequest()
            assertEquals("/login/device/code", req1.path)
            val body1 = req1.body.readUtf8()
            assertTrue(body1.contains("client_id=Iv1.demoClientId"))
            assertTrue(body1.contains("scope=public_repo"))

            val poll1 = uploader.pollAccessTokenOnce("Iv1.demoClientId", codeRes.deviceCode).getOrThrow()
            assertEquals(GitHubTokenPollResult.Pending, poll1)

            val poll2 = uploader.pollAccessTokenOnce("Iv1.demoClientId", codeRes.deviceCode).getOrThrow()
            assertEquals(GitHubTokenPollResult.SlowDown(10), poll2)

            val poll3 = uploader.pollAccessTokenOnce("Iv1.demoClientId", codeRes.deviceCode).getOrThrow()
            assertTrue(poll3 is GitHubTokenPollResult.Authorized)
            val token = (poll3 as GitHubTokenPollResult.Authorized).accessToken
            assertEquals("gho_test_token_xyz", token)

            val user = uploader.fetchAuthenticatedUser(token).getOrThrow()
            assertEquals("test-creator", user.login)
            val userReq = apiServer.takeRequest()
            assertEquals("/user", userReq.path)
            assertEquals("Bearer gho_test_token_xyz", userReq.getHeader("Authorization"))
        } finally {
            oauthServer.shutdown()
            apiServer.shutdown()
        }
    }

    @Test
    fun uploadPackForksBranchesCommitsAndOpensPr() = runBlocking {
        val apiServer = MockWebServer()
        apiServer.start()
        try {
            // 1. /user
            apiServer.enqueue(MockResponse().setBody("""{"login":"alice","html_url":"https://github.com/alice"}"""))
            // 2. POST /repos/Misty-Rinka/miria-characters/forks
            apiServer.enqueue(MockResponse().setResponseCode(202).setBody("""{"full_name":"alice/miria-characters"}"""))
            // 3. GET /repos/alice/miria-characters/git/ref/heads/main
            apiServer.enqueue(MockResponse().setBody("""{"ref":"refs/heads/main","object":{"sha":"deadbeef1234"}}"""))
            // 4. POST /repos/alice/miria-characters/git/refs
            apiServer.enqueue(MockResponse().setResponseCode(201).setBody("""{"ref":"refs/heads/character/star-cat-1000"}"""))
            // 5a. GET existing manifest.json -> 404
            apiServer.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))
            // 5b. PUT manifest.json
            apiServer.enqueue(MockResponse().setResponseCode(201).setBody("""{"content":{"path":"characters/star-cat/manifest.json"}}"""))
            // 5c. GET existing preview.png -> 404
            apiServer.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))
            // 5d. PUT preview.png
            apiServer.enqueue(MockResponse().setResponseCode(201).setBody("""{"content":{"path":"characters/star-cat/preview.png"}}"""))
            // 6. POST /repos/Misty-Rinka/miria-characters/pulls
            apiServer.enqueue(
                MockResponse().setResponseCode(201).setBody(
                    """{"number":42,"html_url":"https://github.com/Misty-Rinka/miria-characters/pull/42"}"""
                )
            )

            val uploader = GitHubCharacterUploader(apiBaseUrl = apiServer.url("/").toString())
            val manifest = CharacterManifest(
                id = "star-cat",
                version = "1.0.0",
                author = "Alice",
                license = "CC-BY-NC-4.0",
                name = mapOf("en" to "Star Cat", "zh-TW" to "星貓"),
                description = mapOf("en" to "A curious stargazing cat."),
                personaSnippet = "Warm, playful stargazer.",
                greeting = mapOf("en" to "Hello from the stars!"),
                previewImage = "preview.png",
                avatarAssets = CharacterAvatarAssets(body = "preview.png")
            )
            val pngStub = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
            val res = uploader.uploadCharacterPackAndOpenPr(
                accessToken = "gho_alice_token",
                manifest = manifest,
                extraFiles = mapOf("preview.png" to pngStub),
                timestampSuffix = 1000L,
                forkPollDelayMs = 0L
            ).getOrThrow()

            assertEquals(42, res.prNumber)
            assertEquals("https://github.com/Misty-Rinka/miria-characters/pull/42", res.prUrl)
            assertEquals("character/star-cat-1000", res.branchName)
            assertEquals("alice", res.forkOwner)

            val paths = mutableListOf<String>()
            repeat(9) {
                val req = apiServer.takeRequest()
                paths += "${req.method} ${req.path}"
                assertEquals("Bearer gho_alice_token", req.getHeader("Authorization"))
            }
            assertEquals("GET /user", paths[0])
            assertEquals("POST /repos/Misty-Rinka/miria-characters/forks", paths[1])
            assertEquals("GET /repos/alice/miria-characters/git/ref/heads/main", paths[2])
            assertEquals("POST /repos/alice/miria-characters/git/refs", paths[3])
            assertEquals("PUT /repos/alice/miria-characters/contents/characters/star-cat/manifest.json", paths[5])
            assertEquals("PUT /repos/alice/miria-characters/contents/characters/star-cat/preview.png", paths[7])
            assertEquals("POST /repos/Misty-Rinka/miria-characters/pulls", paths[8])
        } finally {
            apiServer.shutdown()
        }
    }

    @Test
    fun validatorRejectsSecretsAndAllowsCcByNc() {
        val good = CharacterManifest(
            id = "good-pack",
            version = "1.0.0",
            author = "Tester",
            license = "CC-BY-NC-4.0",
            name = mapOf("en" to "Good"),
            description = mapOf("en" to "Desc"),
            personaSnippet = "Friendly.",
            greeting = mapOf("en" to "Hi")
        )
        assertTrue(CharacterManifestValidator.validate(good).valid)

        val badSecret = good.copy(personaSnippet = "Use key sk-1234567890abcdefghijklmno")
        assertFalse(CharacterManifestValidator.validate(badSecret).valid)
    }

    @Test
    fun crashHandlerWritesListsPrunesAndClearsLogs() {
        val dir = Files.createTempDirectory("miria_crash_test").toFile()
        try {
            for (i in 1..12) {
                val file = MiriaCrashHandler.writeCrashLog(
                    dir = dir,
                    threadName = "main",
                    throwable = IllegalStateException("Crash #$i"),
                    appVersionName = "0.14.0",
                    appVersionCode = 23,
                    sdkInt = 37,
                    deviceLabel = "Pixel Test",
                    nowMs = 1_700_000_000_000L + i * 1000L
                )
                file.setLastModified(1_700_000_000_000L + i * 1000L)
            }
            val logs = MiriaCrashHandler.listLogs(dir)
            assertEquals(10, logs.size)
            assertTrue(logs.first().summary.contains("Crash #12"))
            assertTrue(logs.first().content.contains("Android API: 37"))

            MiriaCrashHandler.clearLogs(dir)
            assertTrue(MiriaCrashHandler.listLogs(dir).isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }
}
