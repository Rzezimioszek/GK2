package com.wordpress.swiateklukasz.gk2.core.data.calc

import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.ControlPoint
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyError
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.LevelingObservation
import com.wordpress.swiateklukasz.gk2.core.geodesy.NetworkObservation
import com.wordpress.swiateklukasz.gk2.core.geodesy.NetworkPoint
import com.wordpress.swiateklukasz.gk2.core.geodesy.adjustLevelingNetwork
import com.wordpress.swiateklukasz.gk2.core.geodesy.adjustNetwork
import com.wordpress.swiateklukasz.gk2.core.geodesy.circularCurve
import com.wordpress.swiateklukasz.gk2.core.geodesy.helmertTransformation
import com.wordpress.swiateklukasz.gk2.core.geodesy.polarStakeout
import com.wordpress.swiateklukasz.gk2.core.geodesy.transitionCurve
import com.wordpress.swiateklukasz.gk2.core.geodesy.ContourLine
import com.wordpress.swiateklukasz.gk2.core.geodesy.EarthworkResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.EarthworkVolumes
import com.wordpress.swiateklukasz.gk2.core.geodesy.SpatialPoint
import com.wordpress.swiateklukasz.gk2.core.geodesy.Tin
import com.wordpress.swiateklukasz.gk2.core.geodesy.balancedLevel
import com.wordpress.swiateklukasz.gk2.core.geodesy.contours
import com.wordpress.swiateklukasz.gk2.core.geodesy.earthworkVolumes
import com.wordpress.swiateklukasz.gk2.core.geodesy.fitPlane
import com.wordpress.swiateklukasz.gk2.core.geodesy.triangulate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- Wyrównanie sieci poziomej ---

enum class ObservationType { ANGLE, DIRECTION, DISTANCE, AZIMUTH }

/**
 * Obserwacja sieci. Kąt: [station], [target] = lewy, [target2] = prawy (kąt w prawo od lewego);
 * kierunek, azymut, długość: [station] → [target]. [value] — radiany lub metry, [sigma] — jak [value].
 */
@Serializable
data class NetworkObservationData(
    val type: ObservationType,
    val station: String,
    val target: String,
    val target2: String? = null,
    val value: Double,
    val sigma: Double,
) {
    val label: String
        get() = when (type) {
            ObservationType.ANGLE -> "Kąt $station: $target–$target2"
            ObservationType.DIRECTION -> "Kierunek $station→$target"
            ObservationType.DISTANCE -> "Długość $station–$target"
            ObservationType.AZIMUTH -> "Azymut $station→$target"
        }
}

/**
 * Ścisłe wyrównanie sieci poziomej metodą pośredniczącą.
 * [unknown] — punkty wyznaczane z ich współrzędnymi przybliżonymi (np. z ciągu czy wcięcia).
 */
@Serializable
@SerialName("network")
data class NetworkInput(
    val fixed: List<PointSnapshot>,
    val unknown: List<PointSnapshot>,
    val observations: List<NetworkObservationData>,
) : CalculationInput {
    override val title get() = "Wyrównanie sieci: ${unknown.joinToString { it.name }}"

    override fun compute(): GeodesyResult<CalculationOutput> {
        val points = fixed.map { NetworkPoint.fixed(it.name, it.coordinates) } +
            unknown.map { NetworkPoint.unknown(it.name, it.coordinates) }
        val obs = observations.map { o ->
            when (o.type) {
                ObservationType.ANGLE -> NetworkObservation.HorizontalAngle(
                    o.station, o.target, o.target2 ?: return GeodesyResult.Failure(GeodesyError.UNKNOWN_POINT),
                    Angle(o.value), o.sigma,
                )
                ObservationType.DIRECTION -> NetworkObservation.Direction(o.station, o.target, Angle(o.value), o.sigma)
                ObservationType.DISTANCE -> NetworkObservation.Distance(o.station, o.target, o.value, o.sigma)
                ObservationType.AZIMUTH -> NetworkObservation.Azimuth(o.station, o.target, Angle(o.value), o.sigma)
            }
        }
        val result = when (val r = adjustNetwork(points, obs)) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return r
        }
        val values = buildMap {
            put(CalculationValue.DEGREES_OF_FREEDOM, result.degreesOfFreedom.toDouble())
            result.unitError?.let { put(CalculationValue.UNIT_ERROR, it) }
        }
        return GeodesyResult.Success(
            CalculationOutput(
                points = unknown.map { PointSnapshot.of(it.name, result.coordinates.getValue(it.name)) },
                values = values,
                accuracies = unknown.mapNotNull { p ->
                    result.accuracy(p.name)?.let { a ->
                        PointAccuracyRow(p.name, a.mx, a.my, a.mp, a.ellipse.semiMajor, a.ellipse.semiMinor, a.ellipse.azimuth.radians)
                    }
                },
                residuals = observations.zip(result.residuals) { o, v ->
                    ResidualRow(o.label, if (o.type == ObservationType.DISTANCE) ResidualKind.LENGTH else ResidualKind.ANGLE, v)
                },
            ),
        )
    }
}

