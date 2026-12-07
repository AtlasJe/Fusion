package com.atlas.fusion

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.util.Locale

/** Search results exposed to the model/UI are pages whose content Fusion successfully fetched. */
data class WebSource(val title: String, val url: String, val snippet: String, val consulted: Boolean = false)

object WebSearchRepository {
    suspend fun search(query: String, limit: Int = 5): List<WebSource> = withContext(Dispatchers.IO) {
        val encoded = Uri.encode(query.trim())
        val resultsPage = Jsoup.connect("https://html.duckduckgo.com/html/?q=$encoded")
            .userAgent("Mozilla/5.0 (Linux; Android 16; Fusion/0.1) AppleWebKit/537.36 Chrome/130 Mobile Safari/537.36")
            .referrer("https://duckduckgo.com/")
            .timeout(18_000)
            .get()
        val candidates = resultsPage.select(".result, [data-testid=result]")
            .mapNotNull { result ->
                val link = result.selectFirst("a.result__a, a[data-testid=result-title-a]") ?: return@mapNotNull null
                val title = link.text().trim()
                val url = unwrap(link.attr("href")).trim()
                if (title.isBlank() || !isWebUrl(url)) return@mapNotNull null
                WebSource(title, url, "")
            }
            .distinctBy { it.url }
            .take((limit * 3).coerceAtMost(15))

        coroutineScope {
            candidates.map { candidate ->
                async(Dispatchers.IO) { consult(candidate) }
            }.awaitAll()
        }
            .filterNotNull()
            .distinctBy { it.url }
            .take(limit)
    }

    private fun consult(candidate: WebSource): WebSource? {
        return try {
            val page = Jsoup.connect(candidate.url)
                .userAgent("Mozilla/5.0 (Linux; Android 16; Fusion/0.1) AppleWebKit/537.36 Chrome/130 Mobile Safari/537.36")
                .timeout(10_000)
                .maxBodySize(2_500_000)
                .followRedirects(true)
                .get()
            val finalUrl = page.location().ifBlank { candidate.url }
            if (!isWebUrl(finalUrl)) return null
            val body = page.body() ?: return null
            body.select("script, style, noscript, svg, nav, header, footer, aside, form, button").remove()
            val content = body.text().replace(Regex("\\s+"), " ").trim()
            if (content.length < 120) return null
            WebSource(candidate.title, finalUrl, content.take(2_200), consulted = true)
        } catch (_: Exception) {
            null
        }
    }

    private fun isWebUrl(address: String): Boolean {
        return try {
            val uri = Uri.parse(address)
            val host = uri.host?.lowercase(Locale.US) ?: return false
            uri.scheme in listOf("https", "http") &&
                host.isNotBlank() &&
                host != "localhost" &&
                host != "127.0.0.1" &&
                host != "::1" &&
                !host.endsWith(".local")
        } catch (_: Exception) {
            false
        }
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
