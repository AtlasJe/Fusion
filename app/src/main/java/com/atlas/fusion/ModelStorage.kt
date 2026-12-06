package com.atlas.fusion

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers

class ModelStorage(private val context: Context) {
    private val modelDir = File(context.filesDir, "models").apply { mkdirs() }

    suspend fun download(spec: ModelSpec, progress: (String, Long, Long) -> Unit) = withContext(Dispatchers.IO) {
        require(!spec.localOnly) { "This model is already stored locally." }
        val total = spec.totalBytes.coerceAtLeast(1L)
        var finished = 0L
        downloadComponent(spec.modelUrl ?: error("Missing model URL"), File(modelDir, spec.modelFile), spec.modelBytes) { done ->
            progress(spec.modelFile, finished + done, total)
        }
        finished += spec.modelBytes
        if (spec.mmprojFile != null && spec.mmprojUrl != null) {
            downloadComponent(spec.mmprojUrl, File(modelDir, spec.mmprojFile), spec.mmprojBytes) { done ->
                progress(spec.mmprojFile, finished + done, total)
            }
            finished += spec.mmprojBytes
        }
        progress("Complete", total, total)
    }

    private suspend fun downloadComponent(url: String, destination: File, expectedBytes: Long, progress: (Long) -> Unit) {
        if (destination.isFile && (expectedBytes <= 0 || destination.length() >= expectedBytes)) {
            progress(expectedBytes.coerceAtLeast(destination.length()))
            return
        }
        val partial = File(destination.parentFile, destination.name + ".part")
        var existing = partial.length()
        var connection = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 25_000
            readTimeout = 90_000
            useCaches = false
            setRequestProperty("User-Agent", "Fusion-Android/0.1")
            if (existing > 0L) setRequestProperty("Range", "bytes=$existing-")
        }
        try {
            connection.connect()
            var code = connection.responseCode
            if (code == 416) {
                if (expectedBytes > 0 && existing >= expectedBytes) {
                    partial.renameTo(destination)
                    progress(expectedBytes)
                    return
                }
                partial.delete()
                existing = 0L
                connection.disconnect()
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 25_000
                    readTimeout = 90_000
                    useCaches = false
                    setRequestProperty("User-Agent", "Fusion-Android/0.1")
                }
                connection.connect()
                code = connection.responseCode
            }
            if (code !in 200..299) throw IllegalStateException("Download failed (HTTP $code). Check your connection and try again.")
            val append = code == HttpURLConnection.HTTP_PARTIAL && existing > 0L
            if (!append) existing = 0L
            val reportedLength = connection.getHeaderFieldLong("Content-Length", -1L)
            val totalSize = when {
                expectedBytes > 0L -> expectedBytes
                reportedLength > 0L -> existing + reportedLength
                else -> -1L
            }
            val output = FileOutputStream(partial, append)
            connection.inputStream.use { input ->
                output.use { out ->
                    val buffer = ByteArray(1024 * 1024)
                    var current = existing
                    var lastUpdate = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        out.write(buffer, 0, count)
                        current += count
                        val now = System.currentTimeMillis()
                        if (now - lastUpdate > 180L) {
                            progress(current)
                            lastUpdate = now
                        }
                    }
                    out.fd.sync()
                }
            }
            if (expectedBytes > 0L && partial.length() != expectedBytes) {
                throw IllegalStateException("Downloaded ${formatBytes(partial.length())}, expected ${formatBytes(expectedBytes)}. Try again to resume the download.")
            }
            if (totalSize > 0L && expectedBytes <= 0L && partial.length() < totalSize) {
                throw IllegalStateException("The model download ended early. Try again to resume it.")
            }
            if (destination.exists()) destination.delete()
            if (!partial.renameTo(destination)) {
                partial.copyTo(destination, overwrite = true)
                partial.delete()
            }
            progress(destination.length())
        } finally {
            connection.disconnect()
        }
    }

    suspend fun importGguf(resolver: ContentResolver, uri: Uri): File = withContext(Dispatchers.IO) {
        val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "model.gguf"
        require(displayName.lowercase(Locale.US).endsWith(".gguf")) { "Choose a .gguf model file." }
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(100)
        val destination = File(modelDir, "custom-${System.currentTimeMillis()}-$safeName")
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destination).use { output ->
                input.copyTo(output, 1024 * 1024)
                output.fd.sync()
            }
        } ?: error("Could not open the selected model file.")
        require(destination.length() > 1024L) { "The selected file is too small to be a GGUF model." }
        destination
    }

    fun deleteImported(fileName: String): Boolean {
        if (!fileName.startsWith("custom-") || fileName.contains("/")) return false
        return File(modelDir, fileName).delete()
    }
}
