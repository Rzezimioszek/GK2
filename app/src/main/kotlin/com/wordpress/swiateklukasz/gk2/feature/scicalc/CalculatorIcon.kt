package com.wordpress.swiateklukasz.gk2.feature.scicalc

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Ikona kalkulatora (obudowa, wyświetlacz, 3×3 klawisze) — brak jej w podstawowym zestawie Material. */
val CalculatorIcon: ImageVector by lazy {
    ImageVector.Builder("Calculator", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
            // Obudowa z wycięciem wnętrza.
            moveTo(7f, 2f); lineTo(17f, 2f)
            arcTo(2f, 2f, 0f, false, true, 19f, 4f); lineTo(19f, 20f)
            arcTo(2f, 2f, 0f, false, true, 17f, 22f); lineTo(7f, 22f)
            arcTo(2f, 2f, 0f, false, true, 5f, 20f); lineTo(5f, 4f)
            arcTo(2f, 2f, 0f, false, true, 7f, 2f); close()
            moveTo(7f, 4f); lineTo(7f, 20f); lineTo(17f, 20f); lineTo(17f, 4f); close()
        }
        path(fill = SolidColor(Color.Black)) {
            // Wyświetlacz.
            moveTo(8.5f, 5.5f); lineTo(15.5f, 5.5f); lineTo(15.5f, 9f); lineTo(8.5f, 9f); close()
            // Klawisze 3×3.
            for (r in 0..2) for (c in 0..2) {
                val x = 8.5f + c * 2.6f
                val y = 10.8f + r * 2.9f
                moveTo(x, y); lineTo(x + 1.8f, y); lineTo(x + 1.8f, y + 1.8f); lineTo(x, y + 1.8f); close()
            }
        }
    }.build()
}
