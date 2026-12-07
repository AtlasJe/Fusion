package com.atlas.fusion

import org.junit.Assert.assertEquals
import org.junit.Test

class AssistantTextTest {
    @Test
    fun hidesThinkingBlockAndKeepsFinalAnswer() {
        assertEquals(
            "\nLa respuesta final.",
            AssistantResponseSanitizer.sanitize("<think>razonamiento privado</think>\nLa respuesta final."),
        )
    }

    @Test
    fun hidesAnalysisAndOpenBlocks() {
        assertEquals(
            "Respuesta visible.",
            AssistantResponseSanitizer.sanitize("<analysis>pasos internos</analysis><open>contenido privado</open>Respuesta visible."),
        )
    }

    @Test
    fun filtersTagsSplitAcrossStreamingChunks() {
        val filter = ThinkingTagFilter()
        val visible = buildString {
            append(filter.append("Hola <thi"))
            append(filter.append("nk>secreto"))
            append(filter.append(" interno</thi"))
            append(filter.append("nk>Respuesta"))
            append(filter.finish())
        }
        assertEquals("Hola Respuesta", visible)
    }

    @Test
    fun filtersAnalysisAndOpenTagsSplitAcrossStreamingChunks() {
        val filter = ThinkingTagFilter()
        val visible = buildString {
            append(filter.append("Inicio <anal"))
            append(filter.append("ysis>privado</anal"))
            append(filter.append("ysis> <op"))
            append(filter.append("en>oculto</open> Final"))
            append(filter.finish())
        }
        assertEquals("Inicio   Final", visible)
    }

    @Test
    fun supportsCaseInsensitiveTagsAndAttributes() {
        assertEquals(
            "Final",
            AssistantResponseSanitizer.sanitize("<THINK type=\"analysis\">privado</THINK>Final"),
        )
    }

    @Test
    fun hidesUnclosedThinkingBlockAndRemovesStrayClosingTag() {
        assertEquals("Visible ", AssistantResponseSanitizer.sanitize("Visible </think><think>privado sin cierre"))
    }

    @Test
    fun doesNotTreatLongerWordsAsThinkingTags() {
        assertEquals("Use <thinker> as an example.", AssistantResponseSanitizer.sanitize("Use <thinker> as an example."))
    }

    @Test
    fun formatsHeadingsListsEmphasisAndCodeBlocks() {
        val formatted = formatAssistantMessage("# Título\n\n**Negrita** y `código`\n- Punto\n```kotlin\nval ok = true\n```")
        assertEquals("Título\n\nNegrita y código\n• Punto\nval ok = true\n", formatted.text)
    }
}