// --- Sieć niwelacyjna ---

@Serializable
data class HeightSnapshot(val name: String, val h: Double)

@Serializable
data class LevelingObservationData(val from: String, val to: String, val heightDifference: Double, val lengthKm: Double)

/** Wyrównanie sieci niwelacyjnej; wagi 1/L. Wynik: wysokości punktów (zapisywane jako H). */
@Serializable
@SerialName("leveling")
data class LevelingNetworkInput(
    val benchmarks: List<HeightSnapshot>,
    val observations: List<LevelingObservationData>,
) : CalculationInput {
    override val title get() = "Sieć niwelacyjna: ${unknownNames().joinToString()}"

    private fun unknownNames() = observations.flatMap { listOf(it.from, it.to) }.distinct()
        .filter { n -> benchmarks.none { it.name == n } }

    override fun compute(): GeodesyResult<CalculationOutput> {
        val result = when (
            val r = adjustLevelingNetwork(
                benchmarks.associate { it.name to it.h },
                observations.map { LevelingObservation(it.from, it.to, it.heightDifference, it.lengthKm) },
            )
        ) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return r
        }
        val unknown = unknownNames()
        return GeodesyResult.Success(
            CalculationOutput(
                values = buildMap {
                    put(CalculationValue.DEGREES_OF_FREEDOM, result.degreesOfFreedom.toDouble())
                    result.unitError?.let { put(CalculationValue.UNIT_ERROR_LEVELING, it) }
                },
                heights = unknown.associateWith { result.heights.getValue(it) },
                heightErrors = result.heightErrors.filterKeys { it in unknown },
                residuals = observations.zip(result.residuals) { o, v ->
                    ResidualRow("Δh ${o.from}→${o.to}", ResidualKind.LENGTH, v)
                },
            ),
        )
    }
}

// --- Transformacja ---

/** Punkt dostosowania: nazwa, współrzędne w układzie pierwotnym (x, y) i wtórnym (X, Y). */
@Serializable
data class ControlPair(val name: String, val x: Double, val y: Double, val targetX: Double, val targetY: Double)

/**
 * Transformacja Helmerta (MNK) z ≥ 2 punktów dostosowania; przelicza [points] do układu wtórnego.
 * Nowe punkty dostają nazwę z przyrostkiem [suffix], żeby nie mieszać układów pod jedną nazwą.
 */
@Serializable
@SerialName("helmert")
data class HelmertInput(
    val control: List<ControlPair>,
    val points: List<PointSnapshot>,
    val suffix: String,
) : CalculationInput {
    override val title get() = "Transformacja (${control.size} pkt dostosowania): ${points.size} pkt"

    override fun compute(): GeodesyResult<CalculationOutput> {
        val t = when (
            val r = helmertTransformation(control.map { ControlPoint(Coordinates(it.x, it.y), Coordinates(it.targetX, it.targetY)) })
        ) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return r
        }
        return GeodesyResult.Success(
            CalculationOutput(
                points = points.map { PointSnapshot.of(it.name + suffix, t.transform(it.coordinates)) },
                values = buildMap {
                    put(CalculationValue.SCALE, t.scale)
                    put(CalculationValue.ROTATION, t.rotation.radians)
                    if (control.size > 2) {
                        put(CalculationValue.MEAN_ERROR_X, t.meanErrorX)
                        put(CalculationValue.MEAN_ERROR_Y, t.meanErrorY)
                        put(CalculationValue.MEAN_ERROR, t.meanError)
                    }
                },
                residuals = control.zip(t.residuals) { c, v -> ResidualRow(c.name, ResidualKind.COORDINATES, v.x, v.y) },
            ),
        )
    }
}

