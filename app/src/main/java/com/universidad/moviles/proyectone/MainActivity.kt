package com.universidad.moviles.proyectone

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.universidad.moviles.proyectone.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonSend.setOnClickListener {
            val text = binding.editTextInput.text.toString()
            binding.labelDisplay.text = text

            AlertDialog.Builder(this)
                .setTitle(R.string.dialog_title_success)
                .setMessage(R.string.dialog_message_success)
                .setPositiveButton(R.string.dialog_button_ok) { dialog, _ -> dialog.dismiss() }
                .show()
        }
    }
}
