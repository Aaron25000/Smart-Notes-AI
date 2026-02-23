package com.example.smartnotes.data

import android.content.Context
import com.example.smartnotes.database.SmartNotesDatabaseProvider
import com.example.smartnotes.database.User
import com.example.smartnotes.database.UserDao
import kotlinx.coroutines.flow.Flow

class UserRepository private constructor(
    private val userDao: UserDao
) {
    fun getUserByUsername(username: String): Flow<User?> = userDao.getUserByUsername(username)

    fun getUserById(id: Long): Flow<User?> = userDao.getUserById(id)

    suspend fun upsert(user: User): Long {
        return if (user.id == 0L) {
            userDao.insert(user)
        } else {
            userDao.update(user)
            user.id
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: UserRepository? = null

        fun getInstance(context: Context): UserRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserRepository(
                    SmartNotesDatabaseProvider.getDatabase(context).userDao()
                ).also { INSTANCE = it }
            }
    }
}