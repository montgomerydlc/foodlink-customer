package com.example.foodlink_mobile.data
import com.google.gson.annotations.SerializedName

data class ApiResponse(

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("user")
    val user: User?,

    @SerializedName("token")
    val token: String? = null
)