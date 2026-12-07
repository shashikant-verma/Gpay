package com.flowpay.data.repository

import com.flowpay.data.api.ApiService
import com.flowpay.data.models.ApiResponse
import com.flowpay.data.models.Transaction
import com.flowpay.data.models.TransactionDetail
import com.flowpay.data.models.TransferRequest
import com.flowpay.data.models.User
import com.flowpay.data.models.UserSummary
import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

class UnauthorizedException(message: String) : IllegalStateException(message)

@Singleton
class TransactionRepository @Inject constructor(
    private val apiService: ApiService
) {
    private val gson = Gson()

    suspend fun lookupRecipient(handle: String): UserSummary {
        val cleaned = handle.trim().removePrefix("@")
        return executeCall("Recipient not found") { apiService.getUser(cleaned) }
    }

    suspend fun getBalance(): User {
        return executeCall("Failed to load balance") { apiService.getBalance() }
    }

    suspend fun getTransactions(limit: Int = 20, offset: Int = 0): List<Transaction> {
        val history = executeCall("Failed to load transactions") {
            apiService.getTransactions(limit = limit, offset = offset)
        }
        return history.transactions
    }

    suspend fun getTransactionDetail(referenceId: String): TransactionDetail {
        return executeCall("Failed to load transaction details") {
            apiService.getTransactionDetail(referenceId)
        }
    }

    suspend fun transferFunds(
        recipientHandle: String,
        amount: String,
        pin: String,
        idempotencyKey: String,
        description: String? = null
    ): Transaction {
        val data = executeCall("Payment failed") {
            apiService.transferFunds(
                idempotencyKey = idempotencyKey,
                request = TransferRequest(
                    recipientHandle = recipientHandle.trim(),
                    amount = amount.trim(),
                    pin = pin,
                    description = description?.trim()?.takeIf { it.isNotBlank() }
                )
            )
        }
        return Transaction(
            transactionId = data.transactionId,
            senderHandle = data.sender.handle,
            recipientHandle = data.recipient.handle,
            amount = data.amount,
            timestamp = data.timestamp,
            status = data.status,
            type = "SENT",
            description = description,
            referenceId = data.transactionId
        )
    }

    private inline fun <T> executeCall(fallbackError: String, block: () -> ApiResponse<T>): T {
        try {
            val response = block()
            if (response.success && response.data != null) {
                return response.data
            }
            throw IllegalStateException(response.message ?: response.error ?: fallbackError)
        } catch (ex: HttpException) {
            val message = extractErrorMessage(ex) ?: fallbackError
            if (ex.code() == 401 && !message.contains("PIN", ignoreCase = true)) {
                throw UnauthorizedException(message)
            }
            throw IllegalStateException(message, ex)
        } catch (ex: IOException) {
            throw IllegalStateException("Network error. Please check your connection and try again.", ex)
        }
    }

    private fun extractErrorMessage(ex: HttpException): String? {
        val raw = ex.response()?.errorBody()?.string()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val parsed = gson.fromJson(raw, ApiResponse::class.java)
                if (!parsed.message.isNullOrBlank()) return parsed.message
            }
        }
        return ex.message()
    }
}
