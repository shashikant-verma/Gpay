package com.flowpay.viewmodel

import com.flowpay.data.models.TransactionDetail
import com.flowpay.data.repository.TransactionRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class TransactionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val transactionRepository: TransactionRepository = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadDetail emits Success with TransactionDetail`() = runTest {
        coEvery { transactionRepository.getTransactionDetail("SIM-20261205-ABC123") } returns TransactionDetail(
            transactionId = "SIM-20261205-ABC123",
            referenceId = "SIM-20261205-ABC123",
            senderHandle = "alice@flowpay",
            recipientHandle = "bob@flowpay",
            amount = "500.00",
            type = "SENT",
            description = "Lunch",
            status = "SUCCESS",
            senderBalanceBefore = "10000.00",
            senderBalanceAfter = "9500.00",
            disclaimer = "DEMO TRANSACTION — SIMULATED FUNDS ONLY",
            timestamp = "2026-12-05T14:00:00Z"
        )

        val viewModel = TransactionViewModel(transactionRepository)
        viewModel.loadDetail("SIM-20261205-ABC123")
        advanceUntilIdle()

        val state = viewModel.detailState.value
        assertTrue(state is TransactionDetailState.Success)
        assertEquals("SIM-20261205-ABC123", (state as TransactionDetailState.Success).detail.referenceId)
    }
}
