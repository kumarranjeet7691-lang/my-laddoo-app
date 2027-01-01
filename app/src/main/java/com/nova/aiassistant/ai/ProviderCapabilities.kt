package com.nova.aiassistant.ai

import com.nova.aiassistant.data.AiProvider

/**
 * Capabilities exposed by the My Laddoo client implementation today,
 * not every feature advertised by the underlying provider.
 *
 * Speech input uses Android SpeechRecognizer and is not provider audio input.
 * Chat currently uses non-streaming HTTP requests; model action tags are not
 * provider-native function calling; document upload/processing is not wired.
 */
data class ProviderCapabilities(
    val text: Boolean,
    val imageVision: Boolean,
    val audioInput: Boolean,
    val streaming: Boolean,
    val toolCalling: Boolean,
    val reasoning: Boolean,
    val fileProcessing: Boolean
) {
    fun activeLabels(): List<String> = buildList {
        if (text) add("Text")
        if (imageVision) add("Vision")
        if (audioInput) add("Audio")
        if (streaming) add("Streaming")
        if (toolCalling) add("Tools")
        if (reasoning) add("Reasoning")
        if (fileProcessing) add("Files")
    }
}

object ProviderCapabilityRegistry {
    fun forProvider(provider: AiProvider): ProviderCapabilities = ProviderCapabilities(
        text = true,
        // AiClient.solveImageWithGemini is the only implemented provider-native vision path.
        imageVision = provider == AiProvider.GEMINI,
        audioInput = false,
        streaming = false,
        toolCalling = false,
        reasoning = false,
        fileProcessing = false
    )
}
