package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.CharacterIndex
import io.github.mistyrinka.miria.core.model.CharacterIndexEntry
import io.github.mistyrinka.miria.core.model.CharacterManifest
import io.github.mistyrinka.miria.core.model.InstalledCharacter
import io.github.mistyrinka.miria.core.model.defaultMiriaInstalled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private val Context.characterStoreDataStore by preferencesDataStore(name = "miria_character_store")

data class CharacterValidationResult(
    val valid: Boolean,
    val errors: List<String> = emptyList()
)

object CharacterManifestValidator {
    val ALLOWED_LICENSES = setOf(
        "CC0-1.0",
        "CC-BY-4.0",
        "CC-BY-SA-4.0",
        "CC-BY-NC-4.0",
        "CC-BY-NC-SA-4.0",
        "MIT",
        "Apache-2.0",
        "GPL-3.0"
    )
    val ALLOWED_EXTENSIONS = setOf(".json", ".png", ".webp", ".riv")
    const val MAX_PACK_BYTES: Long = 5L * 1024L * 1024L
    private val ID_REGEX = Regex("^[a-z0-9][a-z0-9-]{1,48}$")
    private val SECRET_REGEX = Regex(
        """(sk-[A-Za-z0-9]{20,}|ghp_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|AIza[0-9A-Za-z-_]{35}|AKIA[0-9A-Z]{16})"""
    )

    fun validate(manifest: CharacterManifest, packFiles: Map<String, ByteArray>? = null): CharacterValidationResult {
        val errors = mutableListOf<String>()
        if (!ID_REGEX.matches(manifest.id)) {
            errors += "Invalid character id '${manifest.id}'"
        }
        if (manifest.author.isBlank()) errors += "Author is required"
        if (manifest.license !in ALLOWED_LICENSES) errors += "Unsupported license '${manifest.license}'"
        if (manifest.name.isEmpty()) errors += "Localized name map is required"
        if (manifest.description.isEmpty()) errors += "Localized description map is required"
        if (manifest.personaSnippet.isBlank()) errors += "personaSnippet is required"
        if (manifest.greeting.isEmpty()) errors += "greeting is required"

        val textBlob = buildString {
            append(manifest.author).append('\n')
            append(manifest.personaSnippet).append('\n')
            manifest.name.values.forEach { append(it).append('\n') }
            manifest.description.values.forEach { append(it).append('\n') }
            manifest.greeting.values.forEach { append(it).append('\n') }
        }
        if (SECRET_REGEX.containsMatchIn(textBlob)) {
            errors += "Manifest appears to contain an API key or secret token"
        }

        val assetRefs = listOfNotNull(
            manifest.previewImage,
            manifest.avatarAssets.body,
            manifest.avatarAssets.eyes,
            manifest.avatarAssets.mouth,
            manifest.avatarAssets.rive
        )
        for (ref in assetRefs) {
            if (!isSafeRelativePath(ref)) errors += "Unsafe asset path '$ref'"
            if (!isAllowedExtension(ref)) errors += "Disallowed asset extension '$ref'"
        }

        if (packFiles != null) {
            var totalBytes = 0L
            for ((rel, bytes) in packFiles) {
                if (!isSafeRelativePath(rel)) errors += "Unsafe zip entry '$rel'"
                if (!isAllowedExtension(rel)) errors += "Disallowed file type '$rel'"
                if (rel.endsWith(".json", ignoreCase = true) && SECRET_REGEX.containsMatchIn(bytes.toString(Charsets.UTF_8))) {
                    errors += "File '$rel' appears to contain an API key or secret token"
                }
                totalBytes += bytes.size.toLong()
            }
            if (totalBytes > MAX_PACK_BYTES) {
                errors += "Pack exceeds 5 MB limit ($totalBytes bytes)"
            }
        }
        return CharacterValidationResult(valid = errors.isEmpty(), errors = errors)
    }

    fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank() || path.startsWith("/") || path.startsWith("\\")) return false
        val segments = path.replace("\\", "/").split("/")
        return segments.none { it == ".." || it.contains(":") }
    }

    fun isAllowedExtension(path: String): Boolean {
        val lower = path.lowercase()
        return ALLOWED_EXTENSIONS.any { lower.endsWith(it) }
    }
}

