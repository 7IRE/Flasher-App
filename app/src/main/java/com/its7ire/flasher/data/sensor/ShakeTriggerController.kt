package com.its7ire.flasher.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock

/**
 * Foreground-only accelerometer listener for optional double-shake toggle.
 * Unregisters cleanly in [stop] so there is zero background battery drain.
 */
class ShakeTriggerController(
    context: Context,
    private val onDoubleShake: () -> Unit,
    private val shakeDetector: ShakeDetector = ShakeDetector()
) : SensorEventListener {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var isRegistered = false

    fun start() {
        val manager = sensorManager ?: return
        val sensor = accelerometer ?: return
        if (isRegistered) return
        shakeDetector.reset()
        isRegistered = manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        if (!isRegistered) return
        try {
            sensorManager?.unregisterListener(this)
        } finally {
            isRegistered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.values.size < 3) return
        val triggered = shakeDetector.onAcceleration(
            x = event.values[0],
            y = event.values[1],
            z = event.values[2],
            timestampMs = SystemClock.elapsedRealtime()
        )
        if (triggered) {
            onDoubleShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
