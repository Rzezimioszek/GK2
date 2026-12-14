package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Kierunek skrętu trasy. */
enum class Turn { LEFT, RIGHT }

/** Kąt zwrotu trasy start → wierzchołek → koniec (dodatni w prawo) w przedziale (−π, π). */
private fun turnAngle(start: Coordinates, vertex: Coordinates, end: Coordinates): Angle =
    (rawAzimuth(vertex, end) - rawAzimuth(start, vertex)).signed()

/** Wektor jednostkowy pod azymutem. */
private fun unit(azimuth: Angle) = Coordinates(cos(azimuth.radians), sin(azimuth.radians))

/** Prawa normalna do kierunku (ux, uy) w układzie X=N, Y=E. */
private fun rightNormal(u: Coordinates) = Coordinates(-u.y, u.x)

private operator fun Coordinates.times(k: Double) = Coordinates(x * k, y * k)

/**
 * Łuk kołowy wpisany w załamanie trasy (temat: tyczenie łuku kołowego).
 *
 * @property turnAngle kąt zwrotu trasy α (wartość bezwzględna).
 * @property tangentLength styczna t = R·tg(α/2).
 * @property arcLength długość łuku R·α.
 * @property externalDistance odległość wierzchołka od środka łuku Z = R·(sec(α/2) − 1).
 */
data class CircularCurve(
    val radius: Double,
    val turn: Turn,
    val turnAngle: Angle,
    val tangentLength: Double,
    val arcLength: Double,
    val externalDistance: Double,
    val start: Coordinates,
    val middle: Coordinates,
    val end: Coordinates,
    val center: Coordinates,
    private val startAzimuth: Angle,
) {
    /** Punkt łuku w odległości (po łuku) [arcLength] od początku łuku. */
    fun pointAt(arcLength: Double): Coordinates {
        val phi = arcLength / radius
        val sign = if (turn == Turn.RIGHT) 1.0 else -1.0
        // Z początku łuku: kąt stycznej z cięciwą φ/2, cięciwa 2R·sin(φ/2).
        return movedBy(start, startAzimuth + Angle(sign * phi / 2), 2 * radius * sin(phi / 2))
    }
}

/**
 * Łuk kołowy o promieniu [radius] między stycznymi [start] → [vertex] i [vertex] → [end]
 * ([start] i [end] — dowolne punkty na stycznych).
 */
fun circularCurve(start: Coordinates, vertex: Coordinates, end: Coordinates, radius: Double): GeodesyResult<CircularCurve> {
    if (!(radius > 0.0)) return failure(GeodesyError.INVALID_DISTANCE)
    if (start.distanceTo(vertex) < COINCIDENCE_TOLERANCE_M || end.distanceTo(vertex) < COINCIDENCE_TOLERANCE_M) {
        return failure(GeodesyError.COINCIDENT_POINTS)
    }
    val alpha = turnAngle(start, vertex, end)
    if (abs(alpha.radians) < 1e-9 || abs(alpha.radians) > PI - 1e-9) return failure(GeodesyError.COLLINEAR_POINTS)
    val turn = if (alpha.radians > 0) Turn.RIGHT else Turn.LEFT
    val sign = if (turn == Turn.RIGHT) 1.0 else -1.0
    val a = abs(alpha.radians)
    val t = radius * tan(a / 2)
    val inAz = rawAzimuth(start, vertex)
    val outAz = rawAzimuth(vertex, end)
    val pStart = movedBy(vertex, inAz + Angle.HALF, t)
    val pEnd = movedBy(vertex, outAz, t)
    val center = pStart + rightNormal(unit(inAz)) * (sign * radius)
    val toVertex = rawAzimuth(center, vertex)
    return success(
        CircularCurve(
            radius = radius,
            turn = turn,
            turnAngle = Angle(a),
            tangentLength = t,
            arcLength = radius * a,
            externalDistance = radius * (1 / cos(a / 2) - 1),
            start = pStart,
            middle = movedBy(center, toVertex, radius),
            end = pEnd,
            center = center,
            startAzimuth = inAz,
        ),
    )
}

/**
 * Klotoida o parametrze [a] (L·R = a²). Układ lokalny: początek w punkcie przegięcia O,
 * oś X wzdłuż stycznej głównej, oś Y w stronę wypukłości łuku (prostopadle).
 */
