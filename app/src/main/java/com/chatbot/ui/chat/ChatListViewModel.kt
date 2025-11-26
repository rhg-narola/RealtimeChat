package com.chatbot.ui.chat

import com.chatbot.model.Chat
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import com.chatbot.App
import java.util.UUID

class ChatListViewModel : ViewModel() {
    private val webSocketService = App.webSocketService

    val chats: LiveData<List<Chat>> = webSocketService.chats
    val isOnline: LiveData<Boolean> = webSocketService.isOnline
    val isError: LiveData<Boolean> = webSocketService.hasError
    val errorMessage: LiveData<String> = webSocketService.errorMessage
    val queuedMessageCount: LiveData<Int> =   webSocketService.messageQueue.map { it.size }

    fun markChatAsRead(chatId: UUID) {
        webSocketService.markChatAsRead(chatId)
    }
}