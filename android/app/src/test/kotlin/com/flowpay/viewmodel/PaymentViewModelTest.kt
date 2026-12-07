package com.flowpay.viewmodel

import com.flowpay.data.models.Transaction
import com.flowpay.data.models.UserSummary
import com.flowpay.data.repository.TransactionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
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
class PaymentViewModelTest {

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
    fun `initiatePayment emits Success with transaction`() = runTest {
        val expectedTx = Transaction(
            transactionId = "SIM-20261204-XYZ999",
            senderHandle = "alice@flowpay",
            recipientHandle = "bob@flowpay",
            amount = "500.00",
            timestamp = "2026-12-04T15:00:00Z",
            status = "SUCCESS",
            type = "SENT",
            referenceId = "SIM-20261204-XYZ999"
        )
        coEvery {
            transactionRepository.transferFunds("bob", "500.00", "1234", any(), null)
        } returns expectedTx

        val viewModel = PaymentViewModel(transactionRepository)
        viewModel.initiatePayment("bob", "500.00", "1234")
        advanceUntilIdle()

        val state = viewModel.paymentState.value
        assertTrue(state is PaymentState.Success)
        assertEquals("SIM-20261204-XYZ999", (state as PaymentState.Success).transaction.transactionId)
    }

    @Test
    fun `initiatePayment failure emits Error state`() = runTest {
        coEvery {
            transactionRepository.transferFunds("bob", "99999.00", "1234", any(), null)
        } throws IllegalStateException("Insufficient balance")

        val viewModel = PaymentViewModel(transactionRepository)
        viewModel.initiatePayment("bob", "99999.00", "1234")
        advanceUntilIdle()

        val state = viewModel.paymentState.value
        assertTrue(state is PaymentState.Error)
        assertEquals("Insufficient balance", (state as PaymentState.Error).message)
    }

    @Test
    fun `retry after failure reuses exact same idempotencyKey`() = runTest {
        val keySlot1 = slot<String>()
        val keySlot2 = slot<String>()
        val expectedTx = Transaction(
            transactionId = "SIM-20261205-RETRY1",
            senderHandle = "alice@flowpay",
            recipientHandle = "bob@flowpay",
            amount = "100.00",
            timestamp = "2026-12-05T14:00:00Z",
            status = "SUCCESS",
            type = "SENT",
            referenceId = "SIM-20261205-RETRY1"
        )
        coEvery {
            transactionRepository.transferFunds("bob", "100.00", "1234", capture(keySlot1), null)
        } throws IllegalStateException("Network error") andThenThrows IllegalStateException("Network error")

        val viewModel = PaymentViewModel(transactionRepository)
        viewModel.initiatePayment("bob", "100.00", "1234")
        advanceUntilIdle()
        assertTrue(viewModel.paymentState.value is PaymentState.Error)

        coEvery {
            transactionRepository.transferFunds("bob", "100.00", "1234", capture(keySlot2), null)
        } returns expectedTx

        viewModel.reset(clearIdempotencyKey = false)
        viewModel.initiatePayment("bob", "100.00", "1234")
        advanceUntilIdle()

        assertTrue(viewModel.paymentState.value is PaymentState.Success)
        assertEquals(keySlot1.captured, keySlot2.captured)
    }

    @Test
    fun `lookupRecipient emits Found with UserSummary`() = runTest {
        coEvery { transactionRepository.lookupRecipient("bob") } returns
            UserSummary(id = 2L, handle = "bob@flowpay", name = "Bob")

        val viewModel = PaymentViewModel(transactionRepository)
        viewModel.lookupRecipient("bob")
        advanceUntilIdle()

        val state = viewModel.recipientState.value
        assertTrue(state is RecipientLookupState.Found)
        assertEquals("bob@flowpay", (state as RecipientLookupState.Found).recipient.handle)
        coVerify(exactly = 1) { transactionRepository.lookupRecipient("bob") }
    }
}
