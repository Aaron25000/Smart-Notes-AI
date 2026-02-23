package com.example.smartnotes.ui.state

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.smartnotes.AppContainer
import com.example.smartnotes.EnvReader
import com.example.smartnotes.HttpException
import com.example.smartnotes.SessionManager
import com.example.smartnotes.ai.AiChatMessage
import com.example.smartnotes.ai.AiChatService
import com.example.smartnotes.ai.AiExchangeResult
import com.example.smartnotes.ai.AiFunctionCall
import com.example.smartnotes.ai.AiMessageRole
import com.example.smartnotes.ai.AiNoteToolRunner
import com.example.smartnotes.ai.ToolExecutionResult
import com.example.smartnotes.data.NotesRepository
import com.example.smartnotes.database.Note
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NoteEditorViewModel(
    private val noteId: Long,
    private val repository: NotesRepository,
    private val aiChatService: AiChatService
) : ViewModel() {

    private val toolRunner = AiNoteToolRunner()
    private val sessionMessages = mutableListOf<AiChatMessage>()
    private val pendingFunctionCalls = mutableMapOf<String, AiFunctionCall>() // Track function calls by call_id
    private var currentNote: Note? = null
    private val _uiState = MutableStateFlow(NoteEditorUiState.initial(noteId))
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<NoteEditorEvent>()
    val events = _events.asSharedFlow()

    private val apiKey: String by lazy { EnvReader.get("OPENAI_API_KEY") }

    init {
        observeNote()
    }

    private fun observeNote() {
        val userId = SessionManager.getCurrentUserId() ?: return
        viewModelScope.launch {
            repository.getNote(noteId, userId).collect { note ->
                currentNote = note
                _uiState.update { state ->
                    if (note == null) {
                        state.copy(
                            title = "",
                            content = "",
                            isLoading = false,
                            hasUnsavedChanges = state.hasUnsavedChanges,
                            createdAt = null,
                            lastEditedAt = null,
                            latitude = null,
                            longitude = null
                        )
                    } else {
                        state.copy(
                            title = note.title,
                            content = note.content,
                            isLoading = false,
                            hasUnsavedChanges = false,
                            createdAt = note.createdAt,
                            lastEditedAt = note.lastEditedAt,
                            latitude = note.latitude,
                            longitude = note.longitude
                        )
                    }
                }
            }
        }
    }

    fun updateContent(newContent: String) {
        _uiState.update {
            it.copy(
                content = newContent,
                title = deriveTitle(newContent),
                hasUnsavedChanges = true
            )
        }
    }

    fun saveIfNeeded(onSaved: (() -> Unit)? = null) {
        val state = _uiState.value
        if (!state.hasUnsavedChanges && currentNote != null) {
            onSaved?.invoke()
            return
        }
        val userId = SessionManager.getCurrentUserId() ?: return
        viewModelScope.launch {
            val existingNote = currentNote
            val now = System.currentTimeMillis()
            repository.upsert(
                Note(
                    id = noteId,
                    title = state.title.ifBlank { deriveTitle(state.content) },
                    content = state.content,
                    userId = userId,
                    createdAt = existingNote?.createdAt ?: now,
                    lastEditedAt = now,
                    latitude = existingNote?.latitude ?: state.latitude,
                    longitude = existingNote?.longitude ?: state.longitude
                )
            )
            _uiState.update { 
                it.copy(
                    hasUnsavedChanges = false,
                    lastEditedAt = now,
                    createdAt = existingNote?.createdAt ?: now,
                    latitude = existingNote?.latitude ?: state.latitude,
                    longitude = existingNote?.longitude ?: state.longitude
                )
            }
            onSaved?.invoke()
        }
    }

    fun deleteIfEmpty(onDeleted: () -> Unit) {
        val state = _uiState.value
        if (state.title.isNotBlank() || state.content.isNotBlank()) {
            onDeleted()
            return
        }
        val userId = SessionManager.getCurrentUserId() ?: return
        viewModelScope.launch {
            val existing = currentNote ?: Note(id = noteId, userId = userId)
            repository.delete(existing)
            onDeleted()
        }
    }

    fun sendAiMessage(message: String) {
        if (message.isBlank()) return
        if (apiKey.isBlank()) {
            notifyToast("Missing OpenAI API key. Please check your configuration.")
            return
        }
        // Prevent concurrent API calls - if already processing, ignore this request
        if (_uiState.value.isAiLoading) {
            return
        }
        val userMessage = AiChatMessage(AiMessageRole.User, message)
        sessionMessages += userMessage
        _uiState.update {
            it.copy(
                aiMessages = it.aiMessages + userMessage,
                isAiLoading = true
            )
        }
        var noteSnapshot = _uiState.value.content
        viewModelScope.launch {
            try {
                var continueLoop = true
                var iterations = 0
                while (continueLoop && iterations < MAX_AI_TURNS) {
                    val exchangeResult = aiChatService.exchange(
                        apiKey = apiKey,
                        noteContentSnapshot = noteSnapshot,
                        sessionMessages = sessionMessages.toList(),
                        pendingFunctionCalls = pendingFunctionCalls
                    )
                    continueLoop = handleExchangeResult(exchangeResult)
                    noteSnapshot = _uiState.value.content
                    iterations++
                }
                if (iterations >= MAX_AI_TURNS) {
                    notifyToast("AI assistant reached the maximum number of tool calls in a single turn.")
                }
            } catch (t: Throwable) {
                val errorMessage = when {
                    t is HttpException -> {
                        val fullError = "API Error ${t.code}: ${t.body}"
                        // Log full error details
                        Log.e("AiChatService", "HTTP Error ${t.code}", t)
                        Log.e("AiChatService", "Error body: ${t.body}")
                        fullError
                    }
                    else -> {
                        val errorMsg = "Failed to contact AI assistant: ${t.message ?: t.javaClass.simpleName}"
                        // Log full exception
                        Log.e("AiChatService", errorMsg, t)
                        errorMsg
                    }
                }
                // Show error in chat UI for better visibility
                val errorChatMessage = AiChatMessage(
                    role = AiMessageRole.Assistant,
                    content = "Error: $errorMessage"
                )
                sessionMessages += errorChatMessage
                _uiState.update { state ->
                    state.copy(aiMessages = state.aiMessages + errorChatMessage)
                }
                // Also show toast for immediate feedback
                notifyToast("Error: See chat for details")
            } finally {
                _uiState.update { it.copy(isAiLoading = false) }
            }
        }
    }

    private fun handleExchangeResult(result: AiExchangeResult): Boolean {
        var triggeredToolCall = false

        if (result.assistantMessages.isNotEmpty()) {
            result.assistantMessages.forEach { text ->
                val assistantMessage = AiChatMessage(AiMessageRole.Assistant, text)
                sessionMessages += assistantMessage
                _uiState.update { state ->
                    state.copy(aiMessages = state.aiMessages + assistantMessage)
                }
            }
        }

        result.functionCalls.forEach { call ->
            triggeredToolCall = true
            // Store the function call so we can reference it when building the request
            pendingFunctionCalls[call.callId] = call
            val executionResult = processToolCall(call.name, call.arguments)
            val toolMessage = AiChatMessage(
                role = AiMessageRole.Tool,
                content = executionResult.toolOutput,
                callId = call.callId,
                toolName = call.name
            )
            // Add to sessionMessages for API context, but don't show in chat UI
            sessionMessages += toolMessage
        }

        return triggeredToolCall
    }

    private fun processToolCall(toolName: String, arguments: String): ToolExecutionResult {
        val currentContent = _uiState.value.content
        val result = toolRunner.execute(toolName, arguments, currentContent)
        // Filter out <note> tags that might have been included by the AI
        val cleanedContent = filterNoteTags(result.updatedContent)
        _uiState.update {
            it.copy(
                content = cleanedContent,
                hasUnsavedChanges = true
            )
        }
        return result
    }

    /**
     * Removes <note> and </note> tags from content that might have been
     * included by the AI in tool call responses.
     */
    private fun filterNoteTags(content: String): String {
        return content
            .replace("<note>", "", ignoreCase = true)
            .replace("</note>", "", ignoreCase = true)
            .trim()
    }

    private fun deriveTitle(content: String): String {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return "Untitled note"
        return trimmed.lines().first().take(80)
    }

    private fun notifyToast(message: String) {
        viewModelScope.launch {
            _events.emit(NoteEditorEvent.Toast(message))
        }
    }

    companion object {
        private const val MAX_AI_TURNS = 5

        fun provideFactory(
            context: Context,
            noteId: Long
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NoteEditorViewModel(
                    noteId = noteId,
                    repository = NotesRepository.getInstance(context),
                    aiChatService = AppContainer.provideAiChatService()
                ) as T
            }
        }
    }
}

sealed interface NoteEditorEvent {
    data class Toast(val message: String) : NoteEditorEvent
}


