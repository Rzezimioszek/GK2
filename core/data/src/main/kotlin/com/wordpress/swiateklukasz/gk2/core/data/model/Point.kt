package com.wordpress.swiateklukasz.gk2.core.data.model

import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates

/** Skąd punkt pochodzi — przydatne przy filtrowaniu i przy kontroli danych. */
enum class PointOrigin { MANUAL, IMPORTED, CALCULATED, MEASURED }

/**
 * Punkt projektu. [name] (numer punktu) jest unikalny w obrębie projektu.
 *
 * @property isControl punkt osnowy / stały (np. dla wyrównania sieci).
 */
data class Point(
    val id: Long,
    val projectId: Long,
    val name: String,
    val x: Double,
    val y: Double,
    val h: Double?,
    val code: String?,
    val isControl: Boolean,
    val origin: PointOrigin,
    val createdAt: Long,
    val updatedAt: Long,
) {
    val coordinates: Coordinates get() = Coordinates(x, y)
}

/** Dane punktu do zapisu (bez identyfikatorów i znaczników czasu). */
data class PointDraft(
    val name: String,
    val x: Double,
    val y: Double,
    val h: Double? = null,
    val code: String? = null,
    val isControl: Boolean = false,
    val origin: PointOrigin = PointOrigin.MANUAL,
)

/** Powód odrzucenia punktu. */
enum class PointError {
    /** Pusta nazwa. */
    EMPTY_NAME,

    /** Nazwa ze spacją, tabulatorem lub średnikiem — psułaby wymianę plików „nr X Y H”. */
    INVALID_NAME,

    /** W projekcie jest już punkt o tej nazwie. */
    DUPLICATE_NAME,

    /** Współrzędna nie jest skończoną liczbą. */
    INVALID_COORDINATE,

    /** Punkt (lub projekt) nie istnieje. */
    NOT_FOUND,
}

sealed interface PointResult {
    data class Saved(val id: Long) : PointResult
    data class Rejected(val error: PointError) : PointResult
}

internal val FORBIDDEN_NAME_CHARS = Regex("[\\s;]")

/** Walidacja wspólna dla UI, importu i repozytorium. */
fun PointDraft.validate(): PointError? = when {
    name.isBlank() -> PointError.EMPTY_NAME
    FORBIDDEN_NAME_CHARS.containsMatchIn(name.trim()) -> PointError.INVALID_NAME
    !x.isFinite() || !y.isFinite() || (h != null && !h.isFinite()) -> PointError.INVALID_COORDINATE
    else -> null
}
