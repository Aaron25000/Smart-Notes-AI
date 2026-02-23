package com.example.smartnotes.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.smartnotes.SessionManager
import com.example.smartnotes.data.NotesRepository
import com.example.smartnotes.database.Note
import com.example.smartnotes.util.LocationService
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class NotesListViewModel(
    private val repository: NotesRepository,
    private val locationService: LocationService
) : ViewModel() {

    private val userId: Long? = SessionManager.getCurrentUserId()

    val notes: StateFlow<List<Note>> = if (userId != null) {
        repository.getNotes(userId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )
    } else {
        kotlinx.coroutines.flow.flowOf(emptyList<Note>())
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )
    }

    fun createBlankNote(onCreated: (Long) -> Unit) {
        val currentUserId = SessionManager.getCurrentUserId()
        if (currentUserId == null) {
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            // Try to get location, but don't block if unavailable
            val locationData = try {
                withTimeout(3000) { // 3 second timeout
                    locationService.getCurrentLocation().firstOrNull()
                }
            } catch (e: TimeoutCancellationException) {
                null // Timeout - continue without location
            } catch (e: Exception) {
                null // Any other error - continue without location
            }
            val id = repository.upsert(
                Note(
                    userId = currentUserId,
                    createdAt = now,
                    lastEditedAt = now,
                    latitude = locationData?.latitude,
                    longitude = locationData?.longitude
                )
            )
            onCreated(id)
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.delete(note)
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NotesListViewModel(
                        repository = NotesRepository.getInstance(context),
                        locationService = LocationService(context)
                    ) as T
                }
            }
    }
}