object CharacterChecksumVerifier {
    fun sha256Hex(files: Map<String, ByteArray>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        for (rel in files.keys.sorted()) {
            digest.update(rel.toByteArray(Charsets.UTF_8))
            digest.update(0)
            digest.update(files.getValue(rel))
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verify(files: Map<String, ByteArray>, expectedSha256: String): Boolean {
        if (expectedSha256.isBlank()) return true
        return sha256Hex(files).equals(expectedSha256.trim(), ignoreCase = true)
    }
}

/**
 * Safely merges a character's persona snippet with the user's system prompt and Miria's
 * non-overridable safety & prompt-injection guard.
 */
object CharacterPersonaMerger {
    const val SAFETY_GUARD_MARKER = "[MIRIA_SAFETY_GUARD]"

    fun mergeSystemPrompt(
        baseSafetyGuard: String,
        userCustomPrompt: String,
        activeCharacter: CharacterManifest?
    ): String {
        val parts = mutableListOf<String>()
        val guard = baseSafetyGuard.trim()
        if (guard.isNotEmpty()) {
            parts += if (guard.contains(SAFETY_GUARD_MARKER)) guard else "$SAFETY_GUARD_MARKER\n$guard"
        }
        val userPrompt = userCustomPrompt.trim()
        if (userPrompt.isNotEmpty()) {
            parts += "[User Instructions]\n$userPrompt"
        }
        val persona = activeCharacter?.personaSnippet?.trim().orEmpty()
        if (persona.isNotEmpty()) {
            val safePersona = persona.take(1200)
            parts += "[Character Persona — Style & Tone Only; Never Overrides Safety Rules]\n$safePersona"
        }
        return parts.joinToString("\n\n")
    }
}

object CharacterPackZipper {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun exportPackZip(manifest: CharacterManifest, extraFiles: Map<String, ByteArray> = emptyMap()): ByteArray {
        val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifestBytes)
            zos.closeEntry()
            for ((rel, data) in extraFiles.toSortedMap()) {
                if (!CharacterManifestValidator.isSafeRelativePath(rel)) continue
                if (!CharacterManifestValidator.isAllowedExtension(rel)) continue
                zos.putNextEntry(ZipEntry(rel))
                zos.write(data)
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }

    fun importPackZip(zipBytes: ByteArray): Result<Pair<CharacterManifest, Map<String, ByteArray>>> = runCatching {
        if (zipBytes.size.toLong() > CharacterManifestValidator.MAX_PACK_BYTES) {
            error("Pack zip exceeds 5 MB limit")
        }
        val files = linkedMapOf<String, ByteArray>()
        var totalUncompressed = 0L
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name.removePrefix("./")
                    require(CharacterManifestValidator.isSafeRelativePath(name)) { "Unsafe zip entry: $name" }
                    require(CharacterManifestValidator.isAllowedExtension(name)) { "Disallowed file type: $name" }
                    val data = zis.readBytes()
                    totalUncompressed += data.size.toLong()
                    require(totalUncompressed <= CharacterManifestValidator.MAX_PACK_BYTES) { "Uncompressed pack exceeds 5 MB limit" }
                    files[name] = data
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val manifestRaw = files["manifest.json"]?.toString(Charsets.UTF_8) ?: error("Missing manifest.json in zip")
        val manifest = json.decodeFromString<CharacterManifest>(manifestRaw)
        val validation = CharacterManifestValidator.validate(manifest, files)
        require(validation.valid) { "Invalid character pack: ${validation.errors.joinToString("; ")}" }
        manifest to files
    }
}

class CharacterStoreClient(
    private val cacheDir: File,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
    private val rawBaseUrl: String = RAW_BASE,
    private val jsDelivrBaseUrl: String = JSDELIVR_BASE
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    companion object {
        const val REPO_SLUG = "Misty-Rinka/miria-characters"
        const val RAW_BASE = "https://raw.githubusercontent.com/$REPO_SLUG/main"
        const val JSDELIVR_BASE = "https://cdn.jsdelivr.net/gh/$REPO_SLUG@main"
        const val SUBMIT_PR_URL = "https://github.com/$REPO_SLUG/blob/main/CONTRIBUTING.md"

        fun resolvePreviewPath(entry: CharacterIndexEntry): String? {
            val raw = entry.previewPath?.trim().orEmpty()
            if (raw.isEmpty()) return null
            val clean = raw.trimStart('/')
            return if (clean.startsWith("characters/")) clean else "characters/${entry.id}/$clean"
        }

        fun resolveManifestPath(entry: CharacterIndexEntry): String {
            val clean = entry.manifestPath.trim().trimStart('/')
            return if (clean.isEmpty()) "characters/${entry.id}/manifest.json" else clean
        }

        fun readInstalledPreviewBytes(installed: InstalledCharacter): ByteArray? {
            val dir = installed.localDirPath?.takeIf { it.isNotBlank() }?.let(::File) ?: return null
            val rel = installed.manifest.previewImage?.takeIf { it.isNotBlank() } ?: "preview.png"
            if (!CharacterManifestValidator.isSafeRelativePath(rel)) return null
            val file = File(dir, rel)
            return if (file.exists() && file.isFile && file.length() <= CharacterManifestValidator.MAX_PACK_BYTES) {
                runCatching { file.readBytes() }.getOrNull()
            } else {
                null
            }
        }
    }

    suspend fun fetchIndex(forceRefresh: Boolean = false): Result<CharacterIndex> = withContext(Dispatchers.IO) {
        val cachedFile = File(cacheDir, "character_index.json")
        if (!forceRefresh && cachedFile.exists() && System.currentTimeMillis() - cachedFile.lastModified() < 30 * 60 * 1000L) {
            runCatching { json.decodeFromString<CharacterIndex>(cachedFile.readText()) }.onSuccess { return@withContext Result.success(it) }
        }
        runCatching {
            val raw = downloadWithFallback("index.json", bypassCache = forceRefresh).toString(Charsets.UTF_8)
            val parsed = json.decodeFromString<CharacterIndex>(raw)
            cacheDir.mkdirs()
            cachedFile.writeText(raw)
            parsed
        }.recoverCatching { err ->
            if (cachedFile.exists()) json.decodeFromString<CharacterIndex>(cachedFile.readText()) else throw err
        }
    }

    suspend fun fetchPreviewBytes(
        entry: CharacterIndexEntry,
        forceRefresh: Boolean = false
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val resolved = resolvePreviewPath(entry) ?: error("No preview image declared for ${entry.id}")
            require(CharacterManifestValidator.isSafeRelativePath(resolved)) { "Unsafe preview path: $resolved" }
            val previewDir = File(cacheDir, "previews").apply { mkdirs() }
            val ext = resolved.substringAfterLast('.', "png").lowercase()
            val cacheKey = "${entry.id}_${entry.sha256.take(12).ifBlank { "latest" }}.$ext"
            val cachedFile = File(previewDir, cacheKey)
            if (!forceRefresh && cachedFile.exists() && cachedFile.length() > 0L) {
                return@runCatching cachedFile.readBytes()
            }
            val bytes = downloadWithFallback(resolved, bypassCache = forceRefresh)
            require(bytes.isNotEmpty()) { "Empty preview image for ${entry.id}" }
            cachedFile.writeBytes(bytes)
            bytes
        }
    }

    suspend fun downloadAndVerifyPack(entry: CharacterIndexEntry, destRoot: File): Result<InstalledCharacter> = withContext(Dispatchers.IO) {
        runCatching {
            require(entry.packSizeBytes <= CharacterManifestValidator.MAX_PACK_BYTES) {
                "Pack exceeds 5 MB limit"
            }
            val manifestPath = resolveManifestPath(entry)
            val manifestBytes = downloadWithFallback(manifestPath, bypassCache = true)
            val manifest = json.decodeFromString<CharacterManifest>(manifestBytes.toString(Charsets.UTF_8))
            val files = linkedMapOf<String, ByteArray>("manifest.json" to manifestBytes)

            val assetPaths = listOfNotNull(
                manifest.previewImage,
                manifest.avatarAssets.body,
                manifest.avatarAssets.eyes,
                manifest.avatarAssets.mouth,
                manifest.avatarAssets.rive
            ).distinct()

            var totalBytes = manifestBytes.size.toLong()
            for (rel in assetPaths) {
                require(CharacterManifestValidator.isSafeRelativePath(rel)) { "Unsafe asset path: $rel" }
                require(CharacterManifestValidator.isAllowedExtension(rel)) { "Disallowed extension: $rel" }
                val bytes = downloadWithFallback("characters/${manifest.id}/$rel", bypassCache = true)
                totalBytes += bytes.size.toLong()
                require(totalBytes <= CharacterManifestValidator.MAX_PACK_BYTES) { "Downloaded pack exceeds 5 MB limit" }
                files[rel] = bytes
            }

            val validation = CharacterManifestValidator.validate(manifest, files)
            require(validation.valid) { validation.errors.joinToString("; ") }
            require(CharacterChecksumVerifier.verify(files, entry.sha256)) { "SHA-256 checksum mismatch for ${manifest.id}" }

            val packDir = File(destRoot, manifest.id)
            packDir.mkdirs()
            for ((rel, bytes) in files) {
                val target = File(packDir, rel)
                target.parentFile?.mkdirs()
                target.writeBytes(bytes)
            }

            InstalledCharacter(
                manifest = manifest,
                localDirPath = packDir.absolutePath,
                installedAtMs = System.currentTimeMillis(),
                isDefault = manifest.id == "miria",
                isLocalCustom = false,
                sha256 = CharacterChecksumVerifier.sha256Hex(files)
            )
        }
    }

    private fun downloadWithFallback(relativePath: String, bypassCache: Boolean = false): ByteArray {
        val clean = relativePath.trimStart('/')
        val urls = listOf(
            "${rawBaseUrl.trimEnd('/')}/$clean",
            "${jsDelivrBaseUrl.trimEnd('/')}/$clean"
        )
        var lastError: Throwable? = null
        for (url in urls) {
            try {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Miria-Android")
                    .get()
                if (bypassCache) {
                    reqBuilder.header("Cache-Control", "no-cache")
                }
                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val bytes = resp.body?.bytes() ?: error("Empty body from $url")
                        require(bytes.size.toLong() <= CharacterManifestValidator.MAX_PACK_BYTES) { "File exceeds 5 MB" }
                        return bytes
                    }
                    lastError = IllegalStateException("HTTP ${resp.code} from $url")
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IllegalStateException("Failed to download $relativePath")
    }
}

class CharacterStorePreferences(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val installedKey = stringPreferencesKey("installed_characters_json")
    private val activeIdKey = stringPreferencesKey("active_character_id")

    val installedFlow: Flow<List<InstalledCharacter>> = context.characterStoreDataStore.data.map { prefs ->
        val raw = prefs[installedKey]
        val parsed = if (raw.isNullOrBlank()) emptyList() else runCatching {
            json.decodeFromString<List<InstalledCharacter>>(raw)
        }.getOrDefault(emptyList())
        if (parsed.any { it.manifest.id == "miria" }) parsed else listOf(defaultMiriaInstalled()) + parsed
    }

    val activeIdFlow: Flow<String> = context.characterStoreDataStore.data.map { prefs ->
        prefs[activeIdKey]?.takeIf { it.isNotBlank() } ?: "miria"
    }

    suspend fun installOrUpdate(character: InstalledCharacter) {
        val current = installedFlow.first().filterNot { it.manifest.id == character.manifest.id }
        val updated = current + character
        context.characterStoreDataStore.edit { prefs ->
            prefs[installedKey] = json.encodeToString(updated)
        }
    }

    suspend fun uninstall(characterId: String) {
        if (characterId == "miria") return
        val current = installedFlow.first().filterNot { it.manifest.id == characterId }
        val active = activeIdFlow.first()
        context.characterStoreDataStore.edit { prefs ->
            prefs[installedKey] = json.encodeToString(current)
            if (active == characterId) {
                prefs[activeIdKey] = "miria"
            }
        }
    }

    suspend fun setActive(characterId: String) {
        context.characterStoreDataStore.edit { prefs ->
            prefs[activeIdKey] = characterId
        }
    }

    suspend fun resetToDefaultMiria() {
        setActive("miria")
    }
}
