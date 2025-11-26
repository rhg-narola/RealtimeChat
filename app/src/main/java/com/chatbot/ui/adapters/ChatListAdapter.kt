package com.chatbot.ui.adapters
import com.chatbot.model.Chat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.chatbot.databinding.ItemChatBinding

class ChatListAdapter(private val onItemClick: (Chat) -> Unit) :
    ListAdapter<Chat, ChatListAdapter.ChatViewHolder>(ChatDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val binding = ItemChatBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ChatViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val chat = getItem(position)
        holder.bind(chat)
    }

    inner class ChatViewHolder(private val binding: ItemChatBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.root.setOnClickListener {
                onItemClick(getItem(absoluteAdapterPosition
                ))
            }
        }

        fun bind(chat: Chat) {
            binding.textViewTitle.text = chat.title
            binding.textViewLastMessage.text = chat.lastMessageContent

            if (chat.hasUnreadMessages) {
                binding.textViewUnreadCount.visibility = View.VISIBLE
                binding.textViewUnreadCount.text = chat.unreadCount.toString()
            } else {
                binding.textViewUnreadCount.visibility = View.GONE
            }
        }
    }

    class ChatDiffCallback : DiffUtil.ItemCallback<Chat>() {
        override fun areItemsTheSame(oldItem: Chat, newItem: Chat): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Chat, newItem: Chat): Boolean {
            // FIX: Ensure DiffUtil detects changes based on computed properties and message count.
            // When a message is sent/received or read status changes, the messages list length or
            // calculated properties change, requiring a redraw.
            return oldItem.title == newItem.title &&
                    oldItem.messages.size == newItem.messages.size && // Check size change
                    oldItem.lastMessageContent == newItem.lastMessageContent &&
                    oldItem.unreadCount == newItem.unreadCount // Check calculated count
        }
    }
}