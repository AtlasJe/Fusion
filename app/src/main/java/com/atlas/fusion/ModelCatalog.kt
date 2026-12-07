package com.atlas.fusion

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class ModelKind { TEXT, VISION }

data class ModelSpec(
    val id: String,
    val name: String,
    val tier: String,
    val kind: ModelKind,
    val description: String,
    val modelFile: String,
    val modelUrl: String? = null,
    val modelBytes: Long = 0L,
    val mmprojFile: String? = null,
    val mmprojUrl: String? = null,
    val mmprojBytes: Long = 0L,
    val license: String = "Apache-2.0",
    val sourceUrl: String = "https://huggingface.co/Qwen",
    val localOnly: Boolean = false,
    val memoryWarning: String? = null,
    val contextSize: Int = 4096,
) {
    val totalBytes: Long get() = modelBytes + mmprojBytes
}

object ModelCatalog {
    val builtIn: List<ModelSpec> = listOf(
        ModelSpec(
            id = "qwen3-1.7b-q4",
            name = "Qwen3 1.7B Instruct · Q4_K_M",
            tier = "LOW",
            kind = ModelKind.TEXT,
            description = "Fast, compact chat and lightweight code help. Good starting model for an 8 GB tablet.",
            modelFile = "Qwen3-1.7B-Q4_K_M.gguf",
            modelUrl = "https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf",
            modelBytes = 1_107_409_472L,
            sourceUrl = "https://huggingface.co/unsloth/Qwen3-1.7B-GGUF",
        ),
        ModelSpec(
            id = "qwen3-4b-q4",
            name = "Qwen3 4B Instruct · Q4_K_M",
            tier = "MEDIUM · RECOMMENDED",
            kind = ModelKind.TEXT,
            description = "Stronger reasoning and code quality while staying practical on a tablet.",
            modelFile = "Qwen3-4B-Q4_K_M.gguf",
            modelUrl = "https://huggingface.co/Qwen/Qwen3-4B-GGUF/resolve/main/Qwen3-4B-Q4_K_M.gguf",
            modelBytes = 2_497_280_256L,
            sourceUrl = "https://huggingface.co/Qwen/Qwen3-4B-GGUF",
        ),
        ModelSpec(
            id = "qwen3-8b-q4",
            name = "Qwen3 8B Instruct · Q4_K_M",
            tier = "HIGH · HEAVY",
            kind = ModelKind.TEXT,
            description = "Best text/code quality in this starter catalog. Uses about 5 GB just for the model file.",
            modelFile = "Qwen3-8B-Q4_K_M.gguf",
            modelUrl = "https://huggingface.co/Qwen/Qwen3-8B-GGUF/resolve/main/Qwen3-8B-Q4_K_M.gguf",
            modelBytes = 5_027_783_488L,
            sourceUrl = "https://huggingface.co/Qwen/Qwen3-8B-GGUF",
            memoryWarning = "Large model: the file is about 5.0 GB, and inference needs extra RAM for context and buffers. On an 8 GB tablet it may be slow or be closed by Android. Close other apps and keep the context short.",
            contextSize = 2048,
        ),
        ModelSpec(
            id = "qwen3-vl-2b-q4",
            name = "Qwen3-VL 2B Instruct · Vision",
            tier = "VISION",
            kind = ModelKind.VISION,
            description = "Offline image understanding and OCR. Includes a matching Q8 vision projector.",
            modelFile = "Qwen3VL-2B-Instruct-Q4_K_M.gguf",
            modelUrl = "https://huggingface.co/Qwen/Qwen3-VL-2B-Instruct-GGUF/resolve/main/Qwen3VL-2B-Instruct-Q4_K_M.gguf",
            modelBytes = 1_107_409_952L,
            mmprojFile = "mmproj-Qwen3VL-2B-Instruct-Q8_0.gguf",
            mmprojUrl = "https://huggingface.co/Qwen/Qwen3-VL-2B-Instruct-GGUF/resolve/main/mmproj-Qwen3VL-2B-Instruct-Q8_0.gguf",
            mmprojBytes = 445_053_216L,
            sourceUrl = "https://huggingface.co/Qwen/Qwen3-VL-2B-Instruct-GGUF",
        ),
    )

