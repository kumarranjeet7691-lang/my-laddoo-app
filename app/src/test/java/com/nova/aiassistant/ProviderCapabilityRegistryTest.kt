package com.nova.aiassistant

import com.nova.aiassistant.ai.ProviderCapabilityRegistry
import com.nova.aiassistant.data.AiProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderCapabilityRegistryTest {
    @Test
    fun allProvidersExposeImplementedTextChat() {
        AiProvider.entries.forEach { provider ->
            val capabilities = ProviderCapabilityRegistry.forProvider(provider)
            assertTrue("${provider.displayName} should support text chat", capabilities.text)
            assertEquals(listOf("Text"), capabilities.activeLabels().take(1))
        }
    }

    @Test
    fun onlyGeminiAdvertisesTheImplementedVisionPath() {
        AiProvider.entries.forEach { provider ->
            assertEquals(
                provider == AiProvider.GEMINI,
                ProviderCapabilityRegistry.forProvider(provider).imageVision
            )
        }
    }

    @Test
    fun unimplementedCapabilitiesAreNotAdvertised() {
        AiProvider.entries.forEach { provider ->
            val capabilities = ProviderCapabilityRegistry.forProvider(provider)
            assertEquals(false, capabilities.audioInput)
            assertEquals(false, capabilities.streaming)
            assertEquals(false, capabilities.toolCalling)
            assertEquals(false, capabilities.reasoning)
            assertEquals(false, capabilities.fileProcessing)
        }
    }
}
