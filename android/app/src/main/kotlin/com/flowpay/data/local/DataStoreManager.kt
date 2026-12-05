package com.flowpay.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.flowPayDataStore: DataStore<Preferences> by preferencesDataStore(name = "flowpay_prefs")

class DataStoreManager(private val context: Context) {

    private object PreferencesKeys {
        val JWT_TOKEN = stringPreferencesKey("jwt_token")
        val USER_HANDLE = stringPreferencesKey("user_handle")
        val USER_ID = longPreferencesKey("user_id")
    }

    suspend fun saveAuthSession(token: String, userId: Long, handle: String) {
        context.flowPayDataStore.edit { preferences ->
            preferences[PreferencesKeys.JWT_TOKEN] = token
            preferences[PreferencesKeys.USER_ID] = userId
            preferences[PreferencesKeys.USER_HANDLE] = handle
        }
    }

    suspend fun saveJwtToken(token: String) {
        context.flowPayDataStore.edit { preferences ->
            preferences[PreferencesKeys.JWT_TOKEN] = token
        }
    }

    suspend fun getJwtToken(): String? {
        return context.flowPayDataStore.data.first()[PreferencesKeys.JWT_TOKEN]
    }

    suspend fun getUserHandle(): String? {
        return context.flowPayDataStore.data.first()[PreferencesKeys.USER_HANDLE]
    }

    suspend fun clearAuthData() {
        context.flowPayDataStore.edit { preferences ->
            preferences.clear()
        }
    }

    val jwtTokenFlow: Flow<String?> = context.flowPayDataStore.data.map {
        it[PreferencesKeys.JWT_TOKEN]
    }

    val userHandleFlow: Flow<String?> = context.flowPayDataStore.data.map {
        it[PreferencesKeys.USER_HANDLE]
    }
}
