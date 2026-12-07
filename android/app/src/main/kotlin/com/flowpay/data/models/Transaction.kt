package com.flowpay.data.models

import com.google.gson.annotations.SerializedName

data class Transaction(
    @SerializedName("transaction_id") val transactionId: String,
    @SerializedName("sender_handle") val senderHandle: String,
    @SerializedName("recipient_handle") val recipientHandle: String,
    val amount: String,
    val timestamp: String,
    val status: String,
    val type: String,
    val description: String? = null,
    @SerializedName("reference_id") val referenceId: String? = null
)

data class Pagination(
    val total: Long,
    val limit: Int,
    val offset: Int,
    @SerializedName("has_more") val hasMore: Boolean
)

data class TransactionHistoryResponse(
    val transactions: List<Transaction>,
    val pagination: Pagination
)

data class TransferRequest(
    @SerializedName("recipient_handle") val recipientHandle: String,
    val amount: String,
    val pin: String,
    val description: String? = null
)

data class PartyBalance(
    val handle: String,
    @SerializedName("balance_after") val balanceAfter: String
)

data class TransferResponse(
    @SerializedName("transaction_id") val transactionId: String,
    val sender: PartyBalance,
    val recipient: PartyBalance,
    val amount: String,
    val timestamp: String,
    val status: String,
    val disclaimer: String
)

data class TransactionDetail(
    @SerializedName("transaction_id") val transactionId: String,
    @SerializedName("reference_id") val referenceId: String,
    @SerializedName("sender_handle") val senderHandle: String,
    @SerializedName("recipient_handle") val recipientHandle: String,
    val amount: String,
    val type: String,
    val description: String? = null,
    val status: String,
    @SerializedName("sender_balance_before") val senderBalanceBefore: String? = null,
    @SerializedName("sender_balance_after") val senderBalanceAfter: String? = null,
    @SerializedName("recipient_balance_before") val recipientBalanceBefore: String? = null,
    @SerializedName("recipient_balance_after") val recipientBalanceAfter: String? = null,
    val disclaimer: String,
    val timestamp: String
)
