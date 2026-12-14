package com.wordpress.swiateklukasz.gk2.core.data.model

import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit

/** Projekt obliczeniowy (model używany przez UI). */
data class Project(
    val id: Long,
    val name: String,
    val angleUnit: AngleUnit,
    val precision: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
