package com.universidad.moviles.proyectone.wear.chat

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.universidad.moviles.proyectone.wear.R
import com.universidad.moviles.proyectone.wear.databinding.ActivityChatBinding
import com.universidad.moviles.proyectone.wear.wearable.WearConnectionHelper
import com.universidad.moviles.proyectone.wear.wearable.WearMessageHelper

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
            ChatMessage(getString(R.string.chat_welcome_watch), isFromSelf = false)
        )
        deliverPendingMessages()

        binding.buttonRegresar.setOnClickListener { finish() }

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
                getString(R.string.chat_title_watch)
            } else {
                getString(R.string.chat_title_watch) + " ⚠"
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

        WearMessageHelper.sendToPhone(
            this,
            WearMessageHelper.formatOutgoing(WearMessageHelper.SENDER_WATCH, text)
        ) { success, result ->
            if (!success) {
                WearMessageHelper.showToast(this, result)
            }
        }
    }

}
