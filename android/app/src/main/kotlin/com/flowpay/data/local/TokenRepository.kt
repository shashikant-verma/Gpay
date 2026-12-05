package com.flowpay.data.local

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenRepository @Inject constructor(
    private val dataStoreManager: DataStoreManager
) {
    val jwtTokenFlow: Flow<String?> = dataStoreManager.jwtTokenFlow
    val userHandleFlow: Flow<String?> = dataStoreManager.userHandleFlow

    suspend fun saveSession(token: String, userId: Long, handle: String) {
        dataStoreManager.saveAuthSession(token, userId, handle)
    }

    suspend fun getToken(): String? = dataStoreManager.getJwtToken()

    suspend fun clearSession() = dataStoreManager.clearAuthData()
}
