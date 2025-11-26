package com.chatbot.ui.chat_details

import com.chatbot.model.Chat
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import com.chatbot.App
import java.util.UUID
import kotlin.collections.find

class ChatDetailViewModel(chatId: UUID) : ViewModel() {
    private val webSocketService = App.webSocketService
    
    val currentChat: LiveData<Chat?> = webSocketService.chats.map { chats ->
        chats.find { it.id == chatId }
    }

    fun sendMessage(content: String) {
        currentChat.value?.let { chat ->
            webSocketService.sendMessage(content, chat)
        }
    }

    fun markChatAsRead() {
        currentChat.value?.let { chat ->
            webSocketService.markChatAsRead(chat.id)
        }
    }
    
    class Factory(private val chatId: UUID) : androidx.lifecycle.ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ChatDetailViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return ChatDetailViewModel(chatId) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}