// --- Tyczenie tras ---

/** Kolejne odległości co [step] (bez 0 i [total]); pusto, gdy krok ≤ 0. */
internal fun stations(total: Double, step: Double?): List<Double> {
    if (step == null || step <= 0.0) return emptyList()
    val count = (total / step).toInt()
    return (1..count).map { it * step }.filter { it < total - 1e-6 }
}

/**
 * Łuk kołowy w załamaniu trasy: punkty główne PŁ, SŁ, KŁ i pośrednie co [step] wzdłuż łuku.
 * Miary tyczenia: pierwsza połowa z PŁ na wierzchołek, druga z KŁ na wierzchołek.
 */
@Serializable
@SerialName("circularCurve")
data class CircularCurveInput(
    val start: PointSnapshot,
    val vertex: PointSnapshot,
    val end: PointSnapshot,
    val radius: Double,
    val step: Double? = null,
    val prefix: String = "",
) : CalculationInput {
    override val title get() = "Łuk kołowy R = $radius m w ${vertex.name}"

    override fun compute(): GeodesyResult<CalculationOutput> {
        val curve = when (val r = circularCurve(start.coordinates, vertex.coordinates, end.coordinates, radius)) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return r
        }
        val main = listOf(
            PointSnapshot.of("${prefix}PŁ", curve.start),
            PointSnapshot.of("${prefix}SŁ", curve.middle),
            PointSnapshot.of("${prefix}KŁ", curve.end),
        )
        val intermediate = stations(curve.arcLength, step).mapIndexed { i, s ->
            s to PointSnapshot.of("$prefix${i + 1}", curve.pointAt(s))
        }
        val stakeout = intermediate.mapNotNull { (s, p) ->
            stakeoutRow(p, if (s <= curve.arcLength / 2) main[0] else main[2], vertex)
        } + listOfNotNull(stakeoutRow(main[1], main[0], vertex))
        return GeodesyResult.Success(
            CalculationOutput(
                points = main + intermediate.map { it.second },
                values = mapOf(
                    CalculationValue.TURN_ANGLE to curve.turnAngle.radians,
                    CalculationValue.TANGENT_LENGTH to curve.tangentLength,
                    CalculationValue.ARC_LENGTH to curve.arcLength,
                    CalculationValue.EXTERNAL_DISTANCE to curve.externalDistance,
                ),
                stakeout = stakeout,
            ),
        )
    }
}

