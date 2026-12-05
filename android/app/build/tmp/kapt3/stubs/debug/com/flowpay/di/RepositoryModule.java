package com.flowpay.di;

import com.flowpay.data.api.ApiService;
import com.flowpay.data.repository.AuthRepository;
import com.flowpay.data.repository.TransactionRepository;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@dagger.Module()
@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u001e\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\b\u00c7\u0002\u0018\u00002\u00020\u0001B\u0007\b\u0002\u00a2\u0006\u0002\u0010\u0002J\u0010\u0010\u0003\u001a\u00020\u00042\u0006\u0010\u0005\u001a\u00020\u0006H\u0007J\u0010\u0010\u0007\u001a\u00020\b2\u0006\u0010\u0005\u001a\u00020\u0006H\u0007\u00a8\u0006\t"}, d2 = {"Lcom/flowpay/di/RepositoryModule;", "", "()V", "provideAuthRepository", "Lcom/flowpay/data/repository/AuthRepository;", "apiService", "Lcom/flowpay/data/api/ApiService;", "provideTransactionRepository", "Lcom/flowpay/data/repository/TransactionRepository;", "app_debug"})
@dagger.hilt.InstallIn(value = {dagger.hilt.components.SingletonComponent.class})
public final class RepositoryModule {
    @org.jetbrains.annotations.NotNull()
    public static final com.flowpay.di.RepositoryModule INSTANCE = null;
    
    private RepositoryModule() {
        super();
    }
    
    @dagger.Provides()
    @javax.inject.Singleton()
    @org.jetbrains.annotations.NotNull()
    public final com.flowpay.data.repository.AuthRepository provideAuthRepository(@org.jetbrains.annotations.NotNull()
    com.flowpay.data.api.ApiService apiService) {
        return null;
    }
    
    @dagger.Provides()
    @javax.inject.Singleton()
    @org.jetbrains.annotations.NotNull()
    public final com.flowpay.data.repository.TransactionRepository provideTransactionRepository(@org.jetbrains.annotations.NotNull()
    com.flowpay.data.api.ApiService apiService) {
        return null;
    }
}