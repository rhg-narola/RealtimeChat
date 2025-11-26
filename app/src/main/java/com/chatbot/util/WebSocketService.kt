package com.chatbot.util

import com.chatbot.model.Chat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.chatbot.App
import com.chatbot.model.Message
import com.chatbot.model.Sender
import com.piesocket.channels.Channel
import com.piesocket.channels.PieSocket
import com.piesocket.channels.misc.PieSocketEvent
import com.piesocket.channels.misc.PieSocketEventListener
import com.piesocket.channels.misc.PieSocketOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID


class WebSocketService {

    // PieSocket Configuration
    private val PIE_API_KEY = "gRCvdYQou9T0DiKXzTSShzPEwb4VDphZ8llZtZK9"
    private val PIE_CLUSTER_ID = "s15475.blr1"
    private val PIE_ROOM_ID = "ChatAppRoom"

    private var pieSocket: PieSocket? = null
    private var chatChannel: Channel? = null

    private val _chats = MutableLiveData<List<Chat>>()
    val chats: LiveData<List<Chat>> = _chats

    private val _isOnline = MutableLiveData(false)
    val isOnline: LiveData<Boolean> = _isOnline

    private val _hasError = MutableLiveData(false)
    val hasError: LiveData<Boolean> = _hasError

    private val _errorMessage = MutableLiveData("")
    val errorMessage: LiveData<String> = _errorMessage

    private val _messageQueue = MutableLiveData<MutableList<Pair<Message, UUID>>>(mutableListOf())
    val messageQueue: LiveData<MutableList<Pair<Message, UUID>>> = _messageQueue

    init {
        setupDummyChats()
        App.connectivityMonitor.isConnected.observeForever { isConnected ->
            if (isConnected) {
                connectService()
            } else {
                disconnectService()
            }
        }
    }

    private fun disconnectService() {
        _isOnline.postValue(false)
        pieSocket?.leave(PIE_ROOM_ID)
        pieSocket = null
        chatChannel = null
        println("PieSocket disconnected due to network loss.")
    }

    fun connectService() {
        val isDeviceNetworkAvailable = App.connectivityMonitor.isConnected.value ?: false

        if (!isDeviceNetworkAvailable) {
            _isOnline.postValue(false)
            return
        }

        if (pieSocket != null && _isOnline.value == true) {
            return
        }

        val options = PieSocketOptions().apply {
            clusterId = PIE_CLUSTER_ID
            apiKey = PIE_API_KEY
            enableLogs = true
        }

        pieSocket?.leave(PIE_ROOM_ID)
        chatChannel?.disconnect()
        pieSocket = PieSocket(options)

        val channel = pieSocket?.join(PIE_ROOM_ID)

        if (channel == null) {
            handleError(message = "Failed to initialize PieSocket Channel.")
            _isOnline.postValue(false)
            return
        }

        this.chatChannel = channel

        channel.listen("system:connected", object : PieSocketEventListener() {
            override fun handleEvent(event: PieSocketEvent?) {
                if (App.connectivityMonitor.isConnected.value == true) {
                    _isOnline.postValue(true)
                    retryQueuedMessages()
                }
            }
        })

        channel.listen("chat-message", object : PieSocketEventListener() {
            override fun handleEvent(event: PieSocketEvent) {
                val data = convertDataStringToDictionary(event.data)

                if (data != null && data.containsKey("content") && data.containsKey("chatId")) {
                    val messageContent = data["content"] as? String
                    val chatIdString = data["chatId"] as? String

                    if (messageContent != null && chatIdString != null) {
                        val chatId = try {
                            UUID.fromString(chatIdString)
                        } catch (e: IllegalArgumentException) {
                            null
                        }

                        if (chatId != null) {
                            updateChats { currentChats ->
                                val index = currentChats.indexOfFirst { it.id == chatId }
                                if (index != -1) {
                                    val newMessage = Message(content = messageContent, sender = Sender.CHATBOT, timestamp = java.util.Date(), isSent = true, isRead = false)
                                    currentChats[index].messages.add(newMessage)
                                }
                            }
                        }
                    }
                }
            }

        })

        channel.listen("system:error", object : PieSocketEventListener() {
            override fun handleEvent(event: PieSocketEvent) {
                handleError(message = "PieSocket Error: $event")
                _isOnline.postValue(false)
                disconnectService()
            }
        })

    }

    fun sendMessage(messageContent: String, chat: Chat, simulateFailure: Boolean = false) {
        val newMessage = Message(content = messageContent, sender = Sender.USER, timestamp = java.util.Date(), isSent = false)

        updateChats { currentChats ->
            currentChats.find { it.id == chat.id }?.messages?.add(newMessage)
        }

        if (_isOnline.value == true && !simulateFailure && chatChannel != null) {
            val dataPayload = mapOf(
                "chatId" to chat.id.toString(),
                "content" to messageContent,
                "timestamp" to java.util.Date().time / 1000 // Seconds since epoch
            )

            val eventPayload = mapOf(
                "event" to "chat-message",
                "data" to dataPayload
            )

            val jsonString = serializeDictionaryToString(eventPayload)
            if (jsonString != null) {
                chatChannel?.send(jsonString)
                updateMessageStatus(chat.id, newMessage.id, isSent = true)
            } else {
                handleError(message = "Failed to serialize message data.", isAlert = true)
            }
        } else {
            queueMessage(newMessage, chat.id)
            handleError(message = "Message queued. Device is offline.", isAlert = false)
        }
    }

