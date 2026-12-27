package com.wordpress.swiateklukasz.gk2.core.data.calc

import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.LineOffsets
import com.wordpress.swiateklukasz.gk2.core.geodesy.Side
import com.wordpress.swiateklukasz.gk2.core.geodesy.TraverseAngles
import com.wordpress.swiateklukasz.gk2.core.geodesy.angularIntersection
import com.wordpress.swiateklukasz.gk2.core.geodesy.azimuthAndDistance
import com.wordpress.swiateklukasz.gk2.core.geodesy.linearIntersection
import com.wordpress.swiateklukasz.gk2.core.geodesy.map
import com.wordpress.swiateklukasz.gk2.core.geodesy.openTraverse
import com.wordpress.swiateklukasz.gk2.core.geodesy.orthogonalPoint
import com.wordpress.swiateklukasz.gk2.core.geodesy.orthogonalSurvey
import com.wordpress.swiateklukasz.gk2.core.geodesy.polarPointFromReference
import com.wordpress.swiateklukasz.gk2.core.geodesy.polygonMeasures
import com.wordpress.swiateklukasz.gk2.core.geodesy.resection
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Punkt użyty w obliczeniu — zapisujemy jego współrzędne z chwili obliczenia, żeby zapis
 * dało się odtworzyć nawet po późniejszej zmianie lub usunięciu punktu.
 */
@Serializable
data class PointSnapshot(val name: String, val x: Double, val y: Double) {
    val coordinates: Coordinates get() = Coordinates(x, y)

    companion object {
        fun of(name: String, c: Coordinates) = PointSnapshot(name, c.x, c.y)
    }
}

/**
 * Wynik obliczenia: nowe punkty (do zapisania w projekcie) i wartości liczbowe.
 * Kąty w [values] w radianach (klucze w [CalculationValue]), długości w metrach.
 *
 * Pola tabelaryczne dodane później mają wartości domyślne — starsze zapisy nadal się odczytują.
 *
 * @property heights wyrównane wysokości (niwelacja) — zapisywane jako H istniejących punktów.
 * @property heightErrors błędy średnie wysokości [m].
 * @property accuracies błędy średnie i elipsy punktów wyznaczanych.
 * @property residuals poprawki obserwacji / punktów dostosowania.
 * @property stakeout miary biegunowe do tyczenia.
 */
@Serializable
data class CalculationOutput(
    val points: List<PointSnapshot> = emptyList(),
    val values: Map<String, Double> = emptyMap(),
    val heights: Map<String, Double> = emptyMap(),
    val heightErrors: Map<String, Double> = emptyMap(),
    val accuracies: List<PointAccuracyRow> = emptyList(),
    val residuals: List<ResidualRow> = emptyList(),
    val stakeout: List<StakeoutRow> = emptyList(),
)

/** Dokładność punktu: m_x, m_y, m_P [m] i elipsa (półosie [m], azymut dłuższej półosi [rad]). */
@Serializable
data class PointAccuracyRow(
    val name: String,
    val mx: Double,
    val my: Double,
    val mp: Double,
    val semiMajor: Double,
    val semiMinor: Double,
    val azimuthRadians: Double,
)

/** Rodzaj wartości poprawki — decyduje o formatowaniu. */
enum class ResidualKind {
    ANGLE, LENGTH, COORDINATES,

    /** Wysokość robocza: projekt − teren [m] (dodatnia — nasyp, ujemna — wykop). */
    WORK_HEIGHT,
}

/**
 * Poprawka: dla [ResidualKind.COORDINATES] — [value] = V_X, [value2] = V_Y [m];
 * dla kątów — radiany; dla długości — metry.
 */
@Serializable
data class ResidualRow(val label: String, val kind: ResidualKind, val value: Double, val value2: Double? = null)

/** Miary biegunowe: ze [station] z nawiązaniem na [reference] — kąt w prawo [rad] i odległość [m]. */
@Serializable
data class StakeoutRow(
    val name: String,
    val station: String,
    val reference: String,
    val angleRadians: Double,
    val distance: Double,
)

/** Klucze wartości w [CalculationOutput.values]. */
object CalculationValue {
    const val AZIMUTH = "azimuth"
    const val DISTANCE = "distance"
    const val AREA = "area"
    const val PERIMETER = "perimeter"
    const val ANGULAR_MISCLOSURE = "angularMisclosure"
    const val MISCLOSURE_X = "misclosureX"
    const val MISCLOSURE_Y = "misclosureY"
    const val LINEAR_MISCLOSURE = "linearMisclosure"
    const val LENGTH = "length"
    const val LINE_MISCLOSURE = "lineMisclosure"
    const val DANGER_CIRCLE_MARGIN = "dangerCircleMargin"

