package com.flowpay.viewmodel

import com.flowpay.data.local.TokenRepository
import com.flowpay.data.models.AuthResponse
import com.flowpay.data.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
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
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val authRepository: AuthRepository = mockk()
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
    fun `signup saves session and emits SignupSuccess`() = runTest {
        coEvery { authRepository.signup("John Doe", "+919876543210", "1234") } returns AuthResponse(
            id = 1L,
            handle = "john_doe@flowpay",
            name = "John Doe",
            balance = "10000.00",
            jwtToken = "jwt-abc-123"
        )

        val viewModel = AuthViewModel(authRepository, tokenRepository)
        viewModel.signup("John Doe", "+919876543210", "1234")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is AuthUiState.SignupSuccess)
        assertEquals("john_doe@flowpay", (state as AuthUiState.SignupSuccess).user.handle)
        coVerify { tokenRepository.saveSession("jwt-abc-123", 1L, "john_doe@flowpay") }
    }

    @Test
    fun `signin failure emits Error state`() = runTest {
        coEvery { authRepository.signin("+919876543210", "9999", null) } throws
            IllegalStateException("Phone number or PIN is incorrect.")

        val viewModel = AuthViewModel(authRepository, tokenRepository)
        viewModel.signin("+919876543210", "9999")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is AuthUiState.Error)
        assertEquals("Phone number or PIN is incorrect.", (state as AuthUiState.Error).message)
    }
}
