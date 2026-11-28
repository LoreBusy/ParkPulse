package com.example.data.model

import java.util.UUID

enum class GeminiChatSender {
    USER,
    MODEL
}

enum class GeminiChatModelType(
    val modelId: String,
    val displayName: String,
    val description: String,
    val isHeavyReasoning: Boolean = false
) {
    GEMINI_3_8_FLASH(
        modelId = "gemini-3.8-flash",
        displayName = "Gemini 3.8 Flash",
        description = "Versatile e rapido con supporto Maps & Search Grounding (Consigliato)"
    ),
    GEMINI_4_ARGON(
        modelId = "gemini-4-argon",
        displayName = "Gemini 4 Argon",
        description = "Modello di massima potenza per percorsi complessi e sanzioni ZTL",
        isHeavyReasoning = true
    ),
    GEMINI_3_1_FLASH_LITE(
        modelId = "gemini-3.1-flash-lite-preview",
        displayName = "Gemini 3.1 Flash-Lite",
        description = "Latenza ultra-bassa per verifiche immediate su strada"
    )
}

enum class GroundingToolChoice {
    NONE,
    GOOGLE_MAPS,
    GOOGLE_SEARCH,
    BOTH
}

data class GeminiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: GeminiChatSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val modelUsed: String = "gemini-3.8-flash",
    val isMapsGrounded: Boolean = false,
    val isSearchGrounded: Boolean = false,
    val groundingSources: List<String> = emptyList(),
    val isStreaming: Boolean = false
)
