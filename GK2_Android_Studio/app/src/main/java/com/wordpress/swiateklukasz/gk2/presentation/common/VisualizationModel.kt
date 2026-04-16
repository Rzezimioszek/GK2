package com.wordpress.swiateklukasz.gk2.presentation.common

import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint

/**
 * Ujednolicony model danych wizualizacji dla komponentu GeodesyCanvas.
 * Oddziela punkty bazowe (osnowę) od punktów wynikowych.
 */
data class VisualizationData(
    val basePoints: List<GeoPoint> = emptyList(),
    val resultPoints: List<GeoPoint> = emptyList(),
    val lines: List<Pair<GeoPoint, GeoPoint>> = emptyList(),
    val circles: List<Pair<GeoPoint, Double>> = emptyList(),
    val highlightedPoints: List<GeoPoint> = emptyList()
)
