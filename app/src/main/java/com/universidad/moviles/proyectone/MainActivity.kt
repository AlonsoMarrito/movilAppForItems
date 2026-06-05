package com.universidad.moviles.proyectone

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.universidad.moviles.proyectone.chat.ChatActivity
import com.universidad.moviles.proyectone.databinding.ActivityMainBinding
import com.universidad.moviles.proyectone.wear.EmulatorPeerBridge
import com.universidad.moviles.proyectone.wear.WearMessageHelper

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (EmulatorPeerBridge.isEmulator()) {
            EmulatorPeerBridge.ensureServerRunning { payload ->
                WearMessageHelper.deliverMessage(payload)
            }
        }

        binding.textInputLayout.isFocusable = false
        binding.textInputLayout.isFocusableInTouchMode = false
        binding.editTextInput.post {
            binding.editTextInput.requestFocus()
        }

        binding.buttonOpenChat.setOnClickListener { openChat() }

        if (intent.getBooleanExtra(EXTRA_OPEN_CHAT, false)) {
            openChat()
        }

        binding.buttonSend.setOnClickListener {
            val text = binding.editTextInput.text.toString().trim()
            binding.editTextInput.setText(text)
            binding.editTextInput.setSelection(text.length)

            binding.labelDisplay.text = text.ifEmpty {
                getString(R.string.label_placeholder)
            }

            val message = if (text.isEmpty()) {
                getString(R.string.dialog_message_empty)
            } else {
                getString(R.string.dialog_message_success, text)
            }

            AlertDialog.Builder(this)
                .setTitle(R.string.dialog_title_success)
                .setMessage(message)
                .setPositiveButton(R.string.dialog_button_ok) { dialog, _ -> dialog.dismiss() }
                .show()
        }
    }

    private fun openChat() {
        startActivity(Intent(this, ChatActivity::class.java))
    }

    companion object {
        const val EXTRA_OPEN_CHAT = "open_chat"
    }
}