    private fun queueMessage(message: Message, chatId: UUID) {
        _messageQueue.value = _messageQueue.value?.apply {
            add(Pair(message, chatId))
        }
    }

    fun retryQueuedMessages() {
        val messagesToRetry = _messageQueue.value?.toList() ?: return

        if (_isOnline.value == true && messagesToRetry.isNotEmpty()) {
            println("Retrying ${messagesToRetry.size} queued messages...")

            _messageQueue.postValue(mutableListOf())

            for ((message, chatId) in messagesToRetry) {
                if (chatChannel != null) {
                    val dataPayload = mapOf(
                        "chatId" to chatId.toString(),
                        "content" to message.content,
                        "timestamp" to java.util.Date().time / 1000
                    )

                    val eventPayload = mapOf(
                        "event" to "chat-message",
                        "data" to dataPayload
                    )

                    val jsonString = serializeDictionaryToString(eventPayload)

                    if (jsonString != null) {
                        chatChannel?.send(jsonString)
                        updateMessageStatus(chatId, message.id, isSent = true)
                    } else {
                        queueMessage(message, chatId)
                    }
                } else {
                    queueMessage(message, chatId)
                }
            }

            handleError(message = "Queued messages sent successfully.", isAlert = false)
        }
    }

    private fun updateChats(updateBlock: (MutableList<Chat>) -> Unit) {
        val currentChats = _chats.value?.toMutableList() ?: mutableListOf()
        updateBlock(currentChats)
        _chats.postValue(currentChats)
    }

    private fun updateMessageStatus(chatId: UUID, messageId: UUID, isSent: Boolean) {
        updateChats { currentChats ->
            val chatIndex = currentChats.indexOfFirst { it.id == chatId }
            if (chatIndex != -1) {
                val chatToUpdate = currentChats[chatIndex]
                val messageIndex = chatToUpdate.messages.indexOfFirst { it.id == messageId }

                if (messageIndex != -1) {
                    val newMessages = chatToUpdate.messages.toMutableList()
                    newMessages[messageIndex] = newMessages[messageIndex].copy(isSent = isSent)
                    currentChats[chatIndex] = chatToUpdate.copy(messages = newMessages)
                }
            }
        }
    }

    fun markChatAsRead(chatId: UUID) {
        updateChats { currentChats ->
            val chatIndex = currentChats.indexOfFirst { it.id == chatId }
            if (chatIndex != -1) {
                val chatToUpdate = currentChats[chatIndex]

                val newMessages = chatToUpdate.messages.toMutableList()
                var updated = false

                newMessages.forEachIndexed { index, message ->
                    if (!message.isRead) {
                        newMessages[index] = message.copy(isRead = true)
                        updated = true
                    }
                }

                if (updated) {
                    currentChats[chatIndex] = chatToUpdate.copy(messages = newMessages)
                }
            }
        }
    }

    private fun serializeDictionaryToString(dict: Map<String, Any>): String? {
        try {
            val jsonObject = org.json.JSONObject(dict)
            return jsonObject.toString()
        } catch (e: Exception) {
            println("Error serializing dictionary to JSON: ${e.localizedMessage}")
            return null
        }
    }

    private fun convertDataStringToDictionary(text: String): Map<String, Any>? {
        try {
            val jsonObject = org.json.JSONObject(text)
            val map = mutableMapOf<String, Any>()
            val keys = jsonObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = jsonObject.get(key)
            }
            return map
        } catch (e: Exception) {
            println("Error converting data string to dictionary: ${e.localizedMessage}")
            return null
        }
    }

    private fun handleError(message: String, isAlert: Boolean = true) {
        _errorMessage.postValue(message)
        _hasError.postValue(isAlert)

        if (!isAlert) {
            CoroutineScope(Dispatchers.Default).launch {
                kotlinx.coroutines.delay(3000)
                _errorMessage.postValue("")
                _hasError.postValue(false)
            }
        }
    }

    private fun setupDummyChats() {
        val msg1_1 = Message(content = "Hey, how can I help you today?", sender = Sender.CHATBOT, timestamp = java.util.Date(System.currentTimeMillis() - 100000), isSent = true)
        val msg2_1 = Message(content = "New unread message!", sender = Sender.CHATBOT, timestamp = java.util.Date(System.currentTimeMillis() - 200000), isSent = true, isRead = false)

        val initialChats = listOf(
            Chat(title = "Weather Bot", messages = mutableListOf(msg1_1)),
            Chat(title = "Support Bot", messages = mutableListOf(msg2_1))
        )
        _chats.postValue(initialChats)
    }
}