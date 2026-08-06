package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class ChatMessage(
    val role: String, // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatRequest(
    @SerializedName("message") val message: String,
    @SerializedName("history") val history: List<ChatHistoryItem>
)

data class ChatHistoryItem(
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: String
)

data class ChatResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("reply") val reply: String
)