package com.example.smartnotes.database

import android.content.Context
import androidx.room.Room

object SmartNotesDatabaseProvider {
    @Volatile
    private var INSTANCE: SmartNotesDatabase? = null

    fun getDatabase(context: Context): SmartNotesDatabase =
        INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                SmartNotesDatabase::class.java,
                "smart_notes_db"
            )
                .fallbackToDestructiveMigration(true)
                .build()
                .also { INSTANCE = it }
        }
}