package com.example.a77328mobileca3assignment

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.sqrt

internal data class AccelerationReading(val available: Boolean, val value: Double?)

@Composable
internal fun currentAcceleration(manager: SensorManager?, lifecycle: Lifecycle): AccelerationReading {
    val sensor = remember(manager) { manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    var available by remember(sensor) { mutableStateOf(sensor != null) }
    var value by remember(sensor) { mutableStateOf<Double?>(null) }

    DisposableEffect(manager, lifecycle, sensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
                val x = event.values[0].toDouble()
                val y = event.values[1].toDouble()
                val z = event.values[2].toDouble()
                sqrt(x * x + y * y + z * z).takeIf(Double::isFinite)?.let { value = it }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    available = manager != null && sensor != null &&
                        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    manager?.unregisterListener(listener)
                    value = null
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            manager?.unregisterListener(listener)
        }
    }

    return AccelerationReading(available, value)
}
