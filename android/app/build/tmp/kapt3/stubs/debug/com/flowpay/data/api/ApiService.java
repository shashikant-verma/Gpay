package com.flowpay.data.api;

import com.flowpay.data.models.ApiResponse;
import com.flowpay.data.models.AuthResponse;
import com.flowpay.data.models.SigninRequest;
import com.flowpay.data.models.SignupRequest;
import com.flowpay.data.models.TransactionDetail;
import com.flowpay.data.models.TransactionHistoryResponse;
import com.flowpay.data.models.TransferRequest;
import com.flowpay.data.models.TransferResponse;
import com.flowpay.data.models.User;
import com.flowpay.data.models.UserSummary;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000^\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\b\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\bf\u0018\u00002\u00020\u0001J\u0014\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00a7@\u00a2\u0006\u0002\u0010\u0005J\u001e\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00070\u00032\b\b\u0001\u0010\b\u001a\u00020\tH\u00a7@\u00a2\u0006\u0002\u0010\nJ4\u0010\u000b\u001a\b\u0012\u0004\u0012\u00020\f0\u00032\b\b\u0003\u0010\r\u001a\u00020\u000e2\b\b\u0003\u0010\u000f\u001a\u00020\u000e2\n\b\u0003\u0010\u0010\u001a\u0004\u0018\u00010\tH\u00a7@\u00a2\u0006\u0002\u0010\u0011J\u001e\u0010\u0012\u001a\b\u0012\u0004\u0012\u00020\u00130\u00032\b\b\u0001\u0010\u0014\u001a\u00020\tH\u00a7@\u00a2\u0006\u0002\u0010\nJ\u001e\u0010\u0015\u001a\b\u0012\u0004\u0012\u00020\u00160\u00032\b\b\u0001\u0010\u0017\u001a\u00020\u0018H\u00a7@\u00a2\u0006\u0002\u0010\u0019J\u001e\u0010\u001a\u001a\b\u0012\u0004\u0012\u00020\u00160\u00032\b\b\u0001\u0010\u0017\u001a\u00020\u001bH\u00a7@\u00a2\u0006\u0002\u0010\u001cJ(\u0010\u001d\u001a\b\u0012\u0004\u0012\u00020\u001e0\u00032\b\b\u0001\u0010\u001f\u001a\u00020\t2\b\b\u0001\u0010\u0017\u001a\u00020 H\u00a7@\u00a2\u0006\u0002\u0010!\u00a8\u0006\""}, d2 = {"Lcom/flowpay/data/api/ApiService;", "", "getBalance", "Lcom/flowpay/data/models/ApiResponse;", "Lcom/flowpay/data/models/User;", "(Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "getTransactionDetail", "Lcom/flowpay/data/models/TransactionDetail;", "referenceId", "", "(Ljava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "getTransactions", "Lcom/flowpay/data/models/TransactionHistoryResponse;", "limit", "", "offset", "status", "(IILjava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "getUser", "Lcom/flowpay/data/models/UserSummary;", "handle", "signin", "Lcom/flowpay/data/models/AuthResponse;", "request", "Lcom/flowpay/data/models/SigninRequest;", "(Lcom/flowpay/data/models/SigninRequest;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "signup", "Lcom/flowpay/data/models/SignupRequest;", "(Lcom/flowpay/data/models/SignupRequest;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "transferFunds", "Lcom/flowpay/data/models/TransferResponse;", "idempotencyKey", "Lcom/flowpay/data/models/TransferRequest;", "(Ljava/lang/String;Lcom/flowpay/data/models/TransferRequest;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "app_debug"})
public abstract interface ApiService {
    
    @retrofit2.http.POST(value = "auth/signup")
    @org.jetbrains.annotations.Nullable()
    public abstract java.lang.Object signup(@retrofit2.http.Body()
    @org.jetbrains.annotations.NotNull()
    com.flowpay.data.models.SignupRequest request, @org.jetbrains.annotations.NotNull()
    kotlin.coroutines.Continuation<? super com.flowpay.data.models.ApiResponse<com.flowpay.data.models.AuthResponse>> $completion);
    
    @retrofit2.http.POST(value = "auth/signin")
    @org.jetbrains.annotations.Nullable()
    public abstract java.lang.Object signin(@retrofit2.http.Body()
    @org.jetbrains.annotations.NotNull()
    com.flowpay.data.models.SigninRequest request, @org.jetbrains.annotations.NotNull()
    kotlin.coroutines.Continuation<? super com.flowpay.data.models.ApiResponse<com.flowpay.data.models.AuthResponse>> $completion);
    
    @retrofit2.http.GET(value = "user/{handle}")
    @org.jetbrains.annotations.Nullable()
    public abstract java.lang.Object getUser(@retrofit2.http.Path(value = "handle")
    @org.jetbrains.annotations.NotNull()
    java.lang.String handle, @org.jetbrains.annotations.NotNull()
    kotlin.coroutines.Continuation<? super com.flowpay.data.models.ApiResponse<com.flowpay.data.models.UserSummary>> $completion);
    
    @retrofit2.http.GET(value = "user/balance")
    @org.jetbrains.annotations.Nullable()
    public abstract java.lang.Object getBalance(@org.jetbrains.annotations.NotNull()
    kotlin.coroutines.Continuation<? super com.flowpay.data.models.ApiResponse<com.flowpay.data.models.User>> $completion);
    
    @retrofit2.http.POST(value = "transactions/transfer")
    @org.jetbrains.annotations.Nullable()
    public abstract java.lang.Object transferFunds(@retrofit2.http.Header(value = "Idempotency-Key")
    @org.jetbrains.annotations.NotNull()
    java.lang.String idempotencyKey, @retrofit2.http.Body()
    @org.jetbrains.annotations.NotNull()
    com.flowpay.data.models.TransferRequest request, @org.jetbrains.annotations.NotNull()
    kotlin.coroutines.Continuation<? super com.flowpay.data.models.ApiResponse<com.flowpay.data.models.TransferResponse>> $completion);
    
    @retrofit2.http.GET(value = "transactions")
    @org.jetbrains.annotations.Nullable()
    public abstract java.lang.Object getTransactions(@retrofit2.http.Query(value = "limit")
    int limit, @retrofit2.http.Query(value = "offset")
    int offset, @retrofit2.http.Query(value = "status")
    @org.jetbrains.annotations.Nullable()
    java.lang.String status, @org.jetbrains.annotations.NotNull()
    kotlin.coroutines.Continuation<? super com.flowpay.data.models.ApiResponse<com.flowpay.data.models.TransactionHistoryResponse>> $completion);
    
    @retrofit2.http.GET(value = "transactions/{referenceId}")
    @org.jetbrains.annotations.Nullable()
    public abstract java.lang.Object getTransactionDetail(@retrofit2.http.Path(value = "referenceId")
    @org.jetbrains.annotations.NotNull()
    java.lang.String referenceId, @org.jetbrains.annotations.NotNull()
    kotlin.coroutines.Continuation<? super com.flowpay.data.models.ApiResponse<com.flowpay.data.models.TransactionDetail>> $completion);
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 3, xi = 48)
    public static final class DefaultImpls {
    }
}