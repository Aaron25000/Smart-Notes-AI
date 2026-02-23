package com.example.smartnotes.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Note::class, User::class], version = 4)
abstract class SmartNotesDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun userDao(): UserDao
}