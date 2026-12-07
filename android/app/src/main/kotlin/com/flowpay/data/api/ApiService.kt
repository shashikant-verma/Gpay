package com.flowpay.data.api

import com.flowpay.data.models.ApiResponse
import com.flowpay.data.models.AuthResponse
import com.flowpay.data.models.SigninRequest
import com.flowpay.data.models.SignupRequest
import com.flowpay.data.models.TransactionDetail
import com.flowpay.data.models.TransactionHistoryResponse
import com.flowpay.data.models.TransferRequest
import com.flowpay.data.models.TransferResponse
import com.flowpay.data.models.User
import com.flowpay.data.models.UserSummary
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("auth/signup")
    suspend fun signup(@Body request: SignupRequest): ApiResponse<AuthResponse>

    @POST("auth/signin")
    suspend fun signin(@Body request: SigninRequest): ApiResponse<AuthResponse>

    @GET("user/{handle}")
    suspend fun getUser(@Path("handle") handle: String): ApiResponse<UserSummary>

    @GET("user/balance")
    suspend fun getBalance(): ApiResponse<User>

    @POST("transactions/transfer")
    suspend fun transferFunds(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: TransferRequest
    ): ApiResponse<TransferResponse>

    @GET("transactions")
    suspend fun getTransactions(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("status") status: String? = null
    ): ApiResponse<TransactionHistoryResponse>

    @GET("transactions/{referenceId}")
    suspend fun getTransactionDetail(@Path("referenceId") referenceId: String): ApiResponse<TransactionDetail>
}
