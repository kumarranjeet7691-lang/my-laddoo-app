package com.nova.aiassistant

import com.nova.aiassistant.ai.ProviderCapabilityRegistry
import com.nova.aiassistant.ai.WebSearchHelper
import com.nova.aiassistant.data.AiProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated regression & contract tests run inside GitHub Actions before APK assembly.
 */
class SearchRelevanceRegressionTest {

    private val helper = WebSearchHelper()

    @Test
    fun greeting_helloKyaHalChal_mustNeverTriggerWebSearch() {
        assertFalse(helper.isSearchWorthy("hello kya hal chal"))
        assertFalse(helper.isSearchWorthy("hi"))
        assertFalse(helper.isSearchWorthy("namaste kaise ho bhai"))
        assertFalse(helper.isSearchWorthy("thanks yaar"))
        assertFalse(helper.isSearchWorthy("good morning dost"))
        assertFalse(helper.isSearchWorthy("hello bro how are you"))
        assertFalse(helper.isSearchWorthy("kya chal raha hai bhai"))
        assertFalse(helper.isSearchWorthy("aur bata kya haal hai"))
    }

    @Test
    fun factualQueries_shouldTriggerWebSearch() {
        assertTrue(helper.isSearchWorthy("Asha Bhosle ke songs batao"))
        assertTrue(helper.isSearchWorthy("SSC CGL 2027 notification"))
        assertTrue(helper.isSearchWorthy("Reserve Bank of India governor"))
        assertTrue(helper.isSearchWorthy("What is the capital of India?"))
    }

    @Test
    fun freeFirstProviderEnforcement_isAccurate() {
        assertTrue(AiProvider.GEMINI.isFreeTier)
        assertEquals("gemini-3.5-flash-lite", AiProvider.GEMINI.defaultModel)
        assertTrue(AiProvider.GROQ.isFreeTier)
        assertTrue(AiProvider.OPENROUTER.isFreeTier)
        assertFalse(AiProvider.OPENAI.isFreeTier)
        assertFalse(AiProvider.DEEPSEEK.isFreeTier)
        assertFalse(AiProvider.QWEN.isFreeTier)
        assertEquals(AiProvider.GEMINI, AiProvider.fromId("unknown_provider"))
    }

    @Test
    fun capabilityMatrix_reportsVisionOnlyWhereSupported() {
        assertTrue(ProviderCapabilityRegistry.forProvider(AiProvider.GEMINI).imageVision)
        assertTrue(ProviderCapabilityRegistry.forProvider(AiProvider.OPENAI).imageVision)
        assertFalse(ProviderCapabilityRegistry.forProvider(AiProvider.GROQ).imageVision)
        assertFalse(ProviderCapabilityRegistry.forProvider(AiProvider.DEEPSEEK).imageVision)
        assertFalse(ProviderCapabilityRegistry.forProvider(AiProvider.OPENROUTER).imageVision)
    }
}