data class Clothoid(val a: Double) {

    /** Kąt zwrotu stycznej τ = L²/(2a²). */
    fun tangentAngle(length: Double) = Angle(length * length / (2 * a * a))

    /**
     * Współrzędne lokalne punktu w odległości [length] (po łuku) od O — pełne szeregi
     * X = L·Σ(−1)ⁿτ²ⁿ/((4n+1)(2n)!), Y = L·Σ(−1)ⁿτ²ⁿ⁺¹/((4n+3)(2n+1)!),
     * których pierwsze wyrazy to X = L − L⁵/(40a⁴) + …, Y = L³/(6a²) − L⁷/(336a⁶) + ….
     */
    fun localPoint(length: Double): Coordinates {
        val tau = length * length / (2 * a * a)
        var x = 0.0
        var y = 0.0
        var power = 1.0 // τ^k / k!
        var k = 0
        while (k < 60) {
            val term = power / (2 * k + 1)
            val signed = if ((k / 2) % 2 == 0) term else -term
            if (k % 2 == 0) x += signed else y += signed
            if (abs(term) < 1e-17) break
            k++
            power *= tau / k
        }
        return Coordinates(length * x, length * y)
    }
}

/**
 * Elementy klotoidy w punkcie styku P z łukiem kołowym o promieniu R (długość klotoidy L).
 * Oznaczenia jak w materiałach do tematu „trasa z symetrycznymi krzywymi przejściowymi”.
 */
data class ClothoidElements(
    val a: Double,
    val length: Double,
    val radius: Double,
    /** Kąt zwrotu stycznej τ = L/(2R). */
    val tau: Angle,
    val x: Double,
    val y: Double,
    /** Odsunięcie łuku kołowego od stycznej głównej H = Y − R(1 − cos τ). */
    val shift: Double,
    /** Odcięta środka okręgu X_S = X − R·sin τ. */
    val centerX: Double,
    /** T = X + Y·tg τ. */
    val mainTangent: Double,
    /** Długa styczna T_D = X − Y·ctg τ. */
    val longTangent: Double,
    /** Krótka styczna T_K = Y / sin τ. */
    val shortTangent: Double,
    /** Normalna N = Y / cos τ. */
    val normal: Double,
    /** Podstyczna U = Y·ctg τ. */
    val subtangent: Double,
    /** Podnormalna V = Y·tg τ. */
    val subnormal: Double,
    /** Odległość P od O: C = √(X² + Y²). */
    val chord: Double,
    /** Kąt kierunkowy cięciwy OP względem osi X: ω = arctg(Y/X). */
    val chordAngle: Angle,
)

fun clothoidElements(radius: Double, length: Double): GeodesyResult<ClothoidElements> {
    if (!(radius > 0.0) || !(length > 0.0)) return failure(GeodesyError.INVALID_DISTANCE)
    val a = sqrt(radius * length)
    val tau = length / (2 * radius)
    val p = Clothoid(a).localPoint(length)
    val tanTau = tan(tau)
    return success(
        ClothoidElements(
            a = a,
            length = length,
            radius = radius,
            tau = Angle(tau),
            x = p.x,
            y = p.y,
            shift = p.y - radius * (1 - cos(tau)),
            centerX = p.x - radius * sin(tau),
            mainTangent = p.x + p.y * tanTau,
            longTangent = p.x - p.y / tanTau,
            shortTangent = p.y / sin(tau),
            normal = p.y / cos(tau),
            subtangent = p.y / tanTau,
            subnormal = p.y * tanTau,
            chord = kotlin.math.hypot(p.x, p.y),
            chordAngle = Angle(atan2(p.y, p.x)),
        ),
    )
}

/**
 * Łuk kołowy z symetrycznymi klotoidami w załamaniu trasy [start] → [vertex] → [end].
 *
 * Punkty główne: O1 (początek klotoidy), P1 (styk klotoida–łuk), SŁ (środek łuku), P2, O2.
 * Kąt zwrotu trasy γ = α + 2τ.
 */
