package com.example.smartnotes.ai

import com.example.smartnotes.OpenAIJsonSchema
import com.example.smartnotes.OpenAIJsonSchemaProperty
import com.example.smartnotes.OpenAIMessage
import com.example.smartnotes.OpenAITool
import com.example.smartnotes.OpenAIService
import com.example.smartnotes.ResponsesRequest
import com.example.smartnotes.ResponsesResponse

class AiChatService(
    private val openAIService: OpenAIService
) {

    private val tools: List<OpenAITool> = listOf(
        OpenAITool(
            type = "function",
            name = "insert_text",
            description = "Insert text into the note at a given character position.",
            parameters = OpenAIJsonSchema(
                type = "object",
                properties = mapOf(
                    "position" to OpenAIJsonSchemaProperty(
                        type = "integer",
                        description = "Character index (0-based) where the text should be inserted."
                    ),
                    "text" to OpenAIJsonSchemaProperty(
                        type = "string",
                        description = "Text to insert into the note."
                    )
                ),
                required = listOf("position", "text")
            )
        ),
        OpenAITool(
            type = "function",
            name = "replace_range",
            description = "Replace a range of text in the note.",
            parameters = OpenAIJsonSchema(
                type = "object",
                properties = mapOf(
                    "start" to OpenAIJsonSchemaProperty(
                        type = "integer",
                        description = "Inclusive start index of the replacement."
                    ),
                    "end" to OpenAIJsonSchemaProperty(
                        type = "integer",
                        description = "Exclusive end index of the replacement."
                    ),
                    "text" to OpenAIJsonSchemaProperty(
                        type = "string",
                        description = "Replacement text."
                    )
                ),
                required = listOf("start", "end", "text")
            )
        )
    )

    suspend fun exchange(
        apiKey: String,
        noteContentSnapshot: String,
        sessionMessages: List<AiChatMessage>,
        pendingFunctionCalls: Map<String, AiFunctionCall> = emptyMap()
    ): AiExchangeResult {
        val request = ResponsesRequest(
            model = "gpt-5-nano",
            input = buildRequestMessages(noteContentSnapshot, sessionMessages, pendingFunctionCalls),
            tools = tools
        )
        val response = openAIService.createResponse(
            authorization = "Bearer $apiKey",
            request = request
        )
        return mapResponse(response)
    }

    private fun buildRequestMessages(
        noteContent: String,
        sessionMessages: List<AiChatMessage>,
        pendingFunctionCalls: Map<String, AiFunctionCall>
    ): List<OpenAIMessage> {
        val messages = mutableListOf<OpenAIMessage>()
        messages += OpenAIMessage(
            role = "system",
            content = SYSTEM_PROMPT_PREFIX + noteContent + SYSTEM_PROMPT_SUFFIX
        )
        sessionMessages.forEach { message ->
            when (message.role) {
                AiMessageRole.User -> {
                    messages += OpenAIMessage(
                        role = "user",
                        content = message.content
                    )
                }
                AiMessageRole.Assistant -> {
                    messages += OpenAIMessage(
                        role = "assistant",
                        content = message.content
                    )
                }
                AiMessageRole.Tool -> {
                    // include the function_call before the function_call_output
                    // so the API can match them by call_id
                    val functionCall = message.callId?.let { pendingFunctionCalls[it] }
                    if (functionCall != null && message.callId != null) {
                        // add the function_call first (as it appeared in the response)
                        messages += OpenAIMessage(
                            type = "function_call",
                            call_id = functionCall.callId,
                            name = functionCall.name,
                            arguments = functionCall.arguments
                        )
                        // then add the function_call_output
                        messages += OpenAIMessage(
                            type = "function_call_output",
                            call_id = message.callId,
                            output = message.content
                        )
                    } else {
                        // sned output if we don't have function call
                        messages += OpenAIMessage(
                            type = "function_call_output",
                            call_id = message.callId,
                            output = message.content
                        )
                    }
                }
            }
        }
        return messages
    }

    private fun mapResponse(response: ResponsesResponse): AiExchangeResult {
        val assistantMessages = mutableListOf<String>()
        val functionCalls = mutableListOf<AiFunctionCall>()
        response.output.forEach { item ->
            when (item.type) {
                "message" -> {
                    if (item.role == "assistant") {
                        val text = item.content
                            ?.filter { it.type == "output_text" || it.type == "text" }
                            ?.joinToString(separator = "\n") { it.text.orEmpty() }
                            ?.trim()
                        if (!text.isNullOrBlank()) {
                            assistantMessages += text
                        }
                    }
                }
                "function_call" -> {
                    val callId = item.call_id
                    val name = item.name
                    val args = item.arguments
                    if (!callId.isNullOrBlank() && !name.isNullOrBlank() && !args.isNullOrBlank()) {
                        functionCalls += AiFunctionCall(
                            name = name,
                            arguments = args,
                            callId = callId
                        )
                    }
                }
            }
        }
        return AiExchangeResult(
            assistantMessages = assistantMessages,
            functionCalls = functionCalls
        )
    }

    companion object {
        private const val SYSTEM_PROMPT_PREFIX =
            "You are SmartNotes AI, an expert assistant helping users edit their note content. " +
                "Use the available tools when you need to modify the note. " +
                "Keep responses concise and relevant. Current note content:\n<note>\n"

        private const val SYSTEM_PROMPT_SUFFIX = "\n</note>"
    }
}

