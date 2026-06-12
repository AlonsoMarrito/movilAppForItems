package com.universidad.moviles.proyectone

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.universidad.moviles.proyectone.api.ApiHttpHelper
import com.universidad.moviles.proyectone.api.Registro
import com.universidad.moviles.proyectone.api.RegistrosAdapter
import com.universidad.moviles.proyectone.chat.ChatActivity
import com.universidad.moviles.proyectone.databinding.ActivityMainBinding
import com.universidad.moviles.proyectone.wear.EmulatorPeerBridge
import com.universidad.moviles.proyectone.wear.WearMessageHelper

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var registrosAdapter: RegistrosAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        if (EmulatorPeerBridge.isEmulator()) {
            EmulatorPeerBridge.ensureServerRunning { payload ->
                WearMessageHelper.deliverMessage(payload)
            }
        }

        registrosAdapter = RegistrosAdapter()
        binding.recyclerRegistros.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = registrosAdapter
        }

        binding.buttonOpenChat.setOnClickListener { openChat() }
        binding.buttonHttpGet.setOnClickListener { consultarRegistros() }
        binding.buttonHttpPost.setOnClickListener { enviarRegistro() }

        if (intent.getBooleanExtra(EXTRA_OPEN_CHAT, false)) {
            openChat()
        }
    }

    private fun openChat() {
        startActivity(Intent(this, ChatActivity::class.java))
    }

    private fun consultarRegistros() {
        setApiLoading(true)
        binding.labelApiStatus.text = getString(R.string.api_loading)

        ApiHttpHelper.fetchRegistros(
            context = this,
            onSuccess = { registros ->
                runOnUiThread {
                    setApiLoading(false)
                    registrosAdapter.submitList(registros)
                    binding.labelRegistrosEmpty.visibility =
                        if (registros.isEmpty()) View.VISIBLE else View.GONE
                    binding.labelApiStatus.text = getString(
                        R.string.api_get_success,
                        registros.size
                    )
                    mostrarAlertaRegistros(registros)
                }
            },
            onError = { error ->
                runOnUiThread {
                    setApiLoading(false)
                    binding.labelApiStatus.text = getString(R.string.api_error, error)
                    Snackbar.make(binding.root, error, Snackbar.LENGTH_LONG).show()
                }
            }
        )
    }

    private fun enviarRegistro() {
        val contenido = binding.editTextInput.text.toString().trim()
        if (contenido.isEmpty()) {
            binding.textInputLayout.error = getString(R.string.api_empty_message)
            return
        }
        binding.textInputLayout.error = null

        setApiLoading(true)
        binding.labelApiStatus.text = getString(R.string.api_sending)

        ApiHttpHelper.enviarRegistro(
            context = this,
            titulo = contenido.take(50),
            contenido = contenido,
            onSuccess = { registro ->
                runOnUiThread {
                    setApiLoading(false)
                    binding.editTextInput.text?.clear()
                    binding.labelApiStatus.text = getString(
                        R.string.api_post_success,
                        registro.id
                    )
                    Snackbar.make(
                        binding.root,
                        getString(R.string.api_post_added),
                        Snackbar.LENGTH_SHORT
                    ).show()
                }
            },
            onError = { error ->
                runOnUiThread {
                    setApiLoading(false)
                    binding.labelApiStatus.text = getString(R.string.api_error, error)
                    Snackbar.make(binding.root, error, Snackbar.LENGTH_LONG).show()
                }
            }
        )
    }

    private fun mostrarAlertaRegistros(registros: List<Registro>) {
        val mensaje = if (registros.isEmpty()) {
            getString(R.string.registros_empty)
        } else {
            registros.joinToString(separator = "\n\n") { registro ->
                getString(
                    R.string.api_alert_item,
                    registro.id,
                    registro.contenido
                )
            }
        }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.api_alert_title, registros.size))
            .setMessage(mensaje)
            .setPositiveButton(R.string.dialog_button_ok) { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun setApiLoading(loading: Boolean) {
        binding.progressApi.visibility = if (loading) View.VISIBLE else View.GONE
        binding.buttonHttpGet.isEnabled = !loading
        binding.buttonHttpPost.isEnabled = !loading
    }

    companion object {
        const val EXTRA_OPEN_CHAT = "open_chat"
    }
}