data class TransitionCurve(
    val clothoid: ClothoidElements,
    val turn: Turn,
    val turnAngle: Angle,
    /** Kąt środkowy części kołowej α = γ − 2τ. */
    val arcAngle: Angle,
    /** T₀ = W–O1 = W–O2 = X_S + (R + H)·tg(γ/2). */
    val tangentLength: Double,
    /** Z — odległość wierzchołka od środka łuku wzdłuż dwusiecznej: (R + H)(sec(γ/2) − 1) + H. */
    val externalDistance: Double,
    val o1: Coordinates,
    val p1: Coordinates,
    val middle: Coordinates,
    val p2: Coordinates,
    val o2: Coordinates,
    val center: Coordinates,
    private val inAzimuth: Angle,
    private val outAzimuth: Angle,
) {
    val arcLength: Double get() = clothoid.radius * arcAngle.radians

    /** Długość całej krzywej O1 → O2. */
    val totalLength: Double get() = 2 * clothoid.length + arcLength

    /** Punkt krzywej w odległości [chainage] (po krzywej) od O1. */
    fun pointAt(chainage: Double): Coordinates {
        val sign = if (turn == Turn.RIGHT) 1.0 else -1.0
        val spiral = Clothoid(clothoid.a)
        return when {
            chainage <= clothoid.length -> {
                val p = spiral.localPoint(chainage)
                val u = unit(inAzimuth)
                o1 + u * p.x + rightNormal(u) * (sign * p.y)
            }
            chainage <= clothoid.length + arcLength -> {
                val phi = (chainage - clothoid.length) / clothoid.radius
                movedBy(center, rawAzimuth(center, p1) + Angle(sign * phi), clothoid.radius)
            }
            else -> {
                val p = spiral.localPoint(totalLength - chainage)
                val u = unit(outAzimuth)
                o2 - u * p.x + rightNormal(u) * (sign * p.y)
            }
        }
    }
}

fun transitionCurve(
    start: Coordinates,
    vertex: Coordinates,
    end: Coordinates,
    radius: Double,
    clothoidLength: Double,
): GeodesyResult<TransitionCurve> {
    if (start.distanceTo(vertex) < COINCIDENCE_TOLERANCE_M || end.distanceTo(vertex) < COINCIDENCE_TOLERANCE_M) {
        return failure(GeodesyError.COINCIDENT_POINTS)
    }
    val elements = when (val r = clothoidElements(radius, clothoidLength)) {
        is GeodesyResult.Success -> r.value
        is GeodesyResult.Failure -> return r
    }
    val gammaSigned = turnAngle(start, vertex, end)
    val gamma = abs(gammaSigned.radians)
    if (gamma < 1e-9 || gamma > PI - 1e-9) return failure(GeodesyError.COLLINEAR_POINTS)
    val arcAngle = gamma - 2 * elements.tau.radians
    if (arcAngle < 0) return failure(GeodesyError.CURVE_DOES_NOT_FIT)
    val turn = if (gammaSigned.radians > 0) Turn.RIGHT else Turn.LEFT
    val sign = if (turn == Turn.RIGHT) 1.0 else -1.0

    val inAz = rawAzimuth(start, vertex)
    val outAz = rawAzimuth(vertex, end)
    val rh = radius + elements.shift
    val t0 = elements.centerX + rh * tan(gamma / 2)
    val uIn = unit(inAz)
    val uOut = unit(outAz)
    val o1 = vertex - uIn * t0
    val o2 = vertex + uOut * t0
    val p1 = o1 + uIn * elements.x + rightNormal(uIn) * (sign * elements.y)
    val p2 = o2 - uOut * elements.x + rightNormal(uOut) * (sign * elements.y)
    val center = o1 + uIn * elements.centerX + rightNormal(uIn) * (sign * rh)
    return success(
        TransitionCurve(
            clothoid = elements,
            turn = turn,
            turnAngle = Angle(gamma),
            arcAngle = Angle(arcAngle),
            tangentLength = t0,
            externalDistance = rh * (1 / cos(gamma / 2) - 1) + elements.shift,
            o1 = o1,
            p1 = p1,
            middle = movedBy(center, rawAzimuth(center, vertex), radius),
            p2 = p2,
            o2 = o2,
            center = center,
            inAzimuth = inAz,
            outAzimuth = outAz,
        ),
    )
}
