package com.nova.aiassistant.ai

/**
 * Common search provider interface so Tavily, Brave Search, or a backend Cloud Run
 * search orchestrator can be swapped in cleanly without touching UI or ViewModel code.
 */
interface SearchProvider {
    val providerName: String
    suspend fun search(query: String, forceSearch: Boolean = false): WebAnswer?
}

class DefaultWebSearchProvider(
    private val helper: WebSearchHelper = WebSearchHelper()
) : SearchProvider {
    override val providerName: String = "DuckDuckGo / Wikipedia (Relevant-Verified)"
    override suspend fun search(query: String, forceSearch: Boolean): WebAnswer? =
        helper.lookup(query, forceSearch = forceSearch)
}
