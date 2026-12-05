package com.flowpay.data.repository

import com.flowpay.data.api.ApiService
import com.flowpay.data.models.ApiResponse
import com.flowpay.data.models.Transaction
import com.flowpay.data.models.TransferRequest
import com.flowpay.data.models.User
import com.google.gson.Gson
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    private val apiService: ApiService
) {
    private val gson = Gson()

    suspend fun getBalance(): User {
        val response = apiService.getBalance()
        if (response.success && response.data != null) {
            return response.data
        }
        throw IllegalStateException(response.message ?: response.error ?: "Failed to load balance")
    }

    suspend fun getTransactions(limit: Int = 20, offset: Int = 0): List<Transaction> {
        val response = apiService.getTransactions(limit = limit, offset = offset)
        if (response.success && response.data != null) {
            return response.data.transactions
        }
        throw IllegalStateException(response.message ?: response.error ?: "Failed to load transactions")
    }

    suspend fun transferFunds(
        recipientHandle: String,
        amount: String,
        pin: String,
        idempotencyKey: String,
        description: String? = null
    ): Transaction {
        try {
            val response = apiService.transferFunds(
                idempotencyKey = idempotencyKey,
                request = TransferRequest(
                    recipientHandle = recipientHandle.trim(),
                    amount = amount.trim(),
                    pin = pin,
                    description = description?.trim()
                )
            )
            if (response.success && response.data != null) {
                val data = response.data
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
            throw IllegalStateException(response.message ?: response.error ?: "Payment failed")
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
        return ex.message() ?: "Payment failed (${ex.code()})"
    }
}
