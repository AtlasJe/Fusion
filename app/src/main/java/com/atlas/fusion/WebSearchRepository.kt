package com.atlas.fusion

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup

data class WebSource(val title: String, val url: String, val snippet: String)

object WebSearchRepository {
    suspend fun search(query: String, limit: Int = 5): List<WebSource> = withContext(Dispatchers.IO) {
        val encoded = Uri.encode(query.trim())
        val document = Jsoup.connect("https://html.duckduckgo.com/html/?q=$encoded")
            .userAgent("Mozilla/5.0 (Linux; Android 16; Fusion/0.1) AppleWebKit/537.36 Chrome/130 Mobile Safari/537.36")
            .referrer("https://duckduckgo.com/")
            .timeout(18_000)
            .get()
        document.select(".result, [data-testid=result]")
            .mapNotNull { result ->
                val link = result.selectFirst("a.result__a, a[data-testid=result-title-a]") ?: return@mapNotNull null
                val title = link.text().trim()
                val url = unwrap(link.attr("href")).trim()
                if (title.isBlank() || !url.startsWith("https://") && !url.startsWith("http://")) return@mapNotNull null
                val snippet = result.selectFirst(".result__snippet, [data-result=snippet]")?.text()?.trim().orEmpty()
                WebSource(title, url, snippet)
            }
            .distinctBy { it.url }
            .take(limit)
    }

    private fun unwrap(raw: String): String {
        return try {
            val uri = Uri.parse(raw)
            val redirect = uri.getQueryParameter("uddg")
            if (!redirect.isNullOrBlank()) redirect else raw
        } catch (_: Exception) {
            raw
        }
    }
}
