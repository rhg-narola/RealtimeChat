package com.chatbot.model

import java.util.UUID

data class Chat(
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val messages: MutableList<Message> = mutableListOf()
) {
    val lastMessageContent: String
        get() = messages.lastOrNull()?.content ?: "No messages yet"

    val hasUnreadMessages: Boolean
        get() = messages.any { !it.isRead && it.sender == Sender.CHATBOT } // Only count messages from chatbot as unread

    val unreadCount: Int
        get() = messages.count { !it.isRead && it.sender == Sender.CHATBOT } // Only count messages from chatbot as unread
}