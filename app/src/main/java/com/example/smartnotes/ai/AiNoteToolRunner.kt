package com.example.smartnotes.ai

import org.json.JSONObject

data class ToolExecutionResult(
    val updatedContent: String,
    val toolOutput: String
)

// actual tool execution class -> uses structured json response from gpt
class AiNoteToolRunner {

    fun execute(
        toolName: String,
        argumentsJson: String,
        currentContent: String
    ): ToolExecutionResult {
        val arguments = JSONObject(argumentsJson.ifBlank { "{}" })
        return when (toolName) {
            "insert_text" -> handleInsert(arguments, currentContent)
            "replace_range" -> handleReplace(arguments, currentContent)
            else -> ToolExecutionResult(
                updatedContent = currentContent,
                toolOutput = "{\"status\":\"error\",\"message\":\"Unknown tool: $toolName\"}"
            )
        }
    }

    private fun handleInsert(arguments: JSONObject, currentContent: String): ToolExecutionResult {
        val position = arguments.optInt("position", currentContent.length)
        val text = arguments.optString("text", "")
        val clampedPosition = position.coerceIn(0, currentContent.length)
        val newContent = StringBuilder(currentContent)
            .insert(clampedPosition, text)
            .toString()
        val output = JSONObject().apply {
            put("status", "success")
            put("operation", "insert_text")
            put("position", clampedPosition)
            put("text", text)
            put("content", newContent)
        }.toString()
        return ToolExecutionResult(
            updatedContent = newContent,
            toolOutput = output
        )
    }

    private fun handleReplace(arguments: JSONObject, currentContent: String): ToolExecutionResult {
        val start = arguments.optInt("start", 0).coerceAtLeast(0)
        val end = arguments.optInt("end", currentContent.length).coerceAtLeast(start)
        val text = arguments.optString("text", "")
        val safeEnd = end.coerceAtMost(currentContent.length)
        val safeStart = start.coerceAtMost(safeEnd)
        val newContent = buildString {
            append(currentContent.substring(0, safeStart))
            append(text)
            append(currentContent.substring(safeEnd))
        }
        val output = JSONObject().apply {
            put("status", "success")
            put("operation", "replace_range")
            put("start", safeStart)
            put("end", safeEnd)
            put("text", text)
            put("content", newContent)
        }.toString()
        return ToolExecutionResult(
            updatedContent = newContent,
            toolOutput = output
        )
    }
}

