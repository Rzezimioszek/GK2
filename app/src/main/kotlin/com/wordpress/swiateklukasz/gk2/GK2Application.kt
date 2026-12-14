package com.wordpress.swiateklukasz.gk2

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import org.maplibre.android.MapLibre

@HiltAndroidApp
class GK2Application : Application() {
    override fun onCreate() {
        super.onCreate()
        // Inicjalizacja silnika map (bez klucza API — podkłady nie wymagają uwierzytelnienia).
        MapLibre.getInstance(this)
    }
}
