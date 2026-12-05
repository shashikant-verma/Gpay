package com.flowpay.viewmodel

import androidx.lifecycle.ViewModel
import com.flowpay.util.QRCodeGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class ScanQRViewModel @Inject constructor() : ViewModel() {

    private val _scannedHandle = MutableStateFlow<String?>(null)
    val scannedHandle: StateFlow<String?> = _scannedHandle.asStateFlow()

    fun onQRScanned(qrData: String) {
        if (_scannedHandle.value != null) return
        val handle = QRCodeGenerator.parseHandleFromUri(qrData)
        if (!handle.isNullOrBlank()) {
            _scannedHandle.value = handle
        }
    }

    fun clearScanned() {
        _scannedHandle.value = null
    }
}
