package com.universidad.moviles.proyectone.wear.presentation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.universidad.moviles.proyectone.wear.R
import com.universidad.moviles.proyectone.wear.databinding.ActivitySensorBinding

class SensorActivity : ComponentActivity(), SensorEventListener {

    private lateinit var binding: ActivitySensorBinding
    private var sensorManager: SensorManager? = null
    private var heartRateSensor: Sensor? = null
    private var oximetryActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySensorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        heartRateSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_HEART_RATE)

        binding.buttonRegresar.setOnClickListener {
            stopOximetry()
            finish()
        }

        binding.buttonOximetria.setOnClickListener {
            if (hasBodySensorPermission()) {
                startOximetry()
            } else {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.BODY_SENSORS),
                    REQUEST_BODY_SENSORS
                )
            }
        }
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
            binding.textSensorResult.text = getString(R.string.oximetria_permiso_denegado)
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
            binding.textSensorResult.text = getString(R.string.oximetria_sin_sensor)
            return
        }

        stopOximetry()
        oximetryActive = true
        binding.textSensorResult.text = getString(R.string.oximetria_leyendo)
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
            binding.textSensorResult.text = getString(R.string.oximetria_esperando)
            return
        }

        val spo2 = estimateSpO2(heartRate)
        binding.textSensorResult.text = getString(
            R.string.oximetria_resultado,
            spo2,
            heartRate.toInt()
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun estimateSpO2(heartRate: Float): Int {
        return when {
            heartRate < 60f -> 99
            heartRate < 90f -> 98
            heartRate < 110f -> 97
            else -> 96
        }
    }

    override fun onPause() {
        stopOximetry()
        super.onPause()
    }

    override fun onDestroy() {
        stopOximetry()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_BODY_SENSORS = 1001
    }
}
