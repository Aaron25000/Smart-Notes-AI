package com.example.smartnotes.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.smartnotes.PasswordHasher
import com.example.smartnotes.SessionManager
import com.example.smartnotes.data.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel(private var repository: UserRepository) : ViewModel() {

    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _loginSuccess = MutableStateFlow<Boolean?>(null)
    val loginSuccess: StateFlow<Boolean?> = _loginSuccess.asStateFlow()

    fun onEmailChange(newEmail: String) {
        _email.value = newEmail
    }

    fun onPasswordChange(newPassword: String) {
        _password.value = newPassword
    }

    fun login() {
        val currentEmail = _email.value
        val currentPassword = _password.value

        if (currentEmail.isBlank() || currentPassword.isBlank()) {
            _loginSuccess.value = false
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            val user = repository.getUserByUsername(currentEmail)
            user.collect { dbUser ->
                // Verify password using hash comparison
                val isValid = dbUser != null && PasswordHasher.verifyPassword(
                    currentPassword,
                    dbUser.password
                )
                if (isValid && dbUser != null) {
                    // Set session with user ID
                    SessionManager.setCurrentUser(dbUser.id)
                }
                _loginSuccess.value = isValid
                _isLoading.value = false
            }
        }
    }

    fun resetStatus() {
        _loginSuccess.value = null
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
                val repo = UserRepository.getInstance(context)
                @Suppress("UNCHECKED_CAST")
                return LoginViewModel(repo) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}