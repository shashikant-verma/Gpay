package com.flowpay.viewmodel;

import com.flowpay.data.local.TokenRepository;
import com.flowpay.data.models.AuthResponse;
import com.flowpay.data.repository.AuthRepository;
import kotlinx.coroutines.Dispatchers;
import kotlinx.coroutines.ExperimentalCoroutinesApi;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000,\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\b\u0007\u0018\u00002\u00020\u0001B\u0005\u00a2\u0006\u0002\u0010\u0002J\b\u0010\t\u001a\u00020\nH\u0007J\f\u0010\u000b\u001a\u00060\nj\u0002`\fH\u0007J\f\u0010\r\u001a\u00060\nj\u0002`\fH\u0007J\b\u0010\u000e\u001a\u00020\nH\u0007R\u000e\u0010\u0003\u001a\u00020\u0004X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0005\u001a\u00020\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\bX\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006\u000f"}, d2 = {"Lcom/flowpay/viewmodel/AuthViewModelTest;", "", "()V", "authRepository", "Lcom/flowpay/data/repository/AuthRepository;", "testDispatcher", "Lkotlinx/coroutines/test/TestDispatcher;", "tokenRepository", "Lcom/flowpay/data/local/TokenRepository;", "setUp", "", "signin failure emits Error state", "Lkotlinx/coroutines/test/TestResult;", "signup saves session and emits SignupSuccess", "tearDown", "app_debugUnitTest"})
@kotlin.OptIn(markerClass = {kotlinx.coroutines.ExperimentalCoroutinesApi.class})
public final class AuthViewModelTest {
    @org.jetbrains.annotations.NotNull()
    private final kotlinx.coroutines.test.TestDispatcher testDispatcher = null;
    @org.jetbrains.annotations.NotNull()
    private final com.flowpay.data.repository.AuthRepository authRepository = null;
    @org.jetbrains.annotations.NotNull()
    private final com.flowpay.data.local.TokenRepository tokenRepository = null;
    
    public AuthViewModelTest() {
        super();
    }
    
    @org.junit.Before()
    public final void setUp() {
    }
    
    @org.junit.After()
    public final void tearDown() {
    }
}