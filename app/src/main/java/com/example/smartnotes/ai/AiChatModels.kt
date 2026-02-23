package com.example.smartnotes.ai

// all the required classes for open ai api call.
enum class AiMessageRole {
    User,
    Assistant,
    Tool
}

data class AiChatMessage(
    val role: AiMessageRole,
    val content: String,
    val callId: String? = null,
    val toolName: String? = null
)

data class AiFunctionCall(
    val name: String,
    val arguments: String,
    val callId: String
)

data class AiExchangeResult(
    val assistantMessages: List<String>,
    val functionCalls: List<AiFunctionCall>
)

