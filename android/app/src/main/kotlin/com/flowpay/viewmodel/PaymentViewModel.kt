package com.flowpay.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowpay.data.models.Transaction
import com.flowpay.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _paymentState = MutableStateFlow<PaymentState>(PaymentState.Idle)
    val paymentState: StateFlow<PaymentState> = _paymentState.asStateFlow()

    private val _availableBalance = MutableStateFlow("0.00")
    val availableBalance: StateFlow<String> = _availableBalance.asStateFlow()

    fun loadBalance() = viewModelScope.launch {
        runCatching { transactionRepository.getBalance() }
            .onSuccess { user -> _availableBalance.value = user.balance }
    }

    fun initiatePayment(
        recipientHandle: String,
        amount: String,
        pin: String,
        description: String? = null
    ) = viewModelScope.launch {
        _paymentState.value = PaymentState.Processing
        val startMs = System.currentTimeMillis()
        try {
            val idempotencyKey = UUID.randomUUID().toString()
            val tx = transactionRepository.transferFunds(
                recipientHandle = recipientHandle,
                amount = amount,
                pin = pin,
                idempotencyKey = idempotencyKey,
                description = description
            )
            // Ensure minimum 1.2s processing animation per Phase 4 spec
            val elapsedMs = System.currentTimeMillis() - startMs
            if (elapsedMs < 1200L) {
                delay(1200L - elapsedMs)
            }
            _paymentState.value = PaymentState.Success(tx)
        } catch (ex: Exception) {
            _paymentState.value = PaymentState.Error(ex.message ?: "Payment failed")
        }
    }

    fun reset() {
        _paymentState.value = PaymentState.Idle
    }
}

sealed class PaymentState {
    object Idle : PaymentState()
    object Processing : PaymentState()
    data class Success(val transaction: Transaction) : PaymentState()
    data class Error(val message: String) : PaymentState()
}
