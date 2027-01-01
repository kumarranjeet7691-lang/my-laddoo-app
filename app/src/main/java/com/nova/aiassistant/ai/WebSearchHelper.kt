package com.nova.aiassistant.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WebAnswer(
    val title: String,
    val summary: String,
    val source: String,
    val url: String
)

/**
 * Free, no-API-key online lookup using DuckDuckGo Instant Answer + Wikipedia API.
 * Ensures My Laddoo can answer & search online even before the user enters an AI API key.
 */
class WebSearchHelper {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun lookup(rawQuery: String): WebAnswer? = withContext(Dispatchers.IO) {
        val query = cleanQuery(rawQuery)
        if (query.isBlank()) return@withContext null

        // 1. Try DuckDuckGo Instant Answer API first
        runCatching { queryDuckDuckGo(query) }.getOrNull()?.let { return@withContext it }

        // 2. Fallback to Wikipedia Search + Summary API
        runCatching { queryWikipedia(query) }.getOrNull()?.let { return@withContext it }

        null
    }

    private fun cleanQuery(raw: String): String {
        return raw.trim()
            .replace(Regex("(?i)^(google|search|find|lookup|dhundo|dhundho|batao)\\s+(karo|kro|for|pe|par)?\\s*"), "")
            .replace(Regex("(?i)\\s+(search karo|search kro|google karo|ke bare mein batao|ke baare mein batao|kaun hai|kya hai|kya hota hai)$"), "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun queryDuckDuckGo(query: String): WebAnswer? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
        val req = Request.Builder()
            .url(url)
            .addHeader("User-Agent", "MyLaddooAndroidApp/1.0")
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            val json = JSONObject(body)

            val abstract = json.optString("AbstractText").trim()
            if (abstract.isNotBlank()) {
                return WebAnswer(
                    title = json.optString("Heading").ifBlank { query },
                    summary = abstract,
                    source = json.optString("AbstractSource").ifBlank { "DuckDuckGo" },
                    url = json.optString("AbstractURL").ifBlank { "https://duckduckgo.com/?q=$encoded" }
                )
            }

            val answer = json.optString("Answer").trim()
            if (answer.isNotBlank()) {
                return WebAnswer(
                    title = query,
                    summary = answer,
                    source = "DuckDuckGo",
                    url = "https://duckduckgo.com/?q=$encoded"
                )
            }

            val topics = json.optJSONArray("RelatedTopics")
            if (topics != null && topics.length() > 0) {
                val first = topics.optJSONObject(0)
                val text = first?.optString("Text").orEmpty().trim()
                val firstUrl = first?.optString("FirstURL").orEmpty()
                if (text.isNotBlank()) {
                    return WebAnswer(
                        title = query,
                        summary = text,
                        source = "DuckDuckGo",
                        url = firstUrl.ifBlank { "https://duckduckgo.com/?q=$encoded" }
                    )
                }
            }
            return null
        }
    }

    private fun queryWikipedia(query: String): WebAnswer? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val searchUrl =
            "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&format=json&srlimit=1"
        val searchReq = Request.Builder()
            .url(searchUrl)
            .addHeader("User-Agent", "MyLaddooAndroidApp/1.0 (Android)")
            .build()

        val pageTitle = httpClient.newCall(searchReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val json = JSONObject(resp.body?.string().orEmpty())
            val results = json.optJSONObject("query")?.optJSONArray("search") ?: return null
            if (results.length() == 0) return null
            results.optJSONObject(0)?.optString("title").orEmpty()
        }

        if (pageTitle.isBlank()) return null

        val encodedTitle = URLEncoder.encode(pageTitle.replace(" ", "_"), "UTF-8")
        val summaryUrl = "https://en.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
        val summaryReq = Request.Builder()
            .url(summaryUrl)
            .addHeader("User-Agent", "MyLaddooAndroidApp/1.0 (Android)")
            .build()

        httpClient.newCall(summaryReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val json = JSONObject(resp.body?.string().orEmpty())
            val extract = json.optString("extract").trim()
            if (extract.isBlank()) return null
            val pageUrl = json.optJSONObject("content_urls")
                ?.optJSONObject("desktop")
                ?.optString("page")
                .orEmpty()
                .ifBlank { "https://en.wikipedia.org/wiki/$encodedTitle" }

            return WebAnswer(
                title = json.optString("title").ifBlank { pageTitle },
                summary = extract,
                source = "Wikipedia",
                url = pageUrl
            )
        }
    }
}
