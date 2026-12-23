package com.wordpress.swiateklukasz.gk2.core.geodesy

import java.util.PriorityQueue
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Punkt na pewno leżący wewnątrz wielokąta, możliwie najdalej od granicy (algorytm „polylabel”:
 * podział na kwadraty z odrzucaniem tych, które nie mogą dać lepszego wyniku).
 * Środek ciężkości działki w kształcie L lub z otworem może wypaść poza nią — ten punkt nie.
 *
 * @param rings pierścienie: pierwszy zewnętrzny, kolejne to otwory; bez powtórzonego punktu końcowego.
 * @return null, gdy wielokąt jest zdegenerowany (mniej niż 3 punkty, zerowe pole).
 */
fun interiorPoint(rings: List<List<Coordinates>>): Coordinates? {
    val outer = rings.firstOrNull()?.takeIf { it.size >= 3 } ?: return null
    val origin = outer.first()
    val local = rings.filter { it.size >= 3 }.map { ring -> ring.map { it - origin } }
    val minX = local[0].minOf { it.x }
    val maxX = local[0].maxOf { it.x }
    val minY = local[0].minOf { it.y }
    val maxY = local[0].maxOf { it.y }
    val size = min(maxX - minX, maxY - minY)
    if (size <= 0.0) return null
    val tolerance = max(maxX - minX, maxY - minY) / 200

    class Cell(val x: Double, val y: Double, val half: Double) {
        val distance = signedDistance(x, y, local)
        val potential = distance + half * sqrt(2.0)
    }

    val queue = PriorityQueue<Cell>(compareByDescending { it.potential })
    // Długie, wąskie działki: ogranicz liczbę kwadratów startowych.
    val step = max(size, max(maxX - minX, maxY - minY) / 64)
    var x = minX
    while (x < maxX) {
        var y = minY
        while (y < maxY) {
            queue += Cell(x + step / 2, y + step / 2, step / 2)
            y += step
        }
        x += step
    }
    var best = Cell((minX + maxX) / 2, (minY + maxY) / 2, 0.0)
    var guard = 0
    while (queue.isNotEmpty() && guard++ < 5_000) {
        val cell = queue.poll() ?: break
        if (cell.distance > best.distance) best = cell
        // Dopóki nie ma punktu wewnątrz, szukamy dalej bez względu na tolerancję.
        if (best.distance > 0 && cell.potential - best.distance <= tolerance) break
        val h = cell.half / 2
        queue += Cell(cell.x - h, cell.y - h, h)
        queue += Cell(cell.x + h, cell.y - h, h)
        queue += Cell(cell.x - h, cell.y + h, h)
        queue += Cell(cell.x + h, cell.y + h, h)
    }
    return if (best.distance > 0) Coordinates(best.x + origin.x, best.y + origin.y) else null
}

/** Odległość do najbliższej granicy: dodatnia wewnątrz (poza otworami), ujemna na zewnątrz. */
private fun signedDistance(x: Double, y: Double, rings: List<List<Coordinates>>): Double {
    var inside = false
    var best = Double.MAX_VALUE
    for (ring in rings) {
        var j = ring.lastIndex
        for (i in ring.indices) {
            val a = ring[i]
            val b = ring[j]
            if ((a.y > y) != (b.y > y) && x < (b.x - a.x) * (y - a.y) / (b.y - a.y) + a.x) inside = !inside
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = dx * dx + dy * dy
            val t = if (len == 0.0) 0.0 else (((x - a.x) * dx + (y - a.y) * dy) / len).coerceIn(0.0, 1.0)
            best = min(best, hypot(x - a.x - t * dx, y - a.y - t * dy))
            j = i
        }
    }
    return if (inside) best else -best
}
