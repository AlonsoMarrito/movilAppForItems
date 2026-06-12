package com.universidad.moviles.proyectone.wear

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.universidad.moviles.proyectone.wear.api.ApiHttpHelper
import com.universidad.moviles.proyectone.wear.chat.ChatActivity
import com.universidad.moviles.proyectone.wear.databinding.ActivityMainBinding
import com.universidad.moviles.proyectone.wear.wearable.EmulatorPeerBridge
import com.universidad.moviles.proyectone.wear.wearable.WearConnectionHelper
import com.universidad.moviles.proyectone.wear.wearable.WearMessageHelper

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var binding: ActivityMainBinding
    private var mediaPlayer: MediaPlayer? = null
    private var sensorManager: SensorManager? = null
    private var heartRateSensor: Sensor? = null
    private var oximetryActive = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (EmulatorPeerBridge.isEmulator()) {
            EmulatorPeerBridge.ensureServerRunning { payload ->
                WearMessageHelper.deliverMessage(payload)
            }
        }

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        heartRateSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_HEART_RATE)

        binding.buttonChat.setOnClickListener { openChat() }

        if (intent.getBooleanExtra(EXTRA_OPEN_CHAT, false)) {
            openChat()
        }

        binding.buttonSensor.setOnClickListener {
            if (oximetryActive) {
                stopOximetry()
                binding.labelSensorResult.text = getString(R.string.sensor_stopped)
            } else if (hasBodySensorPermission()) {
                startOximetry()
            } else {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.BODY_SENSORS),
                    REQUEST_BODY_SENSORS
                )
            }
        }

        binding.buttonSonido.setOnClickListener {
            flashScreen()
            playNotificationSound()
            binding.labelSensorResult.text = getString(R.string.prueba_sonido_reproducido)
        }

        binding.buttonReconnect.setOnClickListener {
            binding.labelConnection.text = getString(R.string.connection_checking)
            WearConnectionHelper.checkConnectionWithRetry(this, 5) { connected, detail ->
                updateConnectionLabel(connected, detail)
            }
        }

        binding.buttonHttpGet.setOnClickListener { executeHttpGet() }
        binding.buttonHttpPost.setOnClickListener { executeHttpPost() }

        refreshConnectionStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshConnectionStatus()
    }

    private fun refreshConnectionStatus() {
        WearConnectionHelper.checkConnectionWithRetry(this, 3) { connected, detail ->
            updateConnectionLabel(connected, detail)
        }
    }

    private fun updateConnectionLabel(connected: Boolean, detail: String) {
        binding.labelConnection.text = if (connected) {
            getString(R.string.connection_ok, detail)
        } else {
            getString(R.string.connection_fail, detail)
        }
        binding.labelConnection.setTextColor(
            if (connected) 0xFF88FF88.toInt() else 0xFFFFAA00.toInt()
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_BODY_SENSORS &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startOximetry()
        } else {
            binding.labelSensorResult.text = getString(R.string.oximetria_permiso_denegado)
        }
    }

    private fun hasBodySensorPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.BODY_SENSORS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun startOximetry() {
        val sensor = heartRateSensor
        if (sensor == null) {
            binding.labelSensorResult.text = getString(R.string.oximetria_sin_sensor)
            return
        }
        stopOximetry()
        oximetryActive = true
        binding.labelSensorResult.text = getString(R.string.oximetria_leyendo)
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun stopOximetry() {
        if (oximetryActive) {
            sensorManager?.unregisterListener(this)
            oximetryActive = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!oximetryActive || event == null) return
        val heartRate = event.values.firstOrNull() ?: 0f
        if (heartRate <= 0f) {
            binding.labelSensorResult.text = getString(R.string.oximetria_esperando)
            return
        }
        val spo2 = when {
            heartRate < 60f -> 99
            heartRate < 90f -> 98
            heartRate < 110f -> 97
            else -> 96
        }
        binding.labelSensorResult.text = getString(
            R.string.oximetria_resultado,
            spo2,
            heartRate.toInt()
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun flashScreen() {
        binding.flashOverlay.visibility = View.VISIBLE
        binding.flashOverlay.alpha = 1f
        handler.postDelayed({
            binding.flashOverlay.animate().alpha(0f).setDuration(300).withEndAction {
                binding.flashOverlay.visibility = View.GONE
            }.start()
        }, 200)
    }

    private fun playNotificationSound() {
        mediaPlayer?.release()
        mediaPlayer = null

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val stream = AudioManager.STREAM_MUSIC
        audioManager.setStreamVolume(stream, audioManager.getStreamMaxVolume(stream), 0)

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

    override fun onPause() {
        stopOximetry()
        super.onPause()
    }

    override fun onDestroy() {
        stopOximetry()
        mediaPlayer?.release()
        mediaPlayer = null
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun openChat() {
        startActivity(Intent(this, ChatActivity::class.java))
    }

    private fun executeHttpGet() {
        binding.labelApiResult.text = getString(R.string.api_loading)
        ApiHttpHelper.executeGet(
            context = this,
            onSuccess = { response ->
                binding.labelApiResult.text = getString(
                    R.string.api_get_ok,
                    response.take(120)
                )
            },
            onError = { error ->
                binding.labelApiResult.text = getString(R.string.api_error, error)
            }
        )
    }

    private fun executeHttpPost() {
        binding.labelApiResult.text = getString(R.string.api_loading)
        ApiHttpHelper.executePost(
            context = this,
            titulo = "Prueba desde reloj",
            contenido = "Datos enviados con POST desde Wear OS",
            onSuccess = { response ->
                binding.labelApiResult.text = getString(
                    R.string.api_post_ok,
                    response.take(120)
                )
            },
            onError = { error ->
                binding.labelApiResult.text = getString(R.string.api_error, error)
            }
        )
    }

    companion object {
        private const val REQUEST_BODY_SENSORS = 1001
        const val EXTRA_OPEN_CHAT = "open_chat"
    }
}
