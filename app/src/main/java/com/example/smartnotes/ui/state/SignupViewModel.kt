package com.example.smartnotes.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.smartnotes.PasswordHasher
import com.example.smartnotes.data.UserRepository
import com.example.smartnotes.database.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SignupViewModel(
    private var userRepository: UserRepository
): ViewModel() {
    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _confirmPassword = MutableStateFlow("")
    val confirmPassword: StateFlow<String> = _confirmPassword.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _signupSuccess = MutableStateFlow<Boolean?>(null)
    val signupSuccess: StateFlow<Boolean?> = _signupSuccess.asStateFlow()

    fun onUsernameChange(newUsername: String) {
        _username.value = newUsername
    }

    fun onPasswordChange(newPassword: String) {
        _password.value = newPassword
    }

    fun onConfirmPasswordChange(newConfirmPassword: String) {
        _confirmPassword.value = newConfirmPassword
    }

    fun signup() {
        val currentUsername = _username.value
        val currentPassword = _password.value
        val currentConfirmPassword = _password.value

        if (currentUsername.isBlank() || currentPassword.isBlank() || currentConfirmPassword.isBlank()) {
            _signupSuccess.value = false
            return
        }

        // Check both passwords match
        if (password.value != confirmPassword.value) {
            _signupSuccess.value = false
            return
        }

        viewModelScope.launch {
            _isLoading.value = true

            val existingUser = userRepository.getUserByUsername(currentUsername).first()
            if (existingUser != null) {
                _signupSuccess.value = false
                _isLoading.value = false
                return@launch
            }

            // Hash the password before storing
            val hashedPassword = PasswordHasher.hashPassword(currentPassword)
            
            val newUser = User(
                id = 0,
                username = currentUsername,
                password = hashedPassword
            )

            userRepository.upsert(newUser)
            _signupSuccess.value = true
            _isLoading.value = false
        }
    }

    fun resetStatus() {
        _signupSuccess.value = null
    }

    class Factory(private val context: Context): ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SignupViewModel::class.java)) {
                val repo = UserRepository.getInstance(context)
                @Suppress("UNCHECKED_CAST")
                return SignupViewModel(repo) as T
            }
            throw IllegalArgumentException("Unknown ViewModel Class")
        }
    }
}