package com.wordpress.swiateklukasz.gk2

import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationValue
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResidualKind
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResidualRow
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorGroup
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorType
import com.wordpress.swiateklukasz.gk2.feature.calc.describeResidual
import com.wordpress.swiateklukasz.gk2.feature.calc.describeValues
import com.wordpress.swiateklukasz.gk2.feature.calc.saveSummary
import com.wordpress.swiateklukasz.gk2.feature.calc.smallAngleToRadians
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvancedUiTest {

    @Test
    fun `błąd średni kąta w cc i sekundach na radiany`() {
        assertEquals(Angle.grad(0.001).radians, smallAngleToRadians(10.0, AngleUnit.GRAD), 1e-15)
        assertEquals(Angle.deg(10.0 / 3600).radians, smallAngleToRadians(10.0, AngleUnit.DEG), 1e-15)
        assertEquals(0.0001, smallAngleToRadians(0.0001, AngleUnit.RAD), 0.0)
    }

    @Test
    fun `poprawki - kąty w cc, długości w mm, współrzędne V_X V_Y`() {
        assertEquals("-24cc", describeResidual(ResidualRow("k", ResidualKind.ANGLE, Angle.grad(-0.0024).radians), AngleUnit.GRAD, 3))
        assertEquals("19.0 mm", describeResidual(ResidualRow("d", ResidualKind.LENGTH, 0.019), AngleUnit.GRAD, 3))
        assertEquals("V_X -0.198  V_Y -0.583", describeResidual(ResidualRow("10", ResidualKind.COORDINATES, -0.198, -0.583), AngleUnit.GRAD, 3))
    }

    @Test
    fun `wartości wyrównania i transformacji`() {
        val described = describeValues(
            mapOf(
                CalculationValue.UNIT_ERROR to 3.088,
                CalculationValue.UNIT_ERROR_LEVELING to 0.0026,
                CalculationValue.SCALE to 1.005631,
                CalculationValue.ROTATION to Angle.grad(88.80752).radians,
            ),
            AngleUnit.GRAD, 3,
        ).toMap()
        assertEquals("3.088 (względem założonych σ)", described["Błąd średni jednostkowy m₀"])
        assertEquals("2.6 mm/√km", described["Błąd średni m₀"])
        assertEquals("1.005631", described["Skala k"])
        assertEquals("88.8075g", described["Kąt obrotu α"])
    }

    @Test
    fun `komunikat po zapisie niwelacji`() {
        assertEquals(
            "Zapisano w historii. Zapisano H: x, brak w projekcie (H tylko w historii): y",
            saveSummary(0, 0, emptyList(), listOf("x"), listOf("y")),
        )
    }

    @Test
    fun `każda grupa kalkulatorów ma pozycje`() {
        CalculatorGroup.entries.forEach { g -> assertTrue(CalculatorType.entries.any { it.group == g }) }
    }
}
