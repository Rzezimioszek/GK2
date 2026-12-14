package com.wordpress.swiateklukasz.gk2.feature.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.engine.LocationEngineCallback
import org.maplibre.android.location.engine.LocationEngineRequest
import org.maplibre.android.location.engine.LocationEngineResult
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style

/** Pozycja telefonu: WGS84 i dokładność pozioma [m] (null, gdy system jej nie podał). */
data class DevicePosition(val latitude: Double, val longitude: Double, val accuracy: Float?)

fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/**
 * Włącza warstwę pozycji MapLibre (silnik lokalizacji systemu Android, bez usług Google)
 * i przekazuje kolejne odczyty do [onPosition]. Wywołać ponownie po każdej zmianie stylu.
 * @return funkcja zatrzymująca aktualizacje.
 */
@SuppressLint("MissingPermission") // sprawdzane przez hasLocationPermission przed wywołaniem
fun enableMyLocation(
    context: Context,
    map: MapLibreMap,
    style: Style,
    follow: Boolean,
    onPosition: (DevicePosition) -> Unit,
): () -> Unit {
    if (!hasLocationPermission(context)) return {}
    val request = LocationEngineRequest.Builder(2_000)
        .setPriority(LocationEngineRequest.PRIORITY_HIGH_ACCURACY)
        .setFastestInterval(1_000)
        .build()
    val component = map.locationComponent
    component.activateLocationComponent(
        LocationComponentActivationOptions.Builder(context, style)
            .useDefaultLocationEngine(true)
            .locationEngineRequest(request)
            .build(),
    )
    component.isLocationComponentEnabled = true
    component.renderMode = RenderMode.COMPASS
    if (follow) component.cameraMode = CameraMode.TRACKING
    component.lastKnownLocation?.let { onPosition(it.toPosition()) }

    val engine = component.locationEngine ?: return {}
    val callback = object : LocationEngineCallback<LocationEngineResult> {
        override fun onSuccess(result: LocationEngineResult?) {
            result?.lastLocation?.let { onPosition(it.toPosition()) }
        }

        override fun onFailure(exception: Exception) = Unit
    }
    engine.requestLocationUpdates(request, callback, Looper.getMainLooper())
    return { engine.removeLocationUpdates(callback) }
}

private fun Location.toPosition() = DevicePosition(latitude, longitude, if (hasAccuracy()) accuracy else null)
