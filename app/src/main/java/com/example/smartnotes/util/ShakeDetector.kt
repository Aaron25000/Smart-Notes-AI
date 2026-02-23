package com.example.smartnotes.util

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.sqrt

class ShakeDetector(private val sensorManager: SensorManager) {
    private var lastUpdate: Long = 0
    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    
    // Threshold values - higher means harder to trigger
    private val shakeThreshold = 800f // Acceleration threshold
    private val timeThreshold = 100L // Minimum time between shakes (ms)
    
    fun detectShake(): Flow<Unit> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        
        if (sensor == null) {
            close()
            return@callbackFlow
        }
        
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                
                val currentTime = System.currentTimeMillis()
                
                if ((currentTime - lastUpdate) > timeThreshold) {
                    val diffTime = currentTime - lastUpdate
                    lastUpdate = currentTime
                    
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    
                    val speed = sqrt(
                        (x - lastX) * (x - lastX) +
                        (y - lastY) * (y - lastY) +
                        (z - lastZ) * (z - lastZ)
                    ) / diffTime * 10000
                    
                    if (speed > shakeThreshold) {
                        trySend(Unit)
                    }
                    
                    lastX = x
                    lastY = y
                    lastZ = z
                }
            }
            
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        
        sensorManager.registerListener(
            listener,
            sensor,
            SensorManager.SENSOR_DELAY_UI
        )
        
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}

