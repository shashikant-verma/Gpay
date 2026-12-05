package com.flowpay.data.repository

import com.flowpay.data.api.ApiService
import com.flowpay.data.models.ApiResponse
import com.flowpay.data.models.AuthResponse
import com.flowpay.data.models.SigninRequest
import com.flowpay.data.models.SignupRequest
import com.google.gson.Gson
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val apiService: ApiService
) {
    private val gson = Gson()

    suspend fun signup(name: String, phone: String, pin: String): AuthResponse {
        return executeAuthCall {
            apiService.signup(SignupRequest(name = name.trim(), phoneNumber = phone.trim(), pin = pin))
        }
    }

    suspend fun signin(phone: String, pin: String, fcmToken: String? = null): AuthResponse {
        return executeAuthCall {
            apiService.signin(SigninRequest(phoneNumber = phone.trim(), pin = pin, fcmToken = fcmToken))
        }
    }

    private inline fun executeAuthCall(block: () -> ApiResponse<AuthResponse>): AuthResponse {
        try {
            val response = block()
            if (response.success && response.data != null) {
                return response.data
            }
            throw IllegalStateException(response.message ?: response.error ?: "Authentication failed")
        } catch (ex: HttpException) {
            throw IllegalStateException(extractErrorMessage(ex), ex)
        }
    }

    private fun extractErrorMessage(ex: HttpException): String {
        val raw = ex.response()?.errorBody()?.string()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val parsed = gson.fromJson(raw, ApiResponse::class.java)
                if (!parsed.message.isNullOrBlank()) return parsed.message
            }
        }
        return ex.message() ?: "Request failed (${ex.code()})"
    }
}
