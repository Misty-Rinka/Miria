/*
 * Miria — model list parsing and endpoint URL helpers.
 *
 * Portions adapted from Eta (https://github.com/Mangi-11/Eta):
 *   - agent/model/provider/ProviderUrls.kt (Anthropic /v1 de-duplication, Gemini versioned base handling)
 *   - data/repository/catalog/RemoteModelFetcher.kt (non-chat model id filtering)
 *   - data/repository/catalog/GeminiModelCatalog.kt (Gemini "models/" prefix stripping, generateContent filtering)
 * Copyright (C) 2026 蛮吉 (Mangi-11)
 *
 * Modified for Miria in 2027 by James Luo (Misty-Rinka): rewritten for Miria's core:llm
 * module, simplified to return plain model ids, and decoupled from Eta's provider
 * settings, credential and logging types.
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later version.
 */
package io.github.mistyrinka.miria.core.llm

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.net.URLEncoder

object ModelListParser {
    /**
     * OpenAI-compatible /models endpoints also list speech, image, video, embedding and
     * moderation models that cannot take part in a chat loop. Filter them by id markers.
     */
    private val NON_CHAT_MODEL_ID_MARKERS = listOf(
        "asr", "whisper", "paraformer", "sensevoice", "gummy",
        "tts", "speech", "voice", "cosyvoice", "sambert",
        "embedding", "rerank",
        "image", "dall-e", "flux", "stable-diffusion", "wanx", "hidream",
        "video", "veo-",
        "ocr", "music", "moderation"
    )

    fun isChatCapableId(id: String): Boolean {
        val lower = id.lowercase()
        return NON_CHAT_MODEL_ID_MARKERS.none { it in lower }
    }

    /** OpenAI-compatible and Anthropic both return {"data":[{"id":"..."}]}. */
    fun parseOpenAiStyle(body: String, filterNonChat: Boolean = true): List<String> {
        val root = runCatching { MiriaJson.parseToJsonElement(body) }.getOrNull() as? JsonObject ?: return emptyList()
        val data = (root["data"] as? JsonArray) ?: (root["models"] as? JsonArray) ?: return emptyList()
        return data.mapNotNull { el ->
            when (el) {
                is JsonObject -> el["id"]?.jsonPrimitive?.contentOrNull
                    ?: el["name"]?.jsonPrimitive?.contentOrNull
                else -> runCatching { el.jsonPrimitive.contentOrNull }.getOrNull()
            }
        }.map { it.trim() }
            .filter { it.isNotEmpty() }
            .filter { !filterNonChat || isChatCapableId(it) }
            .distinct()
            .sorted()
    }

    /** Gemini returns {"models":[{"name":"models/gemini-...","supportedGenerationMethods":[...]}],"nextPageToken":"..."}. */
    fun parseGemini(body: String): List<String> {
        val root = runCatching { MiriaJson.parseToJsonElement(body) }.getOrNull() as? JsonObject ?: return emptyList()
        val models = root["models"] as? JsonArray ?: return emptyList()
        return models.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val methods = (obj["supportedGenerationMethods"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
            if (methods != null && "generateContent" !in methods) return@mapNotNull null
            obj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.removePrefix("models/")
        }.filter { it.isNotBlank() }.distinct().sorted()
    }

    fun geminiNextPageToken(body: String): String? {
        val root = runCatching { MiriaJson.parseToJsonElement(body) }.getOrNull() as? JsonObject ?: return null
        return root["nextPageToken"]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }?.takeIf { it.isNotBlank() }
    }
}

object ProviderEndpointUrls {
    fun normalize(baseUrl: String): String = baseUrl.trim().trimEnd('/')

    private fun path(baseUrl: String): String =
        runCatching { URI(baseUrl).path.orEmpty().trimEnd('/') }.getOrDefault("")

    /** Accepts both the official root (no /v1) and bases that already end in /v1. */
    fun anthropicModelsUrl(baseUrl: String): String {
        val n = normalize(baseUrl)
        val p = path(n)
        val root = if (p.equals("/v1", true) || p.endsWith("/v1", true)) n else "$n/v1"
        return "$root/models?limit=1000"
    }

    /** Adds /v1beta only when the official Google host is given without a version path. */
    fun geminiModelsUrl(baseUrl: String, apiKey: String, pageToken: String? = null): String {
        val n = normalize(baseUrl)
        val p = path(n)
        val versioned = if (p.isEmpty() || !(p.endsWith("/v1beta") || p.endsWith("/v1"))) "$n/v1beta" else n
        val token = pageToken?.let { "&pageToken=" + URLEncoder.encode(it, "UTF-8") }.orEmpty()
        val key = URLEncoder.encode(apiKey, "UTF-8")
        return "$versioned/models?pageSize=1000&key=$key$token"
    }

    fun openAiModelsUrl(baseUrl: String): String = "${normalize(baseUrl)}/models"
}
