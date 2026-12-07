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

data class ChatConversation(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New chat",
    val messages: List<ChatMessage> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
)

object ChatStore {
    private const val PREFS = "fusion-local"
    private const val LEGACY_HISTORY = "chat-history-v1"
    private const val CONVERSATIONS = "chat-conversations-v1"

    fun readAll(context: Context): List<ChatConversation> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getString(CONVERSATIONS, null)
        if (!stored.isNullOrBlank()) {
            val parsed = runCatching {
                val array = JSONArray(stored)
                (0 until array.length()).mapNotNull { index ->
                    val item = array.optJSONObject(index) ?: return@mapNotNull null
                    val messages = readMessages(item.optJSONArray("messages") ?: JSONArray())
                    ChatConversation(
                        id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = item.optString("title").ifBlank { titleFor(messages) },
                        messages = messages,
                        updatedAt = item.optLong("updatedAt", 0L),
                    )
                }.sortedByDescending { it.updatedAt }
            }.getOrNull()
            if (parsed != null) {
                val cleaned = parsed.map { conversation ->
                    conversation.copy(
                        title = titleFor(conversation.messages).takeIf { conversation.messages.isNotEmpty() } ?: conversation.title,
                        messages = conversation.messages.map { message ->
                            if (message.role == "assistant") message.copy(text = AssistantResponseSanitizer.sanitize(message.text)) else message
                        },
                    )
                }
                if (cleaned != parsed) writeAll(context, cleaned)
                return cleaned
            }
        }

        val legacyMessages = runCatching {
            val data = prefs.getString(LEGACY_HISTORY, "[]") ?: "[]"
            readMessages(JSONArray(data)).map { message ->
                if (message.role == "assistant") message.copy(text = AssistantResponseSanitizer.sanitize(message.text)) else message
            }
        }.getOrDefault(emptyList())
        if (legacyMessages.isEmpty()) return emptyList()

        val migrated = ChatConversation(
            id = "migrated-${UUID.randomUUID()}",
            title = titleFor(legacyMessages),
            messages = legacyMessages,
            updatedAt = System.currentTimeMillis(),
        )
        writeAll(context, listOf(migrated))
        return listOf(migrated)
    }

    fun writeAll(context: Context, conversations: List<ChatConversation>) {
        val array = JSONArray()
        conversations.sortedByDescending { it.updatedAt }.take(100).forEach { conversation ->
            val messages = JSONArray()
            conversation.messages.takeLast(50).forEach { message ->
                val sources = JSONArray()
                message.sources.filter { it.consulted }.forEach { source ->
                    sources.put(
                        JSONObject()
                            .put("title", source.title)
                            .put("url", source.url)
                            .put("snippet", source.snippet)
                            .put("consulted", true),
                    )
                }
                messages.put(
                    JSONObject()
                        .put("id", message.id)
                        .put("role", message.role)
                        .put("text", if (message.role == "assistant") AssistantResponseSanitizer.sanitize(message.text) else message.text)
                        .put("sources", sources),
                )
            }
            array.put(
                JSONObject()
                    .put("id", conversation.id)
                    .put("title", titleFor(conversation.messages).takeIf { conversation.messages.isNotEmpty() } ?: conversation.title)
                    .put("updatedAt", conversation.updatedAt)
                    .put("messages", messages),
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(CONVERSATIONS, array.toString()).apply()
    }

    fun titleFor(messages: List<ChatMessage>): String {
        val firstUserText = messages.firstOrNull { it.role == "user" }?.text.orEmpty()
        val candidate = if (firstUserText.startsWith("Image:")) firstUserText.substringAfter('\n', "Image question") else firstUserText
        val title = candidate.lineSequence().firstOrNull().orEmpty().replace(Regex("\\s+"), " ").trim()
        if (title.isBlank()) return "New chat"
        return if (title.length > 36) title.take(33).trimEnd() + "…" else title
    }

    private fun readMessages(array: JSONArray): List<ChatMessage> = (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val sourceArray = item.optJSONArray("sources") ?: JSONArray()
        val sources = (0 until sourceArray.length()).mapNotNull { i ->
            val source = sourceArray.optJSONObject(i) ?: return@mapNotNull null
            if (!source.optBoolean("consulted", false)) return@mapNotNull null
            WebSource(
                title = source.optString("title"),
                url = source.optString("url"),
                snippet = source.optString("snippet"),
                consulted = true,
            )
        }
        ChatMessage(
            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
            role = item.optString("role", "assistant"),
            text = item.optString("text"),
            sources = sources,
        )
    }
}