    // Wyrównanie i transformacja
    const val UNIT_ERROR = "unitError"
    const val UNIT_ERROR_LEVELING = "unitErrorLeveling"
    const val DEGREES_OF_FREEDOM = "degreesOfFreedom"
    const val SCALE = "scale"
    const val ROTATION = "rotation"
    const val MEAN_ERROR_X = "meanErrorX"
    const val MEAN_ERROR_Y = "meanErrorY"
    const val MEAN_ERROR = "meanError"

    // Trasy
    const val TURN_ANGLE = "turnAngle"
    const val TANGENT_LENGTH = "tangentLength"
    const val ARC_LENGTH = "arcLength"
    const val EXTERNAL_DISTANCE = "externalDistance"
    const val CLOTHOID_PARAMETER = "clothoidParameter"
    const val CLOTHOID_TAU = "clothoidTau"
    const val CLOTHOID_SHIFT = "clothoidShift"
    const val ARC_ANGLE = "arcAngle"
    const val TOTAL_LENGTH = "totalLength"

    // Rzeźba terenu i masy ziemne
    const val VOLUME_FILL = "volumeFill"
    const val VOLUME_CUT = "volumeCut"
    const val VOLUME_BALANCE = "volumeBalance"
    const val AREA_FILL = "areaFill"
    const val AREA_CUT = "areaCut"
    const val DESIGN_HEIGHT = "designHeight"
    const val SLOPE_X = "slopeX"
    const val SLOPE_Y = "slopeY"
    const val MIN_HEIGHT = "minHeight"
    const val MAX_HEIGHT = "maxHeight"
    const val TRIANGLES = "triangles"
    const val CONTOUR_INTERVAL = "contourInterval"
    const val CONTOUR_LINES = "contourLines"

    // Dziennik niwelacji
    const val HEIGHT_DIFFERENCE = "heightDifference"
    const val SUM_BACK = "sumBack"
    const val SUM_FORE = "sumFore"
    const val LEVELING_MISCLOSURE = "levelingMisclosure"
    const val LEVELING_TOLERANCE = "levelingTolerance"
    const val SETUP_DISCREPANCY = "setupDiscrepancy"
    const val SETUP_TOLERANCE = "setupTolerance"
}

/**
 * Wejście obliczenia — kompletne dane potrzebne do jego powtórzenia ([compute]).
 * Kąty zapisywane w radianach (bezstratnie), niezależnie od jednostki projektu.
 * Nazwa klasy w JSON (`type`) jest częścią formatu pliku — nie zmieniać bez migracji.
 */
@Serializable
sealed interface CalculationInput {
    /** Krótki opis do listy historii, np. „Biegunowa: 101”. */
    val title: String

    fun compute(): GeodesyResult<CalculationOutput>
}

@Serializable
@SerialName("inverse")
data class InverseInput(val from: PointSnapshot, val to: PointSnapshot) : CalculationInput {
    override val title get() = "Azymut i odległość: ${from.name}–${to.name}"

    override fun compute() = azimuthAndDistance(from.coordinates, to.coordinates).map {
        CalculationOutput(
            values = mapOf(CalculationValue.AZIMUTH to it.azimuth.radians, CalculationValue.DISTANCE to it.distance),
        )
    }
}

@Serializable
@SerialName("polar")
data class PolarInput(
    val station: PointSnapshot,
    val reference: PointSnapshot,
    val targets: List<PolarTarget>,
) : CalculationInput {
    @Serializable
    data class PolarTarget(val name: String, val angleRadians: Double, val distance: Double)

    override val title get() = "Biegunowa ze stanowiska ${station.name}: ${targets.joinToString { it.name }}"

    override fun compute(): GeodesyResult<CalculationOutput> {
        val points = targets.map { t ->
            when (val r = polarPointFromReference(station.coordinates, reference.coordinates, Angle(t.angleRadians), t.distance)) {
                is GeodesyResult.Success -> PointSnapshot.of(t.name, r.value)
                is GeodesyResult.Failure -> return r
            }
        }
        return GeodesyResult.Success(CalculationOutput(points))
    }
}

