package com.universidad.moviles.proyectone.chat

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.universidad.moviles.proyectone.R
import com.universidad.moviles.proyectone.databinding.ActivityChatBinding
import com.universidad.moviles.proyectone.wear.WearConnectionHelper
import com.universidad.moviles.proyectone.wear.WearMessageHelper

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private lateinit var chatAdapter: ChatAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        chatAdapter = ChatAdapter()
        binding.recyclerChat.apply {
            layoutManager = LinearLayoutManager(this@ChatActivity).apply {
                stackFromEnd = true
            }
            adapter = chatAdapter
        }

        chatAdapter.addMessage(
            ChatMessage(getString(R.string.chat_welcome_phone), isFromSelf = false)
        )
        deliverPendingMessages()

        binding.buttonChatSend.setOnClickListener {
            sendMessage()
        }

        refreshConnectionStatus()
    }

    override fun onResume() {
        super.onResume()
        WearMessageHelper.onMessageReceived = { payload ->
            appendIncomingMessage(payload)
        }
        deliverPendingMessages()
        refreshConnectionStatus()
    }

    override fun onPause() {
        WearMessageHelper.onMessageReceived = null
        super.onPause()
    }

    private fun deliverPendingMessages() {
        WearMessageHelper.drainPendingMessages().forEach { payload ->
            appendIncomingMessage(payload)
        }
    }

    private fun appendIncomingMessage(payload: String) {
        val text = WearMessageHelper.parseIncoming(payload) ?: return
        chatAdapter.addMessage(ChatMessage(text, isFromSelf = false))
        binding.recyclerChat.scrollToPosition(chatAdapter.itemCount - 1)
    }

    private fun refreshConnectionStatus() {
        WearConnectionHelper.checkConnectionWithRetry(this, 3) { connected, detail ->
            binding.chatTitle.text = if (connected) {
                getString(R.string.chat_title_phone)
            } else {
                getString(R.string.chat_title_phone) + " ⚠"
            }
            if (!connected) {
                WearMessageHelper.showToast(this, getString(R.string.chat_not_connected, detail))
            }
        }
    }

    private fun sendMessage() {
        val text = binding.editChatMessage.text.toString().trim()
        if (text.isEmpty()) {
            WearMessageHelper.showToast(this, getString(R.string.chat_empty))
            return
        }

        chatAdapter.addMessage(ChatMessage(text, isFromSelf = true))
        binding.recyclerChat.scrollToPosition(chatAdapter.itemCount - 1)
        binding.editChatMessage.text?.clear()

        WearMessageHelper.sendToWatch(
            this,
            WearMessageHelper.formatOutgoing(WearMessageHelper.SENDER_PHONE, text)
        ) { success, result ->
            if (!success) {
                WearMessageHelper.showToast(this, result)
            }
        }
    }

}
