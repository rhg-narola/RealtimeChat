package com.chatbot.ui.chat

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import com.chatbot.R
import com.chatbot.databinding.ActivityChatListBinding
import com.chatbot.ui.adapters.ChatListAdapter
import com.chatbot.ui.chat_details.ChatDetailActivity
import com.chatbot.util.setEdgeInset

class ChatListActivity : AppCompatActivity() {

    private val viewModel: ChatListViewModel by viewModels()
    private lateinit var binding: ActivityChatListBinding
    private lateinit var chatAdapter: ChatListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.setEdgeInset(binding.divider)

        setupRecyclerView()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatListAdapter(
            onItemClick = { chat ->
                startActivity(ChatDetailActivity.newIntent(this, chat.id))
                viewModel.markChatAsRead(chat.id)
            }
        )
        binding.recyclerViewConversations.apply {
            layoutManager = LinearLayoutManager(this@ChatListActivity)
            adapter = chatAdapter
        }
    }

    private fun observeViewModel() {
        viewModel.chats.observe(this, Observer { chats ->
            chatAdapter.submitList(chats)
            binding.linearEmptyState.visibility = if (chats.isEmpty()) View.VISIBLE else View.GONE
        })


        viewModel.isOnline.observe(this, Observer { isOnline ->
            binding.onlineDot.setBackgroundResource(if (isOnline) R.drawable.dot_online else R.drawable.dot_offline)
            binding.onlineStatusText.text = if (isOnline) "Online" else "Connecting..."

            if (isOnline == false) {
                binding.offlineBanner.visibility = View.VISIBLE
                updateOfflineBannerText(viewModel.queuedMessageCount.value ?: 0)
            } else {
                binding.offlineBanner.visibility = View.GONE
            }
        })

        viewModel.queuedMessageCount.observe(this, Observer { count ->
            if (viewModel.isOnline.value == false) {
                binding.offlineText.text = "Offline. $count messages queued."
            }
        })

        viewModel.isError.observe(this, Observer { isError ->
            if (isError) {
                binding.offlineText.text = "Error: ${viewModel.errorMessage.value}"
                binding.offlineBanner.visibility = View.VISIBLE
            }
        })
    }

    private fun updateOfflineBannerText(queueCount: Int) {
        binding.offlineText.text = if (queueCount > 0) {
            "Offline. $queueCount messages queued."
        } else {
            "Offline. Attempting to reconnect..."
        }
    }
}