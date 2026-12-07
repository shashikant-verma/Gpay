package com.flowpay.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowpay.data.local.TokenRepository
import com.flowpay.data.models.Transaction
import com.flowpay.data.repository.TransactionRepository
import com.flowpay.data.repository.UnauthorizedException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val tokenRepository: TokenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun loadDashboard() = viewModelScope.launch {
        _uiState.value = HomeUiState.Loading
        try {
            val user = transactionRepository.getBalance()
            val transactions = transactionRepository.getTransactions(limit = 20, offset = 0)
            _uiState.value = HomeUiState.Success(
                handle = user.handle,
                balance = user.balance,
                transactions = transactions
            )
        } catch (ex: UnauthorizedException) {
            tokenRepository.clearSession()
            _uiState.value = HomeUiState.Unauthorized
        } catch (ex: Exception) {
            _uiState.value = HomeUiState.Error(ex.message ?: "Failed to load home dashboard")
        }
    }

    fun signOut(onSignedOut: () -> Unit) = viewModelScope.launch {
        tokenRepository.clearSession()
        onSignedOut()
    }
}

sealed class HomeUiState {
    object Loading : HomeUiState()
    object Unauthorized : HomeUiState()
    data class Success(
        val handle: String,
        val balance: String,
        val transactions: List<Transaction>
    ) : HomeUiState()
    data class Error(val message: String) : HomeUiState()
}
