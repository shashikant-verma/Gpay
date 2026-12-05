package com.flowpay.di

import com.flowpay.data.api.ApiClient
import com.flowpay.data.api.ApiService
import com.flowpay.data.local.DataStoreManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ApiModule {

    @Provides
    @Singleton
    fun provideApiService(dataStoreManager: DataStoreManager): ApiService {
        return ApiClient.createRetrofitService { dataStoreManager.getJwtToken() }
    }
}
