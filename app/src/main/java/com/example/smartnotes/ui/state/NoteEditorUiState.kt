package com.example.smartnotes.ui.state

import com.example.smartnotes.ai.AiChatMessage

data class NoteEditorUiState(
    val noteId: Long,
    val title: String,
    val content: String,
    val isLoading: Boolean = false,
    val isAiLoading: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val aiMessages: List<AiChatMessage> = emptyList(),
    val createdAt: Long? = null,
    val lastEditedAt: Long? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    companion object {
        fun initial(noteId: Long) = NoteEditorUiState(
            noteId = noteId,
            title = "",
            content = "",
            isLoading = true
        )
    }
}

