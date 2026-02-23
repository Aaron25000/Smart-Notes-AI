package com.example.smartnotes.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE userId = :userId")
    fun getAllByUserId(userId: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id AND userId = :userId")
    fun getByIdAndUserId(id: Long, userId: Long): Flow<Note?>

    @Insert
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)
}