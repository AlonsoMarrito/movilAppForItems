package com.universidad.moviles.proyectone.wear.presentation

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import com.universidad.moviles.proyectone.wear.R
import com.universidad.moviles.proyectone.wear.databinding.ActivitySonidoBinding

class SonidoActivity : ComponentActivity() {

    private lateinit var binding: ActivitySonidoBinding
    private var mediaPlayer: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySonidoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonRegresar.setOnClickListener { finish() }

        binding.buttonSonidoBrillo.setOnClickListener {
            flashScreen()
            playNotificationSound()
            binding.textSonidoStatus.text = getString(R.string.prueba_sonido_reproducido)
        }
    }

    private fun flashScreen() {
        binding.flashOverlay.visibility = android.view.View.VISIBLE
        binding.flashOverlay.alpha = 1f
        handler.postDelayed({
            binding.flashOverlay.animate().alpha(0f).setDuration(300).withEndAction {
                binding.flashOverlay.visibility = android.view.View.GONE
            }.start()
        }, 200)
    }

    private fun playNotificationSound() {
        mediaPlayer?.release()
        mediaPlayer = null

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val stream = AudioManager.STREAM_MUSIC
        val maxVolume = audioManager.getStreamMaxVolume(stream)
        audioManager.setStreamVolume(stream, maxVolume, AudioManager.FLAG_SHOW_UI)

        mediaPlayer = MediaPlayer.create(this, R.raw.notification_beep)?.apply {
            setAudioStreamType(stream)
            setVolume(1f, 1f)
            setOnCompletionListener {
                it.release()
                if (mediaPlayer === it) mediaPlayer = null
            }
            start()
        }
    }

    override fun onDestroy() {
        mediaPlayer?.release()
        mediaPlayer = null
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
