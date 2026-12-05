package com.flowpay.di

import com.flowpay.data.api.ApiService
import com.flowpay.data.repository.AuthRepository
import com.flowpay.data.repository.TransactionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideAuthRepository(apiService: ApiService): AuthRepository = AuthRepository(apiService)

    @Provides
    @Singleton
    fun provideTransactionRepository(apiService: ApiService): TransactionRepository =
        TransactionRepository(apiService)
}
