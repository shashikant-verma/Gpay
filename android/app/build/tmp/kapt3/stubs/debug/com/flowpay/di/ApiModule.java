package com.flowpay.di;

import com.flowpay.data.api.ApiClient;
import com.flowpay.data.api.ApiService;
import com.flowpay.data.local.DataStoreManager;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@dagger.Module()
@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u0018\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\b\u00c7\u0002\u0018\u00002\u00020\u0001B\u0007\b\u0002\u00a2\u0006\u0002\u0010\u0002J\u0010\u0010\u0003\u001a\u00020\u00042\u0006\u0010\u0005\u001a\u00020\u0006H\u0007\u00a8\u0006\u0007"}, d2 = {"Lcom/flowpay/di/ApiModule;", "", "()V", "provideApiService", "Lcom/flowpay/data/api/ApiService;", "dataStoreManager", "Lcom/flowpay/data/local/DataStoreManager;", "app_debug"})
@dagger.hilt.InstallIn(value = {dagger.hilt.components.SingletonComponent.class})
public final class ApiModule {
    @org.jetbrains.annotations.NotNull()
    public static final com.flowpay.di.ApiModule INSTANCE = null;
    
    private ApiModule() {
        super();
    }
    
    @dagger.Provides()
    @javax.inject.Singleton()
    @org.jetbrains.annotations.NotNull()
    public final com.flowpay.data.api.ApiService provideApiService(@org.jetbrains.annotations.NotNull()
    com.flowpay.data.local.DataStoreManager dataStoreManager) {
        return null;
    }
}