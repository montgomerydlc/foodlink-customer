package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class ChatMessage(
    val role: String, // "user" atau "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatRequest(
    @SerializedName("message") val message: String,
    /** Dari jawaban sebelumnya, supaya server melanjutkan percakapan yang sama. */
    @SerializedName("session_id") val sessionId: Long?
)

data class ChatResponse(
    @SerializedName("reply") val reply: String?,
    @SerializedName("session_id") val sessionId: Long?,
    @SerializedName("limit") val limit: JatahChat?
)

data class JatahChat(
    @SerializedName("max") val maksimal: Int,
    @SerializedName("remaining") val sisa: Int
)
