package com.atlas.fusion

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Removes private model-reasoning blocks while tokens are still streaming to the UI. */
internal class ThinkingTagFilter {
    private val pending = StringBuilder()
    private var hiddenTag: String? = null

    fun append(chunk: String): String {
        pending.append(chunk)
        return consume(flush = false)
    }

    fun finish(): String = consume(flush = true)

    private fun consume(flush: Boolean): String {
        val visible = StringBuilder()
        while (pending.isNotEmpty()) {
            val current = pending.toString()
            val activeTag = hiddenTag
            if (activeTag != null) {
                val closing = "</$activeTag>"
                val close = current.indexOf(closing, ignoreCase = true)
                if (close >= 0) {
                    pending.delete(0, close + closing.length)
                    hiddenTag = null
                    continue
                }
                if (flush) {
                    pending.clear()
                    hiddenTag = null
                    break
                }
                val keep = longestPartialSuffix(current, closing)
                pending.delete(0, current.length - keep)
                break
            }

            val open = findOpenTag(current)
            val close = findClosingTag(current)
            if (close != null && (open == null || close.index < open.index)) {
                visible.append(current, 0, close.index)
                pending.delete(0, close.index + close.token.length)
                continue
            }

            if (open != null) {
                val afterName = open.index + open.prefix.length
                if (afterName == current.length) {
                    if (flush) {
                        visible.append(current, 0, open.index)
                        pending.clear()
                    } else {
                        visible.append(current, 0, open.index)
                        pending.delete(0, open.index)
                    }
                    break
                }
                val boundary = current[afterName]
                if (boundary != '>' && !boundary.isWhitespace() && boundary != '/') {
                    visible.append(current, 0, open.index + 1)
                    pending.delete(0, open.index + 1)
                    continue
                }
                val end = current.indexOf('>', afterName)
                if (end < 0) {
                    if (flush) {
                        visible.append(current, 0, open.index)
                        pending.clear()
                    } else {
                        visible.append(current, 0, open.index)
                        pending.delete(0, open.index)
                    }
                    break
                }
                visible.append(current, 0, open.index)
                pending.delete(0, end + 1)
                hiddenTag = open.name
                continue
            }

            if (flush) {
                val partial = longestPartialSuffixForAnyTag(current)
                visible.append(current, 0, current.length - partial)
                pending.clear()
                break
            }
            val keep = longestPartialSuffixForAnyTag(current)
            visible.append(current, 0, current.length - keep)
            pending.delete(0, current.length - keep)
            break
        }
        return visible.toString()
    }

    private data class OpenCandidate(val index: Int, val name: String, val prefix: String)
    private data class CloseCandidate(val index: Int, val token: String)

    private fun findOpenTag(text: String): OpenCandidate? {
        var best: OpenCandidate? = null
        for (name in HIDDEN_TAG_NAMES) {
            val prefix = "<$name"
            var index = text.indexOf(prefix, ignoreCase = true)
            while (index >= 0) {
                val afterName = index + prefix.length
                val boundary = text.getOrNull(afterName)
                if (boundary == null || boundary == '>' || boundary.isWhitespace() || boundary == '/') {
                    if (best == null || index < best.index) best = OpenCandidate(index, name, prefix)
                    break
                }
                index = text.indexOf(prefix, index + 1, ignoreCase = true)
            }
        }
        return best
    }

    private fun findClosingTag(text: String): CloseCandidate? = HIDDEN_TAG_NAMES
        .mapNotNull { name ->
            val token = "</$name>"
            val index = text.indexOf(token, ignoreCase = true)
            if (index < 0) null else CloseCandidate(index, token)
        }
        .minByOrNull { it.index }

    private fun longestPartialSuffixForAnyTag(text: String): Int = HIDDEN_TAG_NAMES
        .flatMap { listOf("<$it", "</$it>") }
        .maxOf { longestPartialSuffix(text, it) }