@Serializable
@SerialName("orthogonal")
data class OrthogonalInput(
    val lineStart: PointSnapshot,
    val lineEnd: PointSnapshot,
    /** Pomierzona miara końcowa (bieżąca punktu końcowego); null — bez wyrównania bieżących. */
    val measuredLength: Double? = null,
    val targets: List<OrthogonalTarget>,
) : CalculationInput {
    @Serializable
    data class OrthogonalTarget(val name: String, val chainage: Double, val offset: Double)

    override val title get() = "Domiary na linii ${lineStart.name}–${lineEnd.name}: ${targets.joinToString { it.name }}"

    override fun compute(): GeodesyResult<CalculationOutput> {
        val offsets = targets.map { LineOffsets(it.chainage, it.offset) }
        if (measuredLength != null) {
            return orthogonalSurvey(lineStart.coordinates, lineEnd.coordinates, measuredLength, offsets).map { s ->
                CalculationOutput(
                    points = targets.zip(s.points) { t, c -> PointSnapshot.of(t.name, c) },
                    values = mapOf(CalculationValue.LINE_MISCLOSURE to s.misclosure),
                )
            }
        }
        val points = targets.zip(offsets).map { (t, o) ->
            when (val r = orthogonalPoint(lineStart.coordinates, lineEnd.coordinates, o)) {
                is GeodesyResult.Success -> PointSnapshot.of(t.name, r.value)
                is GeodesyResult.Failure -> return r
            }
        }
        return GeodesyResult.Success(CalculationOutput(points))
    }
}

@Serializable
@SerialName("linearIntersection")
data class LinearIntersectionInput(
    val a: PointSnapshot,
    val b: PointSnapshot,
    val distanceFromA: Double,
    val distanceFromB: Double,
    val side: Side,
    val resultName: String,
) : CalculationInput {
    override val title get() = "Wcięcie liniowe: $resultName"

    override fun compute() = linearIntersection(a.coordinates, b.coordinates, distanceFromA, distanceFromB).map {
        CalculationOutput(listOf(PointSnapshot.of(resultName, it.on(side))))
    }
}

@Serializable
@SerialName("angularIntersection")
data class AngularIntersectionInput(
    val a: PointSnapshot,
    val b: PointSnapshot,
    val alphaRadians: Double,
    val betaRadians: Double,
    val side: Side,
    val resultName: String,
) : CalculationInput {
    override val title get() = "Wcięcie kątowe: $resultName"

    override fun compute() =
        angularIntersection(a.coordinates, b.coordinates, Angle(alphaRadians), Angle(betaRadians), side).map {
            CalculationOutput(listOf(PointSnapshot.of(resultName, it)))
        }
}

@Serializable
@SerialName("resection")
data class ResectionInput(
    val left: PointSnapshot,
    val middle: PointSnapshot,
    val right: PointSnapshot,
    val alphaRadians: Double,
    val betaRadians: Double,
    val resultName: String,
) : CalculationInput {
    override val title get() = "Wcięcie wstecz: $resultName"

    override fun compute() = resection(
        left.coordinates, middle.coordinates, right.coordinates, Angle(alphaRadians), Angle(betaRadians),
    ).map {
        CalculationOutput(
            points = listOf(PointSnapshot.of(resultName, it.point)),
            values = mapOf(CalculationValue.DANGER_CIRCLE_MARGIN to it.dangerCircleMargin.radians),
        )
    }
}

@Serializable
@SerialName("area")
data class AreaInput(val vertices: List<PointSnapshot>) : CalculationInput {
    override val title
        get() = if (vertices.size <= 4) "Pole: ${vertices.joinToString("–") { it.name }}"
        else "Pole: ${vertices.first().name} … ${vertices.last().name} (${vertices.size} wierzchołków)"

    override fun compute() = polygonMeasures(vertices.map { it.coordinates }).map {
        CalculationOutput(values = mapOf(CalculationValue.AREA to it.area, CalculationValue.PERIMETER to it.perimeter))
    }
}

@Serializable
@SerialName("openTraverse")
data class OpenTraverseInput(
    val startReference: PointSnapshot,
    val start: PointSnapshot,
    val end: PointSnapshot,
    val endReference: PointSnapshot,
    val anglesRadians: List<Double>,
    val distances: List<Double>,
    val angleType: TraverseAngles,
    /** Nazwy punktów wyznaczanych (o jeden mniej niż boków). */
    val newPointNames: List<String>,
) : CalculationInput {
    override val title get() = "Ciąg ${start.name}–${end.name}: ${newPointNames.joinToString()}"

    override fun compute(): GeodesyResult<CalculationOutput> {
        if (newPointNames.size != distances.size - 1) {
            return GeodesyResult.Failure(com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyError.OBSERVATION_COUNT_MISMATCH)
        }
        return openTraverse(
            startReference.coordinates, start.coordinates, end.coordinates, endReference.coordinates,
            anglesRadians.map(::Angle), distances, angleType,
        ).map { t ->
            CalculationOutput(
                points = newPointNames.zip(t.points) { n, c -> PointSnapshot.of(n, c) },
                values = mapOf(
                    CalculationValue.ANGULAR_MISCLOSURE to t.angularMisclosure.radians,
                    CalculationValue.MISCLOSURE_X to t.misclosureX,
                    CalculationValue.MISCLOSURE_Y to t.misclosureY,
                    CalculationValue.LINEAR_MISCLOSURE to t.linearMisclosure,
                    CalculationValue.LENGTH to t.length,
                ),
            )
        }
    }
}
