package com.flowpay.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowpay.data.models.Transaction
import com.flowpay.data.models.TransactionDetail
import com.flowpay.data.repository.TransactionRepository
import com.flowpay.data.repository.UnauthorizedException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _detailState = MutableStateFlow<TransactionDetailState>(TransactionDetailState.Loading)
    val detailState: StateFlow<TransactionDetailState> = _detailState.asStateFlow()

    fun loadAll(limit: Int = 50, offset: Int = 0) = viewModelScope.launch {
        _isLoading.value = true
        try {
            _transactions.value = transactionRepository.getTransactions(limit = limit, offset = offset)
        } catch (_: Exception) {
            _transactions.value = emptyList()
        } finally {
            _isLoading.value = false
        }
    }

    fun loadDetail(referenceId: String) = viewModelScope.launch {
        _detailState.value = TransactionDetailState.Loading
        try {
            val detail = transactionRepository.getTransactionDetail(referenceId)
            _detailState.value = TransactionDetailState.Success(detail)
        } catch (ex: UnauthorizedException) {
            _detailState.value = TransactionDetailState.Error(ex.message ?: "Session expired")
        } catch (ex: Exception) {
            _detailState.value = TransactionDetailState.Error(ex.message ?: "Failed to load transaction")
        }
    }
}

sealed class TransactionDetailState {
    object Loading : TransactionDetailState()
    data class Success(val detail: TransactionDetail) : TransactionDetailState()
    data class Error(val message: String) : TransactionDetailState()
}
