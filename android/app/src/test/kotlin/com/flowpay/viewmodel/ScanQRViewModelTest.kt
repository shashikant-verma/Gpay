package com.flowpay.viewmodel

import com.flowpay.util.QrParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanQRViewModelTest {

    @Test
    fun `external UPI QR transitions to ExternalUpiDetected`() {
        val vm = ScanQRViewModel()
        vm.onQRScanned("upi://pay?pa=demo@example&pn=Demo%20Merchant&am=10.00&cu=INR")

        val state = vm.scanState.value
        assertTrue(state is ScanQrState.ExternalUpiDetected)
        assertEquals("de***@example", (state as ScanQrState.ExternalUpiDetected).data.maskedUpiId)
    }

    @Test
    fun `invalid QR transitions to InvalidQr and resetScan restores Scanning`() {
        val vm = ScanQRViewModel()
        vm.onQRScanned("https://evil.example/phish")

        assertTrue(vm.scanState.value is ScanQrState.InvalidQr)
        vm.resetScan()
        assertTrue(vm.scanState.value is ScanQrState.Scanning)
    }
}
