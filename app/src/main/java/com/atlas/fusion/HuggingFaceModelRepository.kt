package com.atlas.fusion

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class HubModel(
    val id: String,
    val sha: String,
    val downloads: Long,
    val likes: Long,
    val license: String,
)

data class HubModelFile(val path: String, val sizeBytes: Long)

/** Public, unauthenticated Hugging Face Hub search for downloadable GGUF text weights. */
internal object HuggingFaceModelRepository {
    suspend fun search(query: String): List<HubModel> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        require(trimmed.isNotEmpty()) { "Enter a model name to search." }
        val url = "https://huggingface.co/api/models?search=${Uri.encode(trimmed)}&filter=gguf&limit=12&full=true&sort=downloads&direction=-1"
        val results = readJsonArray(url)
        (0 until results.length()).mapNotNull { index ->
            val item = results.optJSONObject(index) ?: return@mapNotNull null
            if (item.opt("gated") != false) return@mapNotNull null
            val id = item.optString("id").trim()
            val sha = item.optString("sha").trim()
            if (id.isBlank() || sha.isBlank()) return@mapNotNull null
            val tags = item.optJSONArray("tags") ?: JSONArray()
            val license = (0 until tags.length())
                .asSequence()
                .map { tags.optString(it) }
                .firstOrNull { it.startsWith("license:", ignoreCase = true) }
                ?.substringAfter(':')
                ?.replace('-', ' ')
                ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
                ?: "Check model card"
            HubModel(
                id = id,
                sha = sha,
                downloads = item.optLong("downloads"),
                likes = item.optLong("likes"),
                license = license,
            )
        }
    }

    suspend fun listFiles(model: HubModel): List<HubModelFile> = withContext(Dispatchers.IO) {
        val url = "https://huggingface.co/api/models/${model.id}/tree/${model.sha}?recursive=true&limit=100"
        val entries = readJsonArray(url)
        (0 until entries.length()).mapNotNull { index ->
            val item = entries.optJSONObject(index) ?: return@mapNotNull null
            val path = item.optString("path")
            if (!path.endsWith(".gguf", ignoreCase = true)) return@mapNotNull null
            val lower = path.lowercase(Locale.US)
            if ("mmproj" in lower || "imatrix" in lower) return@mapNotNull null
            HubModelFile(path = path, sizeBytes = item.optLong("size"))
        }.sortedWith(compareBy<HubModelFile> { quantizationPriority(it.path) }.thenBy { it.path.lowercase(Locale.US) })
    }

    fun toModelSpec(model: HubModel, file: HubModelFile): ModelSpec {
        val baseName = file.path.substringAfterLast('/')
        val fileName = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(72)
        val stableId = "hf:${model.id}:${file.path}"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(stableId.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(Locale.US, it) }
        val downloadPath = file.path.split('/').joinToString("/") { Uri.encode(it) }
        val repoPath = model.id.split('/').joinToString("/") { Uri.encode(it) }
        val memoryWarning = when {
            file.sizeBytes >= 4_500_000_000L -> "Very large model: this file is over 4.5 GB and may exceed available tablet memory even after it downloads."
            file.sizeBytes >= 3_500_000_000L -> "Large model: check free storage and available RAM before loading it."
            else -> null
        }
        val contextSize = when {
            file.sizeBytes >= 4_500_000_000L -> 2048
            file.sizeBytes >= 3_500_000_000L -> 3072
            else -> 4096
        }
        return ModelSpec(
            id = stableId,
            name = "${model.id.substringAfterLast('/')} · $baseName",
            tier = "HUGGING FACE · GGUF",
            kind = ModelKind.TEXT,
            description = "Public GGUF from Hugging Face. Review the model card and license before loading.",
            modelFile = "hf-${digest.take(16)}-$fileName",
            modelUrl = "https://huggingface.co/$repoPath/resolve/${model.sha}/$downloadPath?download=true",
            modelBytes = file.sizeBytes,
            license = model.license,
            sourceUrl = "https://huggingface.co/${model.id}",
            memoryWarning = memoryWarning,
            contextSize = contextSize,
        )
    }

    private fun readJsonArray(address: String): JSONArray {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Fusion-Android/0.1")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val message = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException("Hugging Face search failed (HTTP $code)${if (message.isBlank()) "." else ": $message"}")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return JSONArray(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun quantizationPriority(path: String): Int {
        val name = path.substringAfterLast('/').uppercase(Locale.US)
        val preferred = listOf("Q4_K_M", "Q4_K_S", "Q4_0", "IQ4", "Q5_K_M", "Q5_K_S", "Q5_0", "Q6_K", "Q8_0")
        return preferred.indexOfFirst { it in name }.let { if (it < 0) preferred.size else it }
    }
}
