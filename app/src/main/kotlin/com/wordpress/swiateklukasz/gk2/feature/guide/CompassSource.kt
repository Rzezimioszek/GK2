package com.wordpress.swiateklukasz.gk2.feature.guide

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Stan kompasu: azymut magnetyczny [heading] w stopniach; [reliable] = false — wymaga kalibracji. */
data class CompassState(val available: Boolean = true, val heading: Double? = null, val reliable: Boolean = true)

/** Kierunek telefonu z czujnika wektora obrotu (magnetometr + żyroskop + akcelerometr). */
@Singleton
class CompassSource @Inject constructor(@ApplicationContext private val context: Context) {

    fun states(): Flow<CompassState> = callbackFlow {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensor == null) {
            trySend(CompassState(available = false))
            awaitClose { }
            return@callbackFlow
        }
        val display = (context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager).getDisplay(Display.DEFAULT_DISPLAY)
        val matrix = FloatArray(9)
        var heading: Double? = null
        var reliable = true
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                val raw = headingOf(matrix, display?.rotation ?: 0) ?: return
                heading = smoothHeading(heading, raw)
                trySend(CompassState(heading = heading, reliable = reliable))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                reliable = accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
                trySend(CompassState(heading = heading, reliable = reliable))
            }
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { manager.unregisterListener(listener) }
    }
}
