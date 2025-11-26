package com.chatbot.ui.chat_details

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import com.chatbot.databinding.ActivityChatDetailBinding
import com.chatbot.ui.adapters.MessageListAdapter
import com.chatbot.util.setEdgeInset
import java.util.UUID

class ChatDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatDetailBinding
    private lateinit var messageAdapter: MessageListAdapter
    private lateinit var chatId: UUID
    private val viewModel: ChatDetailViewModel by viewModels {
        ChatDetailViewModel.Factory(chatId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.setEdgeInset(binding.divider)

        chatId = intent.getSerializableExtra(EXTRA_CHAT_ID) as? UUID ?: run {
            Toast.makeText(this, "Chat not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.markChatAsRead()
    }

    private fun setupRecyclerView() {
        messageAdapter = MessageListAdapter()
        binding.recyclerViewMessages.apply {
            layoutManager = LinearLayoutManager(this@ChatDetailActivity)
            adapter = messageAdapter
        }
    }

    private fun setupListeners() {
        binding.buttonSend.setOnClickListener {
            sendMessage()
        }
        binding.editTextMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }
    }

    private fun sendMessage() {
        val content = binding.editTextMessage.text.toString().trim()
        if (content.isNotEmpty()) {
            viewModel.sendMessage(content)
            binding.editTextMessage.setText("")
            binding.recyclerViewMessages.scrollToPosition(messageAdapter.itemCount - 1)
        }
    }

    private fun observeViewModel() {
        viewModel.currentChat.observe(this, Observer { chat ->
            chat?.let {
                supportActionBar?.title = it.title
                messageAdapter.submitList(it.messages.toList())
                
                binding.recyclerViewMessages.post {
                    binding.recyclerViewMessages.scrollToPosition(messageAdapter.itemCount - 1)
                }
            } ?: finish()
        })
    }

    companion object {
        private const val EXTRA_CHAT_ID = "extra_chat_id"
        fun newIntent(context: Context, chatId: UUID): Intent {
            return Intent(context, ChatDetailActivity::class.java).apply {
                putExtra(EXTRA_CHAT_ID, chatId)
            }
        }
    }
}