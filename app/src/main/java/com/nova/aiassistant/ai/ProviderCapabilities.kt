package com.nova.aiassistant.ai

import com.nova.aiassistant.data.AiProvider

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
    fun forProvider(provider: AiProvider): ProviderCapabilities = when (provider) {
        AiProvider.GEMINI -> ProviderCapabilities(
            text = true,
            imageVision = true,
            audioInput = true,
            streaming = true,
            toolCalling = true,
            reasoning = true,
            fileProcessing = true
        )
        AiProvider.OPENAI -> ProviderCapabilities(
            text = true,
            imageVision = true,
            audioInput = false,
            streaming = true,
            toolCalling = true,
            reasoning = true,
            fileProcessing = true
        )
        AiProvider.DEEPSEEK -> ProviderCapabilities(
            text = true,
            imageVision = false,
            audioInput = false,
            streaming = true,
            toolCalling = true,
            reasoning = true,
            fileProcessing = false
        )
        AiProvider.QWEN -> ProviderCapabilities(
            text = true,
            imageVision = false,
            audioInput = false,
            streaming = true,
            toolCalling = true,
            reasoning = true,
            fileProcessing = false
        )
        AiProvider.GROQ -> ProviderCapabilities(
            text = true,
            imageVision = false,
            audioInput = false,
            streaming = true,
            toolCalling = true,
            reasoning = false,
            fileProcessing = false
        )
        AiProvider.OPENROUTER -> ProviderCapabilities(
            text = true,
            imageVision = false,
            audioInput = false,
            streaming = true,
            toolCalling = false,
            reasoning = true,
            fileProcessing = false
        )
    }
}
