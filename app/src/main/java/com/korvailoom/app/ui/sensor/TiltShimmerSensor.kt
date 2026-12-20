package com.korvailoom.app.ui.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs

@Stable
class TiltLightSensorState(
    val lightPosition: State<Float>,
    val hasHardwareSensor: Boolean
)

/**
 * Responsive, lifecycle-aware gravity tilt light position in [0.02f, 0.98f] for metallic Zari.
 * Uses SENSOR_DELAY_GAME (~50Hz) with crisp low-pass smoothing and an epsilon deadband so
 * resting MEMS noise causes 0 GPU redraws/sec, while wrist tilt tracks smoothly and immediately.
 */
@Composable
fun rememberTiltLightSensorState(enabled: Boolean): TiltLightSensorState {
    val context = LocalContext.current
    val sensorInfo = remember(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        manager to sensor
    }
    val hasHardwareSensor = sensorInfo.first != null && sensorInfo.second != null
    val lightState = remember { mutableFloatStateOf(0.5f) }

    LaunchedEffect(enabled) {
        if (!enabled && lightState.floatValue != 0.5f) {
            lightState.floatValue = 0.5f
        }
    }

    if (enabled && hasHardwareSensor) {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(sensorInfo, lifecycleOwner) {
            val sensorManager = sensorInfo.first!!
            val sensor = sensorInfo.second!!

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
                        val next = TiltShimmerMath.smooth(filtered, target, alpha = 0.28f)
                        if (abs(target - next) < 0.0008f) target else next
                    }
                    // Deadband prevents sub-pixel MEMS noise from waking GPU at 50Hz while resting
                    if (abs(filtered - lightState.floatValue) >= 0.0018f) {
                        lightState.floatValue = filtered
                    }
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

    return remember(lightState, hasHardwareSensor) {
        TiltLightSensorState(lightState, hasHardwareSensor)
    }
}
