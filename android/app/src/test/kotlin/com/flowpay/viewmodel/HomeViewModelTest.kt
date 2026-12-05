package com.flowpay.viewmodel

import com.flowpay.data.local.TokenRepository
import com.flowpay.data.models.Transaction
import com.flowpay.data.models.User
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
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val transactionRepository: TransactionRepository = mockk()
    private val tokenRepository: TokenRepository = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadDashboard emits Success with balance and transactions`() = runTest {
        coEvery { transactionRepository.getBalance() } returns User(
            id = 1L,
            handle = "john_doe@flowpay",
            balance = "9500.00"
        )
        coEvery { transactionRepository.getTransactions(20, 0) } returns listOf(
            Transaction(
                transactionId = "SIM-20261204-ABC123",
                senderHandle = "john_doe@flowpay",
                recipientHandle = "jane_smith@flowpay",
                amount = "500.00",
                timestamp = "2026-12-04T14:30:00Z",
                status = "SUCCESS",
                type = "SENT",
                referenceId = "SIM-20261204-ABC123"
            )
        )

        val viewModel = HomeViewModel(transactionRepository, tokenRepository)
        viewModel.loadDashboard()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is HomeUiState.Success)
        val success = state as HomeUiState.Success
        assertEquals("9500.00", success.balance)
        assertEquals(1, success.transactions.size)
    }
}
