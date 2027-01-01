package com.nova.aiassistant.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class WebAnswer(
    val title: String,
    val summary: String,
    val source: String,
    val url: String,
    val retrievedAt: String = SimpleDateFormat("d MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
)

/**
 * Smart online lookup with:
 * 1) Conversational intent guard (NEVER calls Wikipedia for greetings/small talk like "hello kya hal chal")
 * 2) Strict relevance verification (rejects unrelated articles like Asha Bhosle songs for unrelated input!)
 * 3) Real clickable source URLs and retrieval timestamps (zero fake citations).
 */
class WebSearchHelper {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    private val conversationalStopwords = setOf(
        "hi", "hii", "hiii", "hello", "helo", "hey", "namaste", "hlo", "good", "morning",
        "evening", "night", "afternoon", "kya", "haal", "hal", "chal", "kaise", "kaisa",
        "kaisi", "ho", "hai", "hain", "hoon", "hu", "tum", "aap", "main", "mera", "meri",
        "mere", "theek", "thik", "badhiya", "badiya", "mast", "bhai", "dost", "yaar", "bro",
        "thanks", "thank", "you", "shukriya", "ok", "okay", "bye", "haan", "ha", "nahi", "na",
        "sun", "suno", "bata", "batao", "bta", "kar", "karo", "kr", "kro", "raha", "rahi", "rahe",
        "how", "are", "what", "who", "is", "the", "me", "please", "tell", "about", "up", "doing",
        "kuch", "aur", "ab", "toh", "fir", "phir", "ka", "ki", "ke", "ko", "se", "mein", "mai"
    )

    /**
     * Returns true ONLY if the input contains substantive informational topic keywords
     * worth querying on the web. Prevents greeting -> Wikipedia garbage results!
     */
    fun isSearchWorthy(rawInput: String): Boolean {
        val tokens = tokenize(rawInput)
        if (tokens.isEmpty()) return false
        val meaningful = tokens.filterNot { it in conversationalStopwords || it.length <= 1 }
        return meaningful.isNotEmpty()
    }

    suspend fun lookup(rawQuery: String, forceSearch: Boolean = false): WebAnswer? =
        withContext(Dispatchers.IO) {
            // Explicit Web Search must not override the conversational-intent guard.
            if (!isSearchWorthy(rawQuery)) return@withContext null
            val query = cleanQuery(rawQuery)
            if (query.isBlank()) return@withContext null

            val meaningfulTokens = tokenize(query)
                .filterNot { it in conversationalStopwords || it.length <= 2 }
                .ifEmpty { tokenize(query).filter { it.length > 1 } }

            // 1. DuckDuckGo Instant Answer API
            runCatching { queryDuckDuckGo(query) }.getOrNull()
                ?.takeIf { isRelevant(it, meaningfulTokens) }
                ?.let { return@withContext it }

            // Wikipedia is a fallback reference only in an explicitly selected search/research mode.
            // Ordinary Smart chat must not silently turn every informational phrase into a Wikipedia lookup.
            if (forceSearch) {
                runCatching { queryWikipedia(query, meaningfulTokens) }.getOrNull()
                    ?.takeIf { isRelevant(it, meaningfulTokens) }
                    ?.let { return@withContext it }
            }

            null
        }

    private fun tokenize(text: String): List<String> =
        text.lowercase(Locale.getDefault())
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }

    /**
     * Rejects unrelated Wikipedia/DDG results (fixes root cause of "hello kya hal chal" -> "Asha Bhosle").
     */
    private fun isRelevant(answer: WebAnswer, queryTokens: List<String>): Boolean {
        if (queryTokens.isEmpty()) return false
        val haystack = (answer.title + " " + answer.summary).lowercase(Locale.getDefault())
        val matched = queryTokens.count { token ->
            Regex("""\b${Regex.escape(token)}""").containsMatchIn(haystack)
        }
        val required = if (queryTokens.size == 1) 1 else ((queryTokens.size + 1) / 2).coerceAtLeast(1)
        return matched >= required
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

    private fun queryWikipedia(query: String, meaningfulTokens: List<String>): WebAnswer? {
        if (meaningfulTokens.isEmpty()) return null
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
