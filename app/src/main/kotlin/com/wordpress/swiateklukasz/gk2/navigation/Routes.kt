package com.wordpress.swiateklukasz.gk2.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Typowane trasy aplikacji (Navigation 3). Back stack to zwykła lista tych kluczy. */
@Serializable
data object ProjectListRoute : NavKey

@Serializable
data class ProjectRoute(val projectId: Long, val projectName: String) : NavKey
