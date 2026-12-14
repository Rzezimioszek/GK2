package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI

class AngleTest {

    @Test
    fun `pełny kąt to 400g, 360 stopni i 2π`() {
        assertEquals(400.0, Angle.FULL.grads, 1e-12)
        assertEquals(360.0, Angle.FULL.degrees, 1e-12)
        assertEquals(2 * PI, Angle.grad(400.0).radians, 1e-15)
    }

    @Test
    fun `konwersje między jednostkami`() {
        assertEquals(90.0, Angle.grad(100.0).degrees, 1e-12)
        assertEquals(50.0, Angle.deg(45.0).grads, 1e-12)
        assertEquals(PI / 2, Angle.of(100.0, AngleUnit.GRAD).valueIn(AngleUnit.RAD), 1e-15)
    }

    @Test
    fun `normalizacja sprowadza do przedziału 0-400g`() {
        assertEquals(50.0, Angle.grad(450.0).normalized().grads, 1e-9)
        assertEquals(350.0, Angle.grad(-50.0).normalized().grads, 1e-9)
        assertEquals(0.0, Angle.grad(400.0).normalized().grads, 1e-9)
        assertEquals(0.0, Angle.grad(-800.0).normalized().grads, 1e-9)
    }

    @Test
    fun `arytmetyka nie miesza jednostek`() {
        val sum = Angle.grad(100.0) + Angle.deg(90.0)
        assertEquals(200.0, sum.grads, 1e-12)
        assertEquals(50.0, (Angle.grad(100.0) / 2.0).grads, 1e-12)
    }

    @Test
    fun formatowanie() {
        assertEquals("123.4568", Angle.grad(123.45678).format(AngleUnit.GRAD, 4))
        assertEquals("90.00", Angle.grad(100.0).format(AngleUnit.DEG, 2))
    }
}
