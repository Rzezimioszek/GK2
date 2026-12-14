package com.wordpress.swiateklukasz.gk2.navigation

import androidx.navigation3.runtime.NavKey
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorType
import kotlinx.serialization.Serializable

/** Typowane trasy aplikacji (Navigation 3). Back stack to zwykła lista tych kluczy. */
@Serializable
data object ProjectListRoute : NavKey

@Serializable
data class ProjectRoute(val projectId: Long, val projectName: String) : NavKey

@Serializable
data class CalculatorRoute(val projectId: Long, val type: CalculatorType) : NavKey
