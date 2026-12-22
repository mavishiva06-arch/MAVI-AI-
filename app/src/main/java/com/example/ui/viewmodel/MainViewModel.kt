package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val user: UserProfile) : AuthSessionState
}

class MainViewModel(
    private val authRepository: AuthRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val sessionState: StateFlow<AuthSessionState> = authRepository.observeCurrentUser()
        .map { user ->
            if (user == null) AuthSessionState.Unauthenticated
            else AuthSessionState.Authenticated(user)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AuthSessionState.Loading
        )

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ThemeMode.DARK
        )

    val preferredLanguage: StateFlow<AppLanguage> = preferencesRepository.preferredLanguage
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppLanguage.AUTO
        )

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _profileFeedback = MutableStateFlow<String?>(null)
    val profileFeedback: StateFlow<String?> = _profileFeedback.asStateFlow()

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearProfileFeedback() {
        _profileFeedback.value = null
    }

    fun signUp(username: String, email: String, password: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val result = authRepository.signUp(username, email, password)
            _authLoading.value = false
            result.onFailure { err ->
                _authError.value = err.message ?: "Unable to create account."
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val result = authRepository.login(email, password)
            _authLoading.value = false
            result.onFailure { err ->
                _authError.value = err.message ?: "Unable to sign in."
            }
        }
    }

    fun updateProfile(userId: String, username: String, email: String, avatarUri: String?) {
        viewModelScope.launch {
            _authLoading.value = true
            _profileFeedback.value = null
            val result = authRepository.updateProfile(userId, username, email, avatarUri)
            _authLoading.value = false
            result.onSuccess {
                _profileFeedback.value = "Profile updated successfully."
            }.onFailure { err ->
                _profileFeedback.value = err.message ?: "Failed to update profile."
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun toggleQuickTheme() {
        val next = when (themeMode.value) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
        }
        setThemeMode(next)
    }

    fun setPreferredLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setPreferredLanguage(language)
        }
    }
}
