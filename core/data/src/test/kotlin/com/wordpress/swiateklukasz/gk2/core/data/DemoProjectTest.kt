package com.wordpress.swiateklukasz.gk2.core.data

import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationValue
import com.wordpress.swiateklukasz.gk2.core.data.demo.DemoProjectSeeder
import com.wordpress.swiateklukasz.gk2.core.data.repository.CalculationRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DemoProjectTest {
    private val t = TestDatabase()
    private val projects = ProjectRepository(t.db.projectDao(), t.clock)
    private val points = PointRepository(t.db, t.clock)
    private val calculations = CalculationRepository(t.db, points, t.clock)
    private val seeder = DemoProjectSeeder(projects, points, calculations)

    @After
    fun tearDown() = t.close()

    @Test
    fun `projekt przykładowy - punkty, każde obliczenie w historii i sprawdzalne`() = runTest {
        val id = seeder.openOrCreate()
        assertEquals(id, seeder.openOrCreate()) // drugi raz otwiera ten sam
        assertEquals(CoordinateSystem.PL2000_7, projects.getProject(id)!!.coordinateSystem)
        val names = points.getPoints(id).map { it.name }.toSet()
        listOf("O1", "O2", "O3", "O4", "S1", "S2", "W1", "T1", "T2", "844/34-1", "ŁPŁ", "ŁSŁ").forEach {
            assertTrue("brak $it w $names", it in names)
        }
        val history = calculations.observeHistory(id).first()
        assertEquals(8, history.size) // 7 obliczeń + wyrównanie sieci
        history.forEach { assertTrue("nie przelicza się: ${it.title}", calculations.verify(it.id)) }
        // Pole działki z ULDK — jak w księdze wieczystej (0,0256 ha).
        val area = history.first { it.output.values.containsKey(CalculationValue.AREA) }.output.values.getValue(CalculationValue.AREA)
        assertEquals(255.6, area, 0.1)
        // Ciąg trafił w „prawdziwe” T1 z dokładnością szumu, wysokości z niwelacji zapisane.
        val t1 = points.findByName(id, "T1")!!
        assertEquals(5540880.0, t1.x, 0.02)
        assertEquals(7396010.0, t1.y, 0.02)
        assertTrue(t1.h != null)
    }
}