/** Łuk kołowy z symetrycznymi klotoidami: O1, P1, SŁ, P2, O2 i punkty pośrednie co [step] od O1. */
@Serializable
@SerialName("transitionCurve")
data class TransitionCurveInput(
    val start: PointSnapshot,
    val vertex: PointSnapshot,
    val end: PointSnapshot,
    val radius: Double,
    val clothoidLength: Double,
    val step: Double? = null,
    val prefix: String = "",
) : CalculationInput {
    override val title get() = "Trasa z klotoidami R = $radius m, L = $clothoidLength m w ${vertex.name}"

    override fun compute(): GeodesyResult<CalculationOutput> {
        val route = when (val r = transitionCurve(start.coordinates, vertex.coordinates, end.coordinates, radius, clothoidLength)) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return r
        }
        val main = listOf(
            PointSnapshot.of("${prefix}O1", route.o1),
            PointSnapshot.of("${prefix}P1", route.p1),
            PointSnapshot.of("${prefix}SŁ", route.middle),
            PointSnapshot.of("${prefix}P2", route.p2),
            PointSnapshot.of("${prefix}O2", route.o2),
        )
        val intermediate = stations(route.totalLength, step).mapIndexed { i, s ->
            s to PointSnapshot.of("$prefix${i + 1}", route.pointAt(s))
        }
        val stakeout = intermediate.mapNotNull { (s, p) ->
            stakeoutRow(p, if (s <= route.totalLength / 2) main[0] else main[4], vertex)
        } + listOfNotNull(stakeoutRow(main[1], main[0], vertex), stakeoutRow(main[3], main[4], vertex))
        return GeodesyResult.Success(
            CalculationOutput(
                points = main + intermediate.map { it.second },
                values = mapOf(
                    CalculationValue.TURN_ANGLE to route.turnAngle.radians,
                    CalculationValue.ARC_ANGLE to route.arcAngle.radians,
                    CalculationValue.CLOTHOID_PARAMETER to route.clothoid.a,
                    CalculationValue.CLOTHOID_TAU to route.clothoid.tau.radians,
                    CalculationValue.CLOTHOID_SHIFT to route.clothoid.shift,
                    CalculationValue.TANGENT_LENGTH to route.tangentLength,
                    CalculationValue.EXTERNAL_DISTANCE to route.externalDistance,
                    CalculationValue.ARC_LENGTH to route.arcLength,
                    CalculationValue.TOTAL_LENGTH to route.totalLength,
                ),
                stakeout = stakeout,
            ),
        )
    }
}

/** null, gdy punkt pokrywa się ze stanowiskiem lub nawiązaniem (nie ma czego tyczyć). */
private fun stakeoutRow(target: PointSnapshot, station: PointSnapshot, reference: PointSnapshot): StakeoutRow? {
    val m = polarStakeout(station.coordinates, reference.coordinates, target.coordinates).getOrNull() ?: return null
    return StakeoutRow(target.name, station.name, reference.name, m.angle.radians, m.distance)
}

// --- Rzeźba terenu: masy ziemne i warstwice ---

/** Punkt z wysokością (do modelu terenu). */
@Serializable
data class Point3Snapshot(val name: String, val x: Double, val y: Double, val h: Double) {
    val spatial get() = SpatialPoint(x, y, h)
}

/** Powierzchnia projektowa dla mas ziemnych. */
enum class DesignSurface {
    /** Poziom o zadanej wysokości. */
    LEVEL,

    /** Poziom, przy którym wykop = nasyp (wysokość obliczana). */
    BALANCED,

    /** Płaszczyzna aproksymująca teren metodą najmniejszych kwadratów (też zrównoważona). */
    PLANE,
}

/**
 * Masy ziemne z modelu terenu (TIN z triangulacji Delaunaya) względem powierzchni projektowej.
 * [maxEdge] — opcjonalne przycięcie wydłużonych trójkątów na obrzeżach.
 */
