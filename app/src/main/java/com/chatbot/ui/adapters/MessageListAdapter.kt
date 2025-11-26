package com.chatbot.ui.adapters

import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.chatbot.R
import com.chatbot.databinding.ItemMessageBinding
import com.chatbot.model.Message
import com.chatbot.model.Sender
import java.text.SimpleDateFormat
import java.util.Locale

class MessageListAdapter :
    ListAdapter<Message, MessageListAdapter.MessageViewHolder>(MessageDiffCallback()) {

    private val DATE_FORMAT = SimpleDateFormat("h:mm a", Locale.getDefault())

    private val VIEW_TYPE_USER = 1
    private val VIEW_TYPE_CHATBOT = 2

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position).sender == Sender.USER) VIEW_TYPE_USER else VIEW_TYPE_CHATBOT
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val binding = ItemMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MessageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MessageViewHolder(private val binding: ItemMessageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: Message) {
            val context = binding.root.context

            binding.textViewMessageContent.text = message.content
            binding.textViewTimestamp.text = DATE_FORMAT.format(message.timestamp)

            val params = binding.layoutBubble.layoutParams as LinearLayout.LayoutParams

            if (message.sender == Sender.USER) {
                params.gravity = Gravity.END
                binding.layoutBubble.layoutParams = params
                binding.textViewMessageContent.setBackgroundResource(R.drawable.bubble_user)
                binding.textViewMessageContent.setTextColor(Color.WHITE)

                binding.imageViewStatus.visibility = View.VISIBLE
                if (message.isSent) {
                    binding.imageViewStatus.setImageResource(R.drawable.ic_check_circle)
                    binding.imageViewStatus.setColorFilter(ContextCompat.getColor(context, R.color.green_sent_status))
                } else {
                    binding.imageViewStatus.setImageResource(R.drawable.ic_check_circle)
                    binding.imageViewStatus.setColorFilter(ContextCompat.getColor(context, R.color.gray_pending_status))
                }
            } else {
                params.gravity = Gravity.START
                binding.layoutBubble.layoutParams = params
                binding.textViewMessageContent.setBackgroundResource(R.drawable.bubble_chatbot)
                binding.textViewMessageContent.setTextColor(Color.BLACK)

                binding.imageViewStatus.visibility = View.GONE
            }

        }
    }

    class MessageDiffCallback : DiffUtil.ItemCallback<Message>() {
        override fun areItemsTheSame(oldItem: Message, newItem: Message): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Message, newItem: Message): Boolean {
            return oldItem.content == newItem.content &&
                   oldItem.isSent == newItem.isSent &&
                   oldItem.isRead == newItem.isRead
        }
    }
}