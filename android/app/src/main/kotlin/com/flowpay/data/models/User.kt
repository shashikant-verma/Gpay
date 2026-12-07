package com.flowpay.data.models

import com.google.gson.annotations.SerializedName

data class User(
    val id: Long,
    val handle: String,
    val name: String? = null,
    val balance: String = "0.00",
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("last_updated") val lastUpdated: String? = null
)

data class UserSummary(
    val id: Long,
    val handle: String,
    val name: String
)

data class SignupRequest(
    val name: String,
    @SerializedName("phone_number") val phoneNumber: String,
    val pin: String
)

data class SigninRequest(
    @SerializedName("phone_number") val phoneNumber: String,
    val pin: String,
    @SerializedName("fcm_token") val fcmToken: String? = null
)

data class AuthResponse(
    val id: Long,
    val handle: String,
    val name: String? = null,
    val balance: String,
    @SerializedName("jwt_token") val jwtToken: String,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("signed_in_at") val signedInAt: String? = null
)