    private fun longestPartialSuffix(text: String, tag: String): Int {
        for (length in minOf(text.length, tag.length - 1) downTo 1) {
            if (text.regionMatches(text.length - length, tag, 0, length, ignoreCase = true)) return length
        }
        return 0
    }

    private companion object {
        val HIDDEN_TAG_NAMES = listOf("think", "analysis", "reasoning", "internal", "scratchpad", "open")
    }
}

internal object AssistantResponseSanitizer {
    fun sanitize(text: String): String {
        val filter = ThinkingTagFilter()
        return filter.append(text) + filter.finish()
    }
}

private val inlineMarkdown = Regex(
    """(\*\*|__)(.+?)\1|`([^`\n]+)`|(?<!\*)\*([^*\n]+)\*(?!\*)|(?<!_)_([^_\n]+)_(?!_)""",
)
private val headingMarkdown = Regex("^(#{1,6})\\s+(.*)$")
private val bulletMarkdown = Regex("^[-*]\\s+(.*)$")

/** Renders a small Markdown subset with clear formatting and no extra runtime dependency. */
internal fun formatAssistantMessage(rawText: String): AnnotatedString {
    val visibleText = AssistantResponseSanitizer.sanitize(rawText).ifBlank { "…" }
    val lines = visibleText.split('\n')
    return buildAnnotatedString {
        var insideCodeBlock = false
        lines.forEachIndexed { index, line ->
            val contentStart = line.indexOfFirst { !it.isWhitespace() }.let { if (it < 0) line.length else it }
            val indentation = line.substring(0, contentStart)
            val content = line.substring(contentStart)
            var fenceLine = false
            if (content.startsWith("```")) {
                insideCodeBlock = !insideCodeBlock
                fenceLine = true
            } else {
                append(indentation)
                val heading = headingMarkdown.matchEntire(content)
                when {
                    heading != null -> {
                        val size = when (heading.groupValues[1].length) {
                            1 -> 18
                            2 -> 16
                            else -> 15
                        }
                        pushStyle(SpanStyle(color = Color(0xFF91E9B9), fontWeight = FontWeight.Bold, fontSize = size.sp))
                        appendInlineMarkdown(heading.groupValues[2])
                        pop()
                    }
                    insideCodeBlock -> {
                        pushStyle(SpanStyle(color = Color(0xFFB8F0D0), background = Color(0xFF0A100D), fontFamily = FontFamily.Monospace))
                        append(content)
                        pop()
                    }
                    else -> {
                        val bullet = bulletMarkdown.matchEntire(content)
                        if (bullet != null) {
                            append("• ")
                            appendInlineMarkdown(bullet.groupValues[1])
                        } else {
                            appendInlineMarkdown(content)
                        }
                    }
                }
            }
            if (index < lines.lastIndex && !fenceLine) append('\n')
        }
    }
}

internal fun formatChatMessage(message: ChatMessage): AnnotatedString =
    if (message.role == "assistant") {
        formatAssistantMessage(message.text)
    } else {
        buildAnnotatedString { append(message.text.ifBlank { "…" }) }
    }

private fun AnnotatedString.Builder.appendInlineMarkdown(text: String) {
    var cursor = 0
    inlineMarkdown.findAll(text).forEach { match ->
        append(text, cursor, match.range.first)
        val bold = match.groups[2]
        val code = match.groups[3]
        val asteriskItalic = match.groups[4]
        val underscoreItalic = match.groups[5]
        when {
            bold != null -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(bold.value)
                pop()
            }
            code != null -> {
                pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = Color(0xFFB8F0D0), background = Color(0xFF0A100D)))
                append(code.value)
                pop()
            }
            asteriskItalic != null || underscoreItalic != null -> {
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                append((asteriskItalic ?: underscoreItalic)!!.value)
                pop()
            }
        }
        cursor = match.range.last + 1
    }
    append(text, cursor, text.length)
}
