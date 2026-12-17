package com.korvailoom.app.ui.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Stable
class TiltLightSensorState(
    val lightPosition: State<Float>,
    val hasHardwareSensor: State<Boolean>
)

/**
 * Responsive, lifecycle-aware gravity tilt light position in [0.02f, 0.98f] for metallic Zari.
 * Uses SENSOR_DELAY_GAME (~50Hz) with crisp low-pass smoothing so specular light tracks the user's
 * hand smoothly without lag or jitter, and unregisters cleanly on ON_PAUSE and disposal.
 */
@Composable
fun rememberTiltLightSensorState(enabled: Boolean): TiltLightSensorState {
    val lightState = remember { mutableFloatStateOf(0.5f) }
    val hasSensorState = remember { mutableStateOf(false) }

    if (!enabled) {
        if (lightState.floatValue != 0.5f) lightState.floatValue = 0.5f
        if (hasSensorState.value) hasSensorState.value = false
        return remember(lightState, hasSensorState) {
            TiltLightSensorState(lightState, hasSensorState)
        }
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(context, lifecycleOwner, enabled) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            hasSensorState.value = false
            onDispose {}
        } else {
            var filtered = lightState.floatValue
            var initialized = false
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val values = event.values
                    if (values.size < 2) return
                    val target = TiltShimmerMath.gravityToLightPosition(values[0], values[1])
                    filtered = if (!initialized) {
                        initialized = true
                        target
                    } else {
                        TiltShimmerMath.smooth(filtered, target, alpha = 0.28f)
                    }
                    lightState.floatValue = filtered
                    if (!hasSensorState.value) hasSensorState.value = true
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            var registered = false
            fun register() {
                if (!registered) {
                    registered = sensorManager.registerListener(
                        listener,
                        sensor,
                        SensorManager.SENSOR_DELAY_GAME
                    )
                    if (registered) hasSensorState.value = true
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

    return remember(lightState, hasSensorState) {
        TiltLightSensorState(lightState, hasSensorState)
    }
}
