package com.pricewise.chat

data class ChatRequest(
    val message: String,
    val sessionId: String = "default_session"
)

data class ChatResponse(
    val sessionId: String,
    val reply: String
)