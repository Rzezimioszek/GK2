package com.wordpress.swiateklukasz.gk2.core.data.model

import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem

/** Projekt obliczeniowy (model używany przez UI). */
data class Project(
    val id: Long,
    val name: String,
    val angleUnit: AngleUnit,
    val precision: Int,
    val createdAt: Long,
    val updatedAt: Long,
    /** Układ współrzędnych projektu; null — lokalny (bez odniesienia do mapy). */
    val coordinateSystem: CoordinateSystem? = null,
)