@Serializable
@SerialName("earthworks")
data class EarthworksInput(
    val points: List<Point3Snapshot>,
    val surface: DesignSurface,
    val designHeight: Double? = null,
    val maxEdge: Double? = null,
) : CalculationInput {
    override val title get() = "Masy ziemne: ${points.size} pkt, " + when (surface) {
        DesignSurface.LEVEL -> "poziom ${"%.2f".format(java.util.Locale.ROOT, designHeight ?: 0.0)}"
        DesignSurface.BALANCED -> "poziom zrównoważony"
        DesignSurface.PLANE -> "płaszczyzna MNK"
    }

    override fun compute(): GeodesyResult<CalculationOutput> {
        val tin = when (val r = triangulate(points.map { it.spatial }, maxEdge)) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return r
        }
        var slopes: Pair<Double, Double>? = null
        val design: (Double, Double) -> Double = when (surface) {
            DesignSurface.LEVEL -> level(designHeight ?: return GeodesyResult.Failure(GeodesyError.UNKNOWN_POINT))
            DesignSurface.BALANCED -> level(balancedLevel(tin))
            DesignSurface.PLANE -> {
                val fit = when (val r = fitPlane(tin.points)) {
                    is GeodesyResult.Success -> r.value
                    is GeodesyResult.Failure -> return r
                }
                // Płaszczyzna MNK przesunięta tak, by na modelu TIN masy się bilansowały.
                val shift = tin.triangles.sumOf { t ->
                    tin.area(t) * t.vertices.sumOf { i -> tin.points[i].h - fit.heightAt(tin.points[i].x, tin.points[i].y) } / 3
                } / tin.area
                slopes = fit.ex to fit.ey
                val plane: (Double, Double) -> Double = { x, y -> fit.heightAt(x, y) + shift }
                plane
            }
        }
        val r = earthworkVolumes(tin, design)
        val hs = points.map { it.h }
        val values = buildMap {
            put(CalculationValue.VOLUME_CUT, r.volumes.cut)
            put(CalculationValue.VOLUME_FILL, r.volumes.fill)
            put(CalculationValue.VOLUME_BALANCE, r.volumes.balance)
            put(CalculationValue.AREA, r.area)
            put(CalculationValue.AREA_CUT, r.cutArea)
            put(CalculationValue.AREA_FILL, r.fillArea)
            if (surface != DesignSurface.PLANE) put(CalculationValue.DESIGN_HEIGHT, design(0.0, 0.0))
            slopes?.let { (ex, ey) -> put(CalculationValue.SLOPE_X, ex); put(CalculationValue.SLOPE_Y, ey) }
            put(CalculationValue.MIN_HEIGHT, hs.min())
            put(CalculationValue.MAX_HEIGHT, hs.max())
            put(CalculationValue.TRIANGLES, tin.triangles.size.toDouble())
        }
        return GeodesyResult.Success(
            CalculationOutput(
                values = values,
                residuals = points.zip(r.differences) { p, d -> ResidualRow(p.name, ResidualKind.WORK_HEIGHT, d) },
            ),
        )
    }

    private fun level(h: Double): (Double, Double) -> Double = { _, _ -> h }

    /** Model i powierzchnia projektowa — do szkicu (wykop/nasyp w trójkątach). */
    fun model(): Pair<Tin, EarthworkResult>? {
        val tin = (triangulate(points.map { it.spatial }, maxEdge) as? GeodesyResult.Success)?.value ?: return null
        val out = (compute() as? GeodesyResult.Success)?.value ?: return null
        val diffs = out.residuals.map { it.value }
        val means = tin.triangles.map { t -> t.vertices.sumOf { diffs[it] } / 3 }
        return tin to EarthworkResult(EarthworkVolumes(0.0, 0.0), tin.area, 0.0, 0.0, diffs, means)
    }
}

/** Warstwice z modelu terenu co [interval] m. */
@Serializable
@SerialName("contours")
data class ContoursInput(
    val points: List<Point3Snapshot>,
    val interval: Double,
    val maxEdge: Double? = null,
) : CalculationInput {
    override val title get() = "Warstwice co ${"%.2f".format(java.util.Locale.ROOT, interval).trimEnd('0').trimEnd('.')} m: ${points.size} pkt"

    fun model(): Pair<Tin, List<ContourLine>>? {
        val tin = (triangulate(points.map { it.spatial }, maxEdge) as? GeodesyResult.Success)?.value ?: return null
        val lines = (contours(tin, interval) as? GeodesyResult.Success)?.value ?: return null
        return tin to lines
    }

    override fun compute(): GeodesyResult<CalculationOutput> {
        val tin = when (val r = triangulate(points.map { it.spatial }, maxEdge)) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return r
        }
        val lines = when (val r = contours(tin, interval)) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return r
        }
        val hs = points.map { it.h }
        return GeodesyResult.Success(
            CalculationOutput(
                values = mapOf(
                    CalculationValue.CONTOUR_INTERVAL to interval,
                    CalculationValue.CONTOUR_LINES to lines.map { it.level }.distinct().size.toDouble(),
                    CalculationValue.MIN_HEIGHT to hs.min(),
                    CalculationValue.MAX_HEIGHT to hs.max(),
                    CalculationValue.TRIANGLES to tin.triangles.size.toDouble(),
                    CalculationValue.AREA to tin.area,
                ),
            ),
        )
    }
}
