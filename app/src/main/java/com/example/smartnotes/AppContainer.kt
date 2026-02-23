package com.example.smartnotes

import android.content.Context
import com.example.smartnotes.ai.AiChatService
import com.example.smartnotes.data.NotesRepository
import com.example.smartnotes.data.UserRepository

object AppContainer {
    private val openAIService: OpenAIService by lazy {
        OpenAIServiceImpl()
    }

    private val aiChatService: AiChatService by lazy {
        AiChatService(openAIService)
    }

    fun provideNotesRepository(context: Context): NotesRepository =
        NotesRepository.getInstance(context)

    fun provideUsersRepository(context: Context): UserRepository =
        UserRepository.getInstance((context))

    fun provideAiChatService(): AiChatService = aiChatService

    fun provideOpenAIService(): OpenAIService = openAIService
}

