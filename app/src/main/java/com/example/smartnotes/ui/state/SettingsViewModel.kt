package com.example.smartnotes.ui.state

import androidx.lifecycle.ViewModel
import com.example.smartnotes.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel : ViewModel() {
    private val _username = MutableStateFlow("test@fucktart.com")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _logoutRequested = MutableStateFlow(false)
    val logoutRequested: StateFlow<Boolean> = _logoutRequested.asStateFlow()

    fun onUsernameChange(newValue: String) {
        _username.value = newValue
    }
    
    fun onToggleDarkMode(newValue: Boolean) {
        _isDarkMode.value = newValue
    }

    fun logout() {
        SessionManager.clearSession()
        _logoutRequested.value = true
    }

    fun resetLogoutRequest() {
        _logoutRequested.value = false
    }
}