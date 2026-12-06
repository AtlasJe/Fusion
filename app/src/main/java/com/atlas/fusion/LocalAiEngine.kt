package com.atlas.fusion

import com.llamatik.core.platform.GenStream
import com.llamatik.core.platform.LlamaBridge
import com.llamatik.core.platform.MultimodalBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

object LocalAiEngine {
    suspend fun loadText(modelPath: String, contextSize: Int): Boolean = withContext(Dispatchers.IO) {
        MultimodalBridge.release()
        LlamaBridge.shutdown()
        LlamaBridge.updateGenerateParams(
            temperature = 0.7f,
            maxTokens = 512,
            topP = 0.85f,
            topK = 40,
            repeatPenalty = 1.08f,
            contextLength = contextSize,
            numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
            useMmap = true,
            flashAttention = false,
            batchSize = 512,
            gpuLayers = 0,
        )
        LlamaBridge.initGenerateModel(modelPath)
    }

    suspend fun loadVision(modelPath: String, mmprojPath: String): Boolean = withContext(Dispatchers.IO) {
        LlamaBridge.shutdown()
        MultimodalBridge.release()
        MultimodalBridge.initModel(modelPath, mmprojPath)
    }

    fun generate(system: String, context: String, user: String): Flow<String> = callbackFlow {
        val worker = launch(Dispatchers.IO) {
            try {
                LlamaBridge.generateWithContextStream(
                    system,
                    context,
                    user,
                    onDelta = { token -> trySend(token) },
                    onDone = { close() },
                    onError = { message -> close(IllegalStateException(message)) },
                )
                close()
            } catch (error: Throwable) {
                close(error)
            }
        }
        awaitClose {
            if (worker.isActive) {
                LlamaBridge.nativeCancelGenerate()
                worker.cancel()
            }
        }
    }

    fun analyzeImage(imageBytes: ByteArray, prompt: String): Flow<String> = callbackFlow {
        val worker = launch(Dispatchers.IO) {
            try {
                MultimodalBridge.analyzeImageBytesStream(imageBytes, prompt, object : GenStream {
                    override fun onDelta(text: String) { trySend(text) }
                    override fun onComplete() { close() }
                    override fun onError(message: String) { close(IllegalStateException(message)) }
                })
                close()
            } catch (error: Throwable) {
                close(error)
            }
        }
        awaitClose {
            if (worker.isActive) {
                MultimodalBridge.cancelAnalysis()
                worker.cancel()
            }
        }
    }

    suspend fun shutdown() = withContext(Dispatchers.IO) {
        LlamaBridge.shutdown()
        MultimodalBridge.release()
    }
}
