package com.example.smartnotes

import android.content.Context
import android.content.SharedPreferences

/**
 * Session manager for tracking the current logged-in user.
 */
object SessionManager {
    private const val PREFS_NAME = "session_prefs"
    private const val KEY_USER_ID = "current_user_id"
    
    @Volatile
    private var prefs: SharedPreferences? = null

    /**
     * Initializes the SessionManager with application context.
     * Must be called before using other methods.
     */
    fun initialize(context: Context) {
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    prefs = context.applicationContext.getSharedPreferences(
                        PREFS_NAME,
                        Context.MODE_PRIVATE
                    )
                }
            }
        }
    }

    /**
     * Sets the current user session and persists it.
     */
    fun setCurrentUser(userId: Long) {
        prefs?.edit()?.putLong(KEY_USER_ID, userId)?.apply()
    }

    /**
     * Gets the current user ID from persistent storage.
     * @return The current user ID, or null if no user is logged in
     */
    fun getCurrentUserId(): Long? {
        val userId = prefs?.getLong(KEY_USER_ID, -1L) ?: -1L
        return if (userId == -1L) null else userId
    }

    /**
     * Clears the current session (logout) and removes persisted data.
     */
    fun clearSession() {
        prefs?.edit()?.remove(KEY_USER_ID)?.apply()
    }

    /**
     * Checks if a user is currently logged in.
     */
    fun isLoggedIn(): Boolean = getCurrentUserId() != null
}

