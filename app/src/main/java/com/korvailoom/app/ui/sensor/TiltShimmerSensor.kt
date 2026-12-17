package com.korvailoom.app.ui.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Low-power, lifecycle-aware gravity tilt offset for metallic Zari shimmer.
 * Unregisters cleanly on ON_PAUSE and disposal to guarantee zero background battery drain.
 * Safe in previews and devices without gravity/accelerometer sensors (stays at 0f).
 */
@Composable
fun rememberTiltOffsetState(enabled: Boolean): State<Float> {
    val offsetState = remember { mutableFloatStateOf(0f) }
    if (!enabled) {
        if (offsetState.floatValue != 0f) {
            offsetState.floatValue = 0f
        }
        return offsetState
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(context, lifecycleOwner, enabled) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            onDispose {}
        } else {
            var filtered = offsetState.floatValue
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val values = event.values
                    if (values.size < 2) return
                    val target = TiltShimmerMath.gravityToTiltOffset(values[0], values[1])
                    filtered = TiltShimmerMath.smooth(filtered, target, alpha = 0.14f)
                    offsetState.floatValue = filtered
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            var registered = false
            fun register() {
                if (!registered) {
                    registered = sensorManager.registerListener(
                        listener,
                        sensor,
                        SensorManager.SENSOR_DELAY_UI
                    )
                }
            }
            fun unregister() {
                if (registered) {
                    sensorManager.unregisterListener(listener)
                    registered = false
                }
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> register()
                    Lifecycle.Event.ON_PAUSE -> unregister()
                    else -> Unit
                }
            }

            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                register()
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                unregister()
            }
        }
    }

    return offsetState
}
