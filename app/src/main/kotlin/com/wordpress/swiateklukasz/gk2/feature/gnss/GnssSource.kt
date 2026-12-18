package com.wordpress.swiateklukasz.gk2.feature.gnss

import android.annotation.SuppressLint
import android.content.Context
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.OnNmeaMessageListener
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Pozycja z odbiornika GNSS (WGS84). */
data class GnssFix(
    val latitude: Double,
    val longitude: Double,
    /** Wysokość elipsoidalna (WGS84) [m]. */
    val ellipsoidalHeight: Double?,
    /** Wysokość n.p.m. z modelu geoidy Androida (API 34+) [m]. */
    val mslAltitude: Double?,
    /** Dokładność pozioma (68%) [m]. */
    val horizontalAccuracy: Float?,
    val verticalAccuracy: Float?,
    /** Czas pomiaru (UTC, ms) — kolejne epoki różnią się czasem. */
    val time: Long,
    /** Czas odbioru na zegarze telefonu — do oceny „wieku” pozycji. */
    val receivedAt: Long,
)

/** Bieżący stan odbiornika. */
data class GnssSnapshot(
    val fix: GnssFix? = null,
    val satellites: List<Satellite> = emptyList(),
    val nmea: NmeaInfo = NmeaInfo(),
    val providerEnabled: Boolean = true,
)

/** Dostęp do odbiornika GNSS telefonu: pozycje z dostawcy GPS (bez fuzji z Wi-Fi/siecią), satelity, NMEA. */
@Singleton
class GnssSource @Inject constructor(@ApplicationContext private val context: Context) {

    private val manager get() = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun isEnabled(): Boolean = runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)

    /** Strumień stanu odbiornika; wymaga uprawnienia ACCESS_FINE_LOCATION (sprawdzane przed subskrypcją). */
    @SuppressLint("MissingPermission")
    fun snapshots(): Flow<GnssSnapshot> = callbackFlow {
        val lm = manager
        val handler = Handler(Looper.getMainLooper())
        var state = GnssSnapshot(providerEnabled = isEnabled())
        fun emit(new: GnssSnapshot) { state = new; trySend(new) }
        trySend(state)

        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) = emit(state.copy(fix = location.toFix(), providerEnabled = true))
            override fun onProviderEnabled(provider: String) = emit(state.copy(providerEnabled = true))
            override fun onProviderDisabled(provider: String) = emit(state.copy(providerEnabled = false, fix = null, satellites = emptyList()))
            @Deprecated("Wymagane na starszych Androidach")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }
        val statusCallback = object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                val sats = (0 until status.satelliteCount).map { i ->
                    Satellite(
                        constellation = Constellation.of(status.getConstellationType(i)),
                        svid = status.getSvid(i),
                        cn0 = status.getCn0DbHz(i),
                        elevation = status.getElevationDegrees(i),
                        azimuth = status.getAzimuthDegrees(i),
                        usedInFix = status.usedInFix(i),
                    )
                }
                emit(state.copy(satellites = sats))
            }

            override fun onStopped() = emit(state.copy(satellites = emptyList()))
        }
        val nmeaListener = OnNmeaMessageListener { message, _ ->
            val updated = Nmea.update(state.nmea, message)
            if (updated != state.nmea) emit(state.copy(nmea = updated))
        }

        runCatching {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 0f, locationListener, Looper.getMainLooper())
            lm.registerGnssStatusCallback(statusCallback, handler)
            lm.addNmeaListener(nmeaListener, handler)
        }.onFailure { close(it) }

        awaitClose {
            lm.removeUpdates(locationListener)
            lm.unregisterGnssStatusCallback(statusCallback)
            lm.removeNmeaListener(nmeaListener)
        }
    }

    private fun Location.toFix() = GnssFix(
        latitude = latitude,
        longitude = longitude,
        ellipsoidalHeight = if (hasAltitude()) altitude else null,
        mslAltitude = if (Build.VERSION.SDK_INT >= 34 && hasMslAltitude()) mslAltitudeMeters else null,
        horizontalAccuracy = if (hasAccuracy()) accuracy else null,
        verticalAccuracy = if (hasVerticalAccuracy()) verticalAccuracyMeters else null,
        time = time,
        receivedAt = System.currentTimeMillis(),
    )
}
