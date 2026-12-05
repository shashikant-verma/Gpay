package com.flowpay.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowpay.data.models.Transaction
import com.flowpay.data.repository.TransactionRepository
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
}
