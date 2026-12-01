package com.hsa.quizletoffline.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsa.quizletoffline.data.preferences.AuthUser
import com.hsa.quizletoffline.data.preferences.SessionManager
import com.hsa.quizletoffline.data.preferences.SessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val rememberMe: Boolean = true,
    val errorMessage: String? = null,
    val activeUser: AuthUser? = null
)

class AuthViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = sessionManager.sessionFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SessionState()
        )

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionManager.sessionFlow.collect { saved ->
                if (saved.isLoggedIn && _uiState.value.activeUser == null) {
                    _uiState.value = _uiState.value.copy(
                        activeUser = AuthUser(saved.username, saved.displayName)
                    )
                }
            }
        }
    }

    fun onUsernameChanged(value: String) {
        _uiState.value = _uiState.value.copy(username = value, errorMessage = null)
    }

    fun onPasswordChanged(value: String) {
        _uiState.value = _uiState.value.copy(password = value, errorMessage = null)
    }

    fun togglePasswordVisibility() {
        _uiState.value = _uiState.value.copy(passwordVisible = !_uiState.value.passwordVisible)
    }

    fun onRememberMeChanged(checked: Boolean) {
        _uiState.value = _uiState.value.copy(rememberMe = checked)
    }

    fun attemptLogin(onSuccess: () -> Unit) {
        val state = _uiState.value
        val authenticated = SessionManager.authenticate(state.username.trim(), state.password)
        if (authenticated == null) {
            _uiState.value = state.copy(errorMessage = "Sai tài khoản hoặc mật khẩu")
            return
        }
        viewModelScope.launch {
            sessionManager.saveLogin(authenticated, state.rememberMe)
            _uiState.value = state.copy(
                activeUser = authenticated,
                errorMessage = null,
                password = ""
            )
            onSuccess()
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            sessionManager.clearSession()
            _uiState.value = LoginUiState()
            onLoggedOut()
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            sessionManager.setDarkMode(!sessionState.value.isDarkMode)
        }
    }

    fun setTtsSettings(useUkAccent: Boolean, slowRate: Boolean) {
        viewModelScope.launch {
            sessionManager.setTtsSettings(useUkAccent, slowRate)
        }
    }
}
