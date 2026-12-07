package com.flowpay.viewmodel

import androidx.lifecycle.ViewModel
import com.flowpay.util.QrParseResult
import com.flowpay.util.UpiPaymentData
import com.flowpay.util.UpiQrParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class ScanQRViewModel @Inject constructor() : ViewModel() {

    private val _scanState = MutableStateFlow<ScanQrState>(ScanQrState.Scanning)
    val scanState: StateFlow<ScanQrState> = _scanState.asStateFlow()

    fun onQRScanned(qrData: String) {
        if (_scanState.value !is ScanQrState.Scanning) return
        _scanState.value = when (val result = UpiQrParser.parse(qrData)) {
            is QrParseResult.FlowPayQr -> ScanQrState.FlowPayDetected(result.handle)
            is QrParseResult.ExternalUpiQr -> ScanQrState.ExternalUpiDetected(result.data)
            is QrParseResult.InvalidQr -> ScanQrState.InvalidQr(result.reason)
        }
    }

    fun resetScan() {
        _scanState.value = ScanQrState.Scanning
    }
}

sealed class ScanQrState {
    object Scanning : ScanQrState()
    data class FlowPayDetected(val handle: String) : ScanQrState()
    data class ExternalUpiDetected(val data: UpiPaymentData) : ScanQrState()
    data class InvalidQr(val reason: String) : ScanQrState()
}
