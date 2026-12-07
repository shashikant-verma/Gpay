package com.flowpay.viewmodel

import com.flowpay.data.local.DataStoreManager
import com.flowpay.data.models.Transaction
import com.flowpay.util.UpiPaymentData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ExternalUpiViewModel @Inject constructor(
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<ExternalUpiState>(ExternalUpiState.Idle)
    val uiState: StateFlow<ExternalUpiState> = _uiState.asStateFlow()

    private var activeData: UpiPaymentData? = null
    private var currentAttemptKey: String? = null
    private val completedSimulations = mutableMapOf<String, Transaction>()
    private val random = SecureRandom()

    fun startPreview(data: UpiPaymentData) {
        activeData = data
        currentAttemptKey = UUID.randomUUID().toString()
        _uiState.value = ExternalUpiState.Preview(data)
    }

    fun confirmSimulation(amountInput: String, simulateFailure: Boolean = false) = viewModelScope.launch {
        if (_uiState.value is ExternalUpiState.Processing) return@launch
        val data = activeData ?: return@launch
        val attemptKey = currentAttemptKey ?: UUID.randomUUID().toString().also { currentAttemptKey = it }

        completedSimulations[attemptKey]?.let { existing ->
            _uiState.value = ExternalUpiState.Success(existing)
            return@launch
        }

        val effectiveAmount = (data.amount ?: amountInput).trim().toBigDecimalOrNull()
        if (effectiveAmount == null || effectiveAmount <= BigDecimal.ZERO || effectiveAmount > BigDecimal("100000.00")) {
            _uiState.value = ExternalUpiState.Error("Enter a valid simulated amount between ₹0.01 and ₹100,000.00.")
            return@launch
        }

        _uiState.value = ExternalUpiState.Processing
        delay(1200L)

        if (simulateFailure) {
            _uiState.value = ExternalUpiState.Error("Simulated sandbox failure triggered. No funds were moved.")
            return@launch
        }

        val senderHandle = runCatching { dataStoreManager.getUserHandle() }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: "sandbox_user@flowpay"

        val formattedAmount = effectiveAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()
        val refId = generateExternalReferenceId()
        val nowIso = formatIsoNow()

        val simulatedTx = Transaction(
            transactionId = refId,
            senderHandle = senderHandle,
            recipientHandle = "EXTERNAL UPI QR — UNVERIFIED (${data.maskedUpiId})",
            amount = formattedAmount,
            timestamp = nowIso,
            status = "SIMULATED",
            type = "SENT",
            description = data.note ?: "Sandbox external UPI QR simulation",
            referenceId = refId
        )

        completedSimulations[attemptKey] = simulatedTx
        _uiState.value = ExternalUpiState.Success(simulatedTx)
    }

    fun retryPreview() {
        activeData?.let { _uiState.value = ExternalUpiState.Preview(it) }
    }

    fun reset() {
        activeData = null
        currentAttemptKey = null
        _uiState.value = ExternalUpiState.Idle
    }

    private fun generateExternalReferenceId(): String {
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val datePart = fmt.format(Date())
        val hex = String.format(Locale.US, "%06X", random.nextInt(0x1000000))
        return "SIM-EXT-$datePart-$hex"
    }

    private fun formatIsoNow(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date())
    }
}

sealed class ExternalUpiState {
    object Idle : ExternalUpiState()
    data class Preview(val data: UpiPaymentData) : ExternalUpiState()
    object Processing : ExternalUpiState()
    data class Success(val transaction: Transaction) : ExternalUpiState()
    data class Error(val message: String) : ExternalUpiState()
}
