package com.flowpay.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowpay.data.models.Transaction
import com.flowpay.data.models.UserSummary
import com.flowpay.data.repository.TransactionRepository
import com.flowpay.data.repository.UnauthorizedException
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

    private val _recipientState = MutableStateFlow<RecipientLookupState>(RecipientLookupState.Idle)
    val recipientState: StateFlow<RecipientLookupState> = _recipientState.asStateFlow()

    private var pendingIdempotencyKey: String? = null
    private var lastAttemptSignature: String? = null

    fun loadBalance() = viewModelScope.launch {
        runCatching { transactionRepository.getBalance() }
            .onSuccess { user -> _availableBalance.value = user.balance }
    }

    fun lookupRecipient(handle: String) = viewModelScope.launch {
        val cleaned = handle.trim()
        if (cleaned.isBlank()) {
            _recipientState.value = RecipientLookupState.Idle
            return@launch
        }
        _recipientState.value = RecipientLookupState.Loading
        try {
            val summary = transactionRepository.lookupRecipient(cleaned)
            _recipientState.value = RecipientLookupState.Found(summary)
        } catch (ex: Exception) {
            _recipientState.value = RecipientLookupState.NotFound(ex.message ?: "Recipient not found")
        }
    }

    fun clearRecipientLookup() {
        _recipientState.value = RecipientLookupState.Idle
    }

    fun initiatePayment(
        recipientHandle: String,
        amount: String,
        pin: String,
        description: String? = null
    ) = viewModelScope.launch {
        _paymentState.value = PaymentState.Processing
        val signature = "${recipientHandle.trim().lowercase()}|${amount.trim()}|${description?.trim().orEmpty()}"
        if (pendingIdempotencyKey == null || lastAttemptSignature != signature) {
            pendingIdempotencyKey = UUID.randomUUID().toString()
            lastAttemptSignature = signature
        }
        val idempotencyKey = pendingIdempotencyKey!!

        val startMs = System.currentTimeMillis()
        try {
            val tx = transactionRepository.transferFunds(
                recipientHandle = recipientHandle,
                amount = amount,
                pin = pin,
                idempotencyKey = idempotencyKey,
                description = description
            )
            val elapsedMs = System.currentTimeMillis() - startMs
            if (elapsedMs < 1200L) {
                delay(1200L - elapsedMs)
            }
            pendingIdempotencyKey = null
            lastAttemptSignature = null
            _paymentState.value = PaymentState.Success(tx)
        } catch (ex: UnauthorizedException) {
            _paymentState.value = PaymentState.Unauthorized(ex.message ?: "Session expired")
        } catch (ex: Exception) {
            // Preserve pendingIdempotencyKey so retrying this exact attempt reuses the same key.
            _paymentState.value = PaymentState.Error(ex.message ?: "Payment failed")
        }
    }

    fun reset(clearIdempotencyKey: Boolean = true) {
        _paymentState.value = PaymentState.Idle
        if (clearIdempotencyKey) {
            pendingIdempotencyKey = null
            lastAttemptSignature = null
        }
    }
}

sealed class PaymentState {
    object Idle : PaymentState()
    object Processing : PaymentState()
    data class Success(val transaction: Transaction) : PaymentState()
    data class Error(val message: String) : PaymentState()
    data class Unauthorized(val message: String) : PaymentState()
}

sealed class RecipientLookupState {
    object Idle : RecipientLookupState()
    object Loading : RecipientLookupState()
    data class Found(val recipient: UserSummary) : RecipientLookupState()
    data class NotFound(val message: String) : RecipientLookupState()
}
