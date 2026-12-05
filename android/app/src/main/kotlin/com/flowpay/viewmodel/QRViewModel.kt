package com.flowpay.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowpay.data.local.DataStoreManager
import com.flowpay.util.QRCodeGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QRViewModel @Inject constructor(
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<QRUiState>(QRUiState.Loading)
    val uiState: StateFlow<QRUiState> = _uiState.asStateFlow()

    fun loadMyQR() = viewModelScope.launch {
        _uiState.value = QRUiState.Loading
        val handle = dataStoreManager.getUserHandle()
        if (handle.isNullOrBlank()) {
            _uiState.value = QRUiState.Error("User handle not found. Please sign in again.")
            return@launch
        }
        val uri = QRCodeGenerator.buildPayUri(handle)
        val bitmap = QRCodeGenerator.generateQRCode(uri)
        _uiState.value = QRUiState.Success(handle = handle, payUri = uri, qrCodeBitmap = bitmap)
    }
}

sealed class QRUiState {
    object Loading : QRUiState()
    data class Success(
        val handle: String,
        val payUri: String,
        val qrCodeBitmap: Bitmap
    ) : QRUiState()
    data class Error(val message: String) : QRUiState()
}
