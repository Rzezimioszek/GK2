package com.wordpress.swiateklukasz.gk2.core.geodesy

/**
 * Wynik obliczenia: sukces albo nazwany powód, dla którego zadanie nie ma rozwiązania.
 * UI tłumaczy [GeodesyError] na komunikat — matematyka nie zna tekstów.
 */
sealed interface GeodesyResult<out T> {
    data class Success<out T>(val value: T) : GeodesyResult<T>
    data class Failure(val error: GeodesyError) : GeodesyResult<Nothing>

    fun getOrNull(): T? = (this as? Success)?.value

    /** Do testów i miejsc, gdzie błąd oznacza bug w kodzie wywołującym. */
    fun getOrThrow(): T = when (this) {
        is Success -> value
        is Failure -> throw IllegalStateException("Obliczenie nie powiodło się: $error")
    }
}

inline fun <T, R> GeodesyResult<T>.map(transform: (T) -> R): GeodesyResult<R> = when (this) {
    is GeodesyResult.Success -> GeodesyResult.Success(transform(value))
    is GeodesyResult.Failure -> this
}

enum class GeodesyError {
    /** Dwa punkty, które muszą być różne, pokrywają się (np. początek i koniec linii). */
    COINCIDENT_POINTS,

    /** Odległość ujemna lub niebędąca liczbą. */
    INVALID_DISTANCE,

    /** Kąty nie tworzą trójkąta (np. α + β ≥ 200g we wcięciu kątowym). */
    INVALID_ANGLES,

    /** Okręgi wcięcia liniowego nie przecinają się. */
    NO_INTERSECTION,

    /** Punkty dostosowania są współliniowe — zadanie nieoznaczone. */
    COLLINEAR_POINTS,

    /** Stanowisko leży na okręgu przez trzy punkty dostosowania (koło niebezpieczne). */
    DANGER_CIRCLE,

    /** Za mało punktów (np. wielobok wymaga co najmniej trzech). */
    NOT_ENOUGH_POINTS,

    /** Proste są równoległe (lub pokrywają się) — brak jednego punktu przecięcia. */
    PARALLEL_LINES,

    /** Liczba obserwacji nie pasuje do zadania (np. w ciągu kątów musi być o jeden więcej niż boków). */
    OBSERVATION_COUNT_MISMATCH,

    /** Waga lub błąd średni obserwacji nie jest liczbą dodatnią. */
    INVALID_WEIGHT,

    /** Układ równań normalnych jest osobliwy — za mało obserwacji lub brak nawiązania (punktów stałych). */
    SINGULAR_SYSTEM,

    /** Iteracje wyrównania się nie zbiegają — zbyt odległe współrzędne przybliżone lub błędne obserwacje. */
    NOT_CONVERGED,

    /** Elementy krzywej nie mieszczą się w zadanym kącie zwrotu trasy (np. za długie klotoidy). */
    CURVE_DOES_NOT_FIT,

    /** Brak punktu o podanym identyfikatorze lub brak jego wysokości/współrzędnych przybliżonych. */
    UNKNOWN_POINT,
}

internal fun <T> success(value: T): GeodesyResult<T> = GeodesyResult.Success(value)
internal fun failure(error: GeodesyError): GeodesyResult<Nothing> = GeodesyResult.Failure(error)

/** Punkty bliżej niż 1 µm traktujemy jako identyczne. */
internal const val COINCIDENCE_TOLERANCE_M = 1e-6
