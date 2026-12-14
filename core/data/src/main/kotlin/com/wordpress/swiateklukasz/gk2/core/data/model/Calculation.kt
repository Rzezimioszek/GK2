package com.wordpress.swiateklukasz.gk2.core.data.model

import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationOutput

/** Zapisane obliczenie z historii projektu. */
data class Calculation(
    val id: Long,
    val projectId: Long,
    val title: String,
    val input: CalculationInput,
    val output: CalculationOutput,
    val createdAt: Long,
)
