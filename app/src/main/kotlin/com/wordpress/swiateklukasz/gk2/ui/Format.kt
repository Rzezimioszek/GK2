package com.wordpress.swiateklukasz.gk2.ui

import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val polish: Locale = Locale.forLanguageTag("pl-PL")

/** Liczba z [decimals] miejscami po kropce (współrzędne jak w plikach wymiany). */
fun formatFixed(value: Double, decimals: Int): String {
    val text = String.format(Locale.US, "%.${decimals.coerceIn(0, 8)}f", value)
    // „-0.000” po zaokrągleniu wygląda jak błąd — pokazujemy „0.000”.
    return if (text.startsWith("-") && text.all { it == '-' || it == '0' || it == '.' }) text.drop(1) else text
}

fun formatDistance(value: Double, precision: Int) = "${formatFixed(value, precision)} m"

/** Pole w m² i ha. */
fun formatArea(value: Double, precision: Int) =
    "${formatFixed(value, (precision - 1).coerceAtLeast(0))} m² (${formatFixed(value / 10_000, 4)} ha)"

/** Kąt w jednostce projektu: grady z 4 miejscami (1cc), stopnie w zapisie ° ′ ″, radiany z 6 miejscami. */
fun formatAngle(angle: Angle, unit: AngleUnit): String = when (unit) {
    AngleUnit.GRAD -> "${formatFixed(angle.grads, 4)}g"
    AngleUnit.RAD -> "${formatFixed(angle.radians, 6)} rad"
    AngleUnit.DEG -> formatDms(angle.degrees)
}

/** 54.4486° → 54°26′55.0″ (sekundy z jednym miejscem, z poprawnym przeniesieniem 59.96″ → 1′). */
fun formatDms(degrees: Double): String {
    val sign = if (degrees < 0) "-" else ""
    val tenthsOfSecond = (abs(degrees) * 36_000).roundToLong()
    val d = tenthsOfSecond / 36_000
    val m = (tenthsOfSecond % 36_000) / 600
    val s = (tenthsOfSecond % 600) / 10.0
    return "$sign$d°${m.toString().padStart(2, '0')}′${formatFixed(s, 1).padStart(4, '0')}″"
}

/** Odchyłka/małe kąty: grady w cc, stopnie w sekundach. */
fun formatSmallAngle(angle: Angle, unit: AngleUnit): String = when (unit) {
    AngleUnit.GRAD -> "${formatFixed(angle.grads * 10_000, 0)}cc"
    AngleUnit.DEG -> "${formatFixed(angle.degrees * 3600, 1)}″"
    AngleUnit.RAD -> "${formatFixed(angle.radians, 6)} rad"
}

private val dateTime = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", polish)
private val dateOnly = DateTimeFormatter.ofPattern("d MMM yyyy", polish)

fun formatDateTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    dateTime.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

fun formatDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    dateOnly.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

val AngleUnit.displayName: String
    get() = when (this) {
        AngleUnit.GRAD -> "grady"
        AngleUnit.DEG -> "stopnie"
        AngleUnit.RAD -> "radiany"
    }

/** Liczba punktów po polsku: 1 punkt, 2 punkty, 5 punktów, 22 punkty. */
fun pointsCount(n: Int): String {
    val word = when {
        n == 1 -> "punkt"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "punkty"
        else -> "punktów"
    }
    return "$n $word"
}
