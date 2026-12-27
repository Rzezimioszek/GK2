package com.wordpress.swiateklukasz.gk2.navigation

import androidx.navigation3.runtime.NavKey
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorType
import kotlinx.serialization.Serializable

/** Typowane trasy aplikacji (Navigation 3). Back stack to zwykła lista tych kluczy. */
@Serializable
data object ProjectListRoute : NavKey

@Serializable
data class ProjectRoute(val projectId: Long, val projectName: String) : NavKey

/** Pomiar GNSS w projekcie. */
@Serializable
data class GnssRoute(val projectId: Long) : NavKey

/** Kalkulator naukowy; [projectId] ≤ 0 — bez projektu. */
@Serializable
data class ScientificCalculatorRoute(val projectId: Long = -1) : NavKey

/** Lokalizator (ULDK, UUG); [projectId] ≤ 0 — bez projektu. */
@Serializable
data class LocatorRoute(val projectId: Long = -1) : NavKey

/** Dojście do punktu projektu ([pointId]; ≤ 0 — wybór na ekranie) albo do miejsca WGS84 z Lokalizatora. */
@Serializable
data class GuideRoute(
    val projectId: Long = -1,
    val pointId: Long = -1,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val label: String = "",
) : NavKey

@Serializable
data class CalculatorRoute(val projectId: Long, val type: CalculatorType) : NavKey
