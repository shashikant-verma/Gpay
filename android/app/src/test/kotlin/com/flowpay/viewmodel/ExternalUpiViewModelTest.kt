package com.flowpay.viewmodel

import com.flowpay.data.local.DataStoreManager
import com.flowpay.util.UpiPaymentData
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExternalUpiViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dataStoreManager: DataStoreManager = mockk()

    private val syntheticData = UpiPaymentData(
        upiId = "demo@example",
        maskedUpiId = "de***@example",
        payeeName = "Demo Merchant",
        amount = "10.00",
        currency = "INR"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { dataStoreManager.getUserHandle() } returns "alice@flowpay"
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `confirmSimulation produces unverified sandbox receipt and prevents duplicate taps`() = runTest {
        val vm = ExternalUpiViewModel(dataStoreManager)
        vm.startPreview(syntheticData)
        assertTrue(vm.uiState.value is ExternalUpiState.Preview)

        vm.confirmSimulation("10.00")
        advanceTimeBy(200)
        assertTrue(vm.uiState.value is ExternalUpiState.Processing)

        // Second tap while processing is ignored
        vm.confirmSimulation("10.00")
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state is ExternalUpiState.Success)
        val tx = (state as ExternalUpiState.Success).transaction
        assertTrue(tx.referenceId!!.startsWith("SIM-EXT-"))
        assertEquals("SIMULATED", tx.status)
        assertTrue(tx.recipientHandle.startsWith("EXTERNAL UPI QR — UNVERIFIED"))

        // Repeated confirmation after completion returns the same transaction ID
        vm.confirmSimulation("10.00")
        advanceUntilIdle()
        assertEquals(tx.transactionId, (vm.uiState.value as ExternalUpiState.Success).transaction.transactionId)
    }

    @Test
    fun `simulated failure allows retryPreview and cancel reset`() = runTest {
        val vm = ExternalUpiViewModel(dataStoreManager)
        vm.startPreview(syntheticData.copy(amount = null))

        vm.confirmSimulation("0.00")
        advanceUntilIdle()
        assertTrue(vm.uiState.value is ExternalUpiState.Error)

        vm.retryPreview()
        assertTrue(vm.uiState.value is ExternalUpiState.Preview)

        vm.reset()
        assertTrue(vm.uiState.value is ExternalUpiState.Idle)
    }
}
