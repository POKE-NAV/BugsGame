package com.example.bugsgame.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.bugsgame.model.game.TiltVector
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class TiltSensorSource(context: Context) {

    private val sensorManager: SensorManager? =
        context.applicationContext
            .getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val sensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean
        get() = sensor != null

    fun observe(rotationProvider: () -> Int): Flow<TiltVector> = callbackFlow {
        val manager = sensorManager
        val activeSensor = sensor

        if (manager == null || activeSensor == null) {
            close()
            return@callbackFlow
        }

        var previous = TiltVector.ZERO

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val mapped = TiltMapper.map(
                    gravityX = event.values[0],
                    gravityY = event.values[1],
                    rotation = rotationProvider(),
                    previous = previous,
                )
                previous = mapped
                trySend(mapped)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = manager.registerListener(
            listener,
            activeSensor,
            SensorManager.SENSOR_DELAY_GAME,
        )

        if (!registered) {
            close()
            return@callbackFlow
        }

        awaitClose { manager.unregisterListener(listener) }
    }
}
