package com.atlas.fusion

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String,
    val text: String,
    val sources: List<WebSource> = emptyList(),
)

object ChatStore {
    private const val PREFS = "fusion-local"
    private const val HISTORY = "chat-history-v1"

    fun read(context: Context): List<ChatMessage> = try {
        val data = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(HISTORY, "[]") ?: "[]"
        val array = JSONArray(data)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val sourceArray = item.optJSONArray("sources") ?: JSONArray()
            val sources = (0 until sourceArray.length()).mapNotNull { i ->
                val source = sourceArray.optJSONObject(i) ?: return@mapNotNull null
                WebSource(source.optString("title"), source.optString("url"), source.optString("snippet"))
            }
            ChatMessage(
                id = item.optString("id", UUID.randomUUID().toString()),
                role = item.optString("role", "assistant"),
                text = item.optString("text"),
                sources = sources,
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun write(context: Context, messages: List<ChatMessage>) {
        val array = JSONArray()
        messages.takeLast(50).forEach { message ->
            val sourceArray = JSONArray()
            message.sources.forEach { source ->
                sourceArray.put(JSONObject().put("title", source.title).put("url", source.url).put("snippet", source.snippet))
            }
            array.put(JSONObject()
                .put("id", message.id)
                .put("role", message.role)
                .put("text", message.text)
                .put("sources", sourceArray))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(HISTORY, array.toString()).apply()
    }
}
