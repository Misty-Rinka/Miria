package io.github.mistyrinka.miria.core.memory

import kotlin.math.sqrt

/**
 * On-device multilingual semantic embedder (GPL-3.0 compatible, zero network calls).
 *
 * Uses a 128-dim L2-normalized multilingual character n-gram + word-token projection that
 * handles CJK (zh-TW/zh-CN/ko/ja) and Latin scripts immediately on Android 10+ (minSdk 29),
 * while exposing a hook ([optionalOnnxInference]) for an on-demand downloaded Apache-2.0/MIT
 * multilingual sentence ONNX model (e.g. multilingual-e5-small) when present on disk.
 */
class OnDeviceSemanticEmbedder(
    private val dimensions: Int = 128,
    private val optionalOnnxInference: (suspend (String) -> List<Float>?)? = null
) : MemoryEmbeddingClient {

    val modelId: String
        get() = if (optionalOnnxInference != null) "on-device-onnx-e5-small" else "on-device-multilingual-v1"

    override suspend fun embed(text: String): List<Float>? {
        val clean = text.trim()
        if (clean.isEmpty()) return null
        optionalOnnxInference?.invoke(clean)?.takeIf { it.isNotEmpty() }?.let { return it }
        return embedLocally(clean)
    }

    fun embedLocally(text: String): List<Float> {
        val vec = FloatArray(dimensions)
        val normalized = normalizeText(text)
        if (normalized.isEmpty()) return vec.toList()

        val words = normalized.split(' ').filter { it.length >= 2 }
        for (word in words) {
            accumulateFeature(vec, "w:" + word, 2.0f)
        }

        val compact = normalized.replace(" ", "")
        for (i in 0 until compact.length) {
            if (i + 2 <= compact.length) {
                accumulateFeature(vec, "b:" + compact.substring(i, i + 2), 1.25f)
            }
            if (i + 3 <= compact.length) {
                accumulateFeature(vec, "t:" + compact.substring(i, i + 3), 1.0f)
            }
        }

        var normSq = 0.0
        for (v in vec) normSq += v * v
        val norm = sqrt(normSq).toFloat()
        if (norm > 1e-6f) {
            for (i in vec.indices) vec[i] /= norm
        }
        return vec.toList()
    }

    private fun accumulateFeature(vec: FloatArray, feature: String, weight: Float) {
        val h1 = fnv1a32(feature)
        val h2 = fnv1a32(feature + "#")
        val idx1 = (h1 and 0x7FFFFFFF) % dimensions
        val idx2 = (h2 and 0x7FFFFFFF) % dimensions
        val sign1 = if ((h1 ushr 31) == 0) 1f else -1f
        val sign2 = if ((h2 ushr 31) == 0) 1f else -1f
        vec[idx1] += weight * sign1
        vec[idx2] += (weight * 0.5f) * sign2
    }

    private fun fnv1a32(s: String): Int {
        var hash = 0x811c9dc5.toInt()
        for (ch in s) {
            hash = hash xor ch.code
            hash *= 0x01000193
        }
        return hash
    }

    companion object {
        fun normalizeText(raw: String): String =
            raw.lowercase()
                .replace(Regex("[\\p{Punct}，。、；：！？「」『』（）【】《》]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
    }
}
