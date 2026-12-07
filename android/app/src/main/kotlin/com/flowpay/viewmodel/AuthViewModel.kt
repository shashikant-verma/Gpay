package com.flowpay.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowpay.data.local.TokenRepository
import com.flowpay.data.models.User
import com.flowpay.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val tokenRepository: TokenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Initial)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun signup(name: String, phone: String, pin: String) = viewModelScope.launch {
        _uiState.value = AuthUiState.Loading
        try {
            val response = authRepository.signup(name, phone, pin)
            tokenRepository.saveSession(response.jwtToken, response.id, response.handle)
            val user = User(
                id = response.id,
                handle = response.handle,
                name = response.name,
                balance = response.balance,
                createdAt = response.createdAt
            )
            _uiState.value = AuthUiState.SignupSuccess(user)
        } catch (ex: Exception) {
            _uiState.value = AuthUiState.Error(ex.message ?: "Signup failed")
        }
    }

    fun signin(phone: String, pin: String, fcmToken: String? = null) = viewModelScope.launch {
        _uiState.value = AuthUiState.Loading
        try {
            val response = authRepository.signin(phone, pin, fcmToken)
            tokenRepository.saveSession(response.jwtToken, response.id, response.handle)
            val user = User(
                id = response.id,
                handle = response.handle,
                name = response.name,
                balance = response.balance
            )
            _uiState.value = AuthUiState.SigninSuccess(user)
        } catch (ex: Exception) {
            _uiState.value = AuthUiState.Error(ex.message ?: "Sign in failed")
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState.Initial
    }

    suspend fun hasActiveSession(): Boolean = !tokenRepository.getToken().isNullOrBlank()

    suspend fun clearSession() = tokenRepository.clearSession()
}

sealed class AuthUiState {
    object Initial : AuthUiState()
    object Loading : AuthUiState()
    data class SignupSuccess(val user: User) : AuthUiState()
    data class SigninSuccess(val user: User) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}
