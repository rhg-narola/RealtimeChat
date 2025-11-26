package com.chatbot.model

import java.util.UUID
import java.util.Date

data class Message(
    val id: UUID = UUID.randomUUID(),
    var content: String,
    var sender: Sender,
    var timestamp: Date,
    var isSent: Boolean = false,
    var isRead: Boolean = false
)
