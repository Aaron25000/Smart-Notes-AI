package com.example.smartnotes.data

import android.content.Context
import com.example.smartnotes.database.Note
import com.example.smartnotes.database.NoteDao
import com.example.smartnotes.database.SmartNotesDatabaseProvider
import kotlinx.coroutines.flow.Flow

class NotesRepository private constructor(
    private val noteDao: NoteDao
) {
    fun getNotes(userId: Long): Flow<List<Note>> = noteDao.getAllByUserId(userId)

    fun getNote(id: Long, userId: Long): Flow<Note?> = noteDao.getByIdAndUserId(id, userId)

    suspend fun upsert(note: Note): Long {
        // Ensure note has userId set
        require(note.userId > 0) { "Note must have a valid userId" }
        return if (note.id == 0L) {
            noteDao.insert(note)
        } else {
            noteDao.update(note)
            note.id
        }
    }

    suspend fun delete(note: Note) {
        noteDao.delete(note)
    }

    companion object {
        @Volatile
        private var INSTANCE: NotesRepository? = null

        fun getInstance(context: Context): NotesRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: NotesRepository(
                    SmartNotesDatabaseProvider.getDatabase(context).noteDao()
                ).also { INSTANCE = it }
            }
    }
}