    private const val PREFS = "fusion-local"
    private const val REMOTE_MODELS = "remote-models-v1"

    fun list(context: Context): List<ModelSpec> = builtIn + remote(context) + imported(context)

    fun remote(context: Context): List<ModelSpec> = try {
        val data = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(REMOTE_MODELS, "[]") ?: "[]"
        val array = JSONArray(data)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            ModelSpec(
                id = item.optString("id"),
                name = item.optString("name"),
                tier = item.optString("tier", "HUGGING FACE · GGUF"),
                kind = ModelKind.TEXT,
                description = item.optString("description"),
                modelFile = item.optString("modelFile"),
                modelUrl = item.optString("modelUrl").takeIf { it.isNotBlank() },
                modelBytes = item.optLong("modelBytes"),
                license = item.optString("license", "Check model card"),
                sourceUrl = item.optString("sourceUrl"),
                localOnly = item.optBoolean("localOnly", false),
                memoryWarning = item.optString("memoryWarning").takeIf { it.isNotBlank() },
                contextSize = item.optInt("contextSize", 4096),
            ).takeIf { it.id.isNotBlank() && it.modelFile.isNotBlank() }
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun rememberRemote(context: Context, spec: ModelSpec) {
        val models = remote(context).associateBy { it.id }.toMutableMap()
        models[spec.id] = spec
        val array = JSONArray()
        models.values.forEach { model ->
            array.put(JSONObject()
                .put("id", model.id)
                .put("name", model.name)
                .put("tier", model.tier)
                .put("description", model.description)
                .put("modelFile", model.modelFile)
                .put("modelUrl", model.modelUrl)
                .put("modelBytes", model.modelBytes)
                .put("license", model.license)
                .put("sourceUrl", model.sourceUrl)
                .put("localOnly", model.localOnly)
                .put("memoryWarning", model.memoryWarning)
                .put("contextSize", model.contextSize))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(REMOTE_MODELS, array.toString()).apply()
    }

    fun imported(context: Context): List<ModelSpec> {
        val dir = File(context.filesDir, "models")
        return dir.listFiles()
            .orEmpty()
            .filter { it.isFile && it.name.startsWith("custom-") && it.extension.lowercase(Locale.US) == "gguf" }
            .sortedBy { it.name }
            .map { file ->
                val title = file.name.removePrefix("custom-").substringBeforeLast(".gguf")
                ModelSpec(
                    id = "custom:${file.name}",
                    name = title,
                    tier = "IMPORTED · TEXT",
                    kind = ModelKind.TEXT,
                    description = "User-imported GGUF model stored privately in this app.",
                    modelFile = file.name,
                    modelBytes = file.length(),
                    localOnly = true,
                    sourceUrl = "",
                    contextSize = 4096,
                )
            }
    }

    fun modelFile(context: Context, spec: ModelSpec): File = File(File(context.filesDir, "models"), spec.modelFile)

    fun mmprojFile(context: Context, spec: ModelSpec): File? = spec.mmprojFile?.let {
        File(File(context.filesDir, "models"), it)
    }

    fun isReady(context: Context, spec: ModelSpec): Boolean {
        val model = modelFile(context, spec)
        if (!model.isFile || model.length() < 1024L) return false
        val mmproj = mmprojFile(context, spec) ?: return true
        return mmproj.isFile && mmproj.length() >= 1024L
    }
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> String.format(Locale.US, "%.1f GB", bytes / 1_000_000_000.0)
    bytes >= 1_000_000L -> String.format(Locale.US, "%.0f MB", bytes / 1_000_000.0)
    else -> "$bytes B"
}
