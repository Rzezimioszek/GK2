package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.cos
import kotlin.math.sin

/**
 * @property point wyznaczone stanowisko.
 * @property dangerCircleMargin jak daleko (kątowo) układ jest od koła niebezpiecznego.
 * Im bliżej zera, tym słabiej wyznaczony punkt — UI powinno ostrzec np. poniżej kilku gradów.
 */
data class Resection(val point: Coordinates, val dangerCircleMargin: Angle)

/** Poniżej tego marginesu zadanie uznajemy za nieoznaczone. */
private val DANGER_CIRCLE_TOLERANCE = Angle(1e-7)

/**
 * Wcięcie wstecz (zadanie Snelliusa–Pothenota).
 *
 * Na stanowisku P zmierzono kąty w prawo:
 * - [alpha] od kierunku na [left] do kierunku na [middle],
 * - [beta] od kierunku na [middle] do kierunku na [right].
 *
 * Metoda: inwersja względem punktu środkowego zamienia oba okręgi (L, M, P) i (M, R, P)
 * w proste, więc P wynika z układu dwóch równań liniowych. W odróżnieniu od wzorów Tienstry
 * nie ma osobliwości dla kątów 0/200g ani dla stanowiska wewnątrz trójkąta.
 */
fun resection(
    left: Coordinates,
    middle: Coordinates,
    right: Coordinates,
    alpha: Angle,
    beta: Angle,
): GeodesyResult<Resection> {
    if (left.distanceTo(middle) < COINCIDENCE_TOLERANCE_M ||
        middle.distanceTo(right) < COINCIDENCE_TOLERANCE_M ||
        left.distanceTo(right) < COINCIDENCE_TOLERANCE_M
    ) return failure(GeodesyError.COINCIDENT_POINTS)

    // Kąt w M od kierunku na L do kierunku na R. Współliniowość L, M, R ⇒ 0 lub 200g.
    val angleAtMiddle = rawAzimuth(middle, right) - rawAzimuth(middle, left)
    if (angleAtMiddle.distanceToMultipleOf(Angle.HALF) < DANGER_CIRCLE_TOLERANCE) {
        return failure(GeodesyError.COLLINEAR_POINTS)
    }

    // P leży na okręgu przez L, M, R ⇔ kąt skierowany LPR ≡ LMR (mod 200g).
    val margin = (alpha + beta - angleAtMiddle).distanceToMultipleOf(Angle.HALF)
    if (margin < DANGER_CIRCLE_TOLERANCE) return failure(GeodesyError.DANGER_CIRCLE)

    // Liczby zespolone z = x + i·y (oś rzeczywista = Północ): azymut to argument,
    // a obrót w prawo o kąt φ to mnożenie przez e^{iφ}. Przesuwamy początek do M.
    val lx = left.x - middle.x
    val ly = left.y - middle.y
    val rx = right.x - middle.x
    val ry = right.y - middle.y
    val ca = cos(alpha.radians)
    val sa = sin(alpha.radians)
    val cb = cos(beta.radians)
    val sb = sin(beta.radians)

    // Dla u = 1/(P−M) = a + i·b warunki kątowe są liniowe:
    //   Im[(1 − l·u)·e^{iα}] = 0   oraz   Im[(1 − r·u)·e^{−iβ}] = 0
    val re1 = lx * ca - ly * sa
    val im1 = lx * sa + ly * ca
    val re2 = rx * cb + ry * sb
    val im2 = -rx * sb + ry * cb
    val det = im1 * re2 - re1 * im2
    if (det == 0.0) return failure(GeodesyError.DANGER_CIRCLE)

    val ua = (sa * re2 + re1 * sb) / det
    val ub = (-im1 * sb - im2 * sa) / det
    val norm = ua * ua + ub * ub
    if (norm == 0.0) return failure(GeodesyError.DANGER_CIRCLE)

    // P − M = 1/u = conj(u) / |u|²
    val point = Coordinates(x = middle.x + ua / norm, y = middle.y - ub / norm)
    return success(Resection(point, margin))
}
