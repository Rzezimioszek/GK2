package com.wordpress.swiateklukasz.gk2.core.data

import com.wordpress.swiateklukasz.gk2.core.data.calc.AngularIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LinearIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.io.ParseIssueReason
import com.wordpress.swiateklukasz.gk2.core.data.io.PointExportFormat
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointError
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.data.model.PointResult
import com.wordpress.swiateklukasz.gk2.core.data.repository.CalculationRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.CalculationSaveResult
import com.wordpress.swiateklukasz.gk2.core.data.repository.ImportConflictPolicy
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyError
import com.wordpress.swiateklukasz.gk2.core.geodesy.Side
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RepositoryTest {

    private lateinit var t: TestDatabase
    private lateinit var projects: ProjectRepository
    private lateinit var points: PointRepository
    private lateinit var calculations: CalculationRepository
    private var projectId = 0L

    @Before
    fun setUp() = runTest {
        t = TestDatabase()
        projects = ProjectRepository(t.db.projectDao(), t.clock)
        points = PointRepository(t.db, t.clock)
        calculations = CalculationRepository(t.db, points, t.clock)
        projectId = projects.createProject("Działka 844/34")
    }

    @After
    fun tearDown() = t.close()

    private suspend fun add(name: String, x: Double, y: Double) =
        (points.addPoint(projectId, PointDraft(name, x, y)) as PointResult.Saved).id

    @Test
    fun `dodanie punktu, nazwa przycinana, porządek naturalny`() = runTest {
        add("P10", 1.0, 1.0)
        add(" P2 ", 2.0, 2.0)
        add("P1", 3.0, 3.0)
        assertEquals(listOf("P1", "P2", "P10"), points.observePoints(projectId).first().map { it.name })
        assertEquals(PointOrigin.MANUAL, points.findByName(projectId, "P2")!!.origin)
    }

    @Test
    fun `walidacja - duplikat, pusta i niepoprawna nazwa, zła współrzędna, brak projektu`() = runTest {
        add("1", 0.0, 0.0)
        fun rejected(e: PointError) = PointResult.Rejected(e)
        assertEquals(rejected(PointError.DUPLICATE_NAME), points.addPoint(projectId, PointDraft("1", 5.0, 5.0)))
        assertEquals(rejected(PointError.EMPTY_NAME), points.addPoint(projectId, PointDraft("  ", 5.0, 5.0)))
        assertEquals(rejected(PointError.INVALID_NAME), points.addPoint(projectId, PointDraft("P 1", 5.0, 5.0)))
        assertEquals(rejected(PointError.INVALID_NAME), points.addPoint(projectId, PointDraft("P;1", 5.0, 5.0)))
        assertEquals(rejected(PointError.INVALID_COORDINATE), points.addPoint(projectId, PointDraft("2", Double.NaN, 5.0)))
        assertEquals(rejected(PointError.NOT_FOUND), points.addPoint(999, PointDraft("2", 1.0, 5.0)))
        assertEquals(1, points.getPoints(projectId).size)
    }

    @Test
    fun `ta sama nazwa w innym projekcie jest dozwolona`() = runTest {
        add("1", 0.0, 0.0)
        val other = projects.createProject("Inny")
        assertTrue(points.addPoint(other, PointDraft("1", 9.0, 9.0)) is PointResult.Saved)
    }

    @Test
    fun `edycja punktu - zmiana nazwy na zajętą odrzucona, na własną dozwolona`() = runTest {
        val id1 = add("1", 0.0, 0.0)
        add("2", 0.0, 0.0)
        assertEquals(PointResult.Rejected(PointError.DUPLICATE_NAME), points.updatePoint(id1, PointDraft("2", 1.0, 1.0)))
        t.time = 5_000
        assertEquals(PointResult.Saved(id1), points.updatePoint(id1, PointDraft("1", 1.0, 1.5, h = 3.0)))
        val updated = points.getPoint(id1)!!
        assertEquals(1.5, updated.y, 0.0)
        assertEquals(3.0, updated.h!!, 0.0)
        assertEquals(1_000L, updated.createdAt)
        assertEquals(5_000L, updated.updatedAt)
        assertEquals(PointResult.Rejected(PointError.NOT_FOUND), points.updatePoint(999, PointDraft("9", 1.0, 1.0)))
    }

    @Test
    fun `zmiany punktów podbijają projekt na górę listy`() = runTest {
        val older = projectId
        t.time = 2_000
        val newer = projects.createProject("Nowszy")
        assertEquals(listOf(newer, older), projects.observeProjects().first().map { it.id })
        t.time = 3_000
        add("1", 0.0, 0.0)
        assertEquals(listOf(older, newer), projects.observeProjects().first().map { it.id })
    }

    @Test
    fun `usunięcie projektu usuwa jego punkty i historię (kaskada)`() = runTest {
        add("A", 0.0, 0.0)
        add("B", 5.0, 0.0)
        calculations.run(
            projectId,
            LinearIntersectionInput(PointSnapshot("A", 0.0, 0.0), PointSnapshot("B", 5.0, 0.0), 3.0, 4.0, Side.RIGHT, "P"),
        )
        projects.deleteProject(projectId)
        assertTrue(points.getPoints(projectId).isEmpty())
        assertTrue(calculations.observeHistory(projectId).first().isEmpty())
    }

    @Test
    fun `ustawienia projektu`() = runTest {
        assertTrue(projects.updateSettings(projectId, " Nowa nazwa ", AngleUnit.DEG, 9))
        val p = projects.getProject(projectId)!!
        assertEquals("Nowa nazwa", p.name)
        assertEquals(AngleUnit.DEG, p.angleUnit)
        assertEquals(6, p.precision) // przycięte do 0–6
        assertFalse(projects.updateSettings(999, "x", AngleUnit.GRAD, 3))
        assertNull(p.coordinateSystem) // domyślnie układ lokalny

        projects.updateSettings(projectId, "Nowa nazwa", AngleUnit.DEG, 3, CoordinateSystem.PL2000_7)
        assertEquals(CoordinateSystem.PL2000_7, projects.getProject(projectId)!!.coordinateSystem)
        // Bez podania układu zostaje dotychczasowy.
        projects.updateSettings(projectId, "Inna", AngleUnit.GRAD, 2)
        assertEquals(CoordinateSystem.PL2000_7, projects.getProject(projectId)!!.coordinateSystem)
        projects.updateSettings(projectId, "Inna", AngleUnit.GRAD, 2, coordinateSystem = null)
        assertNull(projects.getProject(projectId)!!.coordinateSystem)
    }

    @Test
    fun `import - polityka pomijania i nadpisywania, raport z błędami`() = runTest {
        add("1", 0.0, 0.0)
        val file = "nr X Y H\n1 10 20 30\n2 11 21\n3 bad 22\n"
        val skip = points.importText(projectId, file)
        assertEquals(1, skip.added)
        assertEquals(0, skip.updated)
        assertEquals(listOf("1"), skip.skipped)
        assertEquals(listOf(4 to ParseIssueReason.INVALID_NUMBER), skip.issues.map { it.lineNumber to it.reason })
        assertEquals(0.0, points.findByName(projectId, "1")!!.x, 0.0)

        val overwrite = points.importText(projectId, file, policy = ImportConflictPolicy.OVERWRITE)
        assertEquals(0, overwrite.added)
        assertEquals(2, overwrite.updated)
        val p1 = points.findByName(projectId, "1")!!
        assertEquals(10.0, p1.x, 0.0)
        assertEquals(30.0, p1.h!!, 0.0)
        assertEquals(PointOrigin.IMPORTED, p1.origin)
    }

    @Test
    fun `eksport projektu i ponowny import do nowego projektu daje te same punkty`() = runTest {
        points.addPoint(projectId, PointDraft("P10", 5812345.6789, 7512345.1234, 210.4567, "słup"))
        points.addPoint(projectId, PointDraft("P2", 5812350.0, 7512350.0))
        val txt = points.export(projectId, PointExportFormat.TXT, decimals = 4)
        assertEquals("P2 5812350.0000 7512350.0000\nP10 5812345.6789 7512345.1234 210.4567 słup\n", txt)
        val copy = projects.createProject("Kopia")
        val report = points.importText(copy, txt)
        assertEquals(2, report.added)
        val original = points.getPoints(projectId).map { listOf(it.name, it.x, it.y, it.h, it.code) }
        assertEquals(original, points.getPoints(copy).map { listOf(it.name, it.x, it.y, it.h, it.code) })
    }

    @Test
    fun `obliczenie - zapis w historii, nowe punkty w projekcie, weryfikacja przez ponowne przeliczenie`() = runTest {
        val input = AngularIntersectionInput(
            PointSnapshot("A", 0.0, 0.0), PointSnapshot("B", 100.0, 0.0),
            Angle.grad(50.0).radians, Angle.grad(50.0).radians, Side.RIGHT, "P",
        )
        val saved = calculations.run(projectId, input) as CalculationSaveResult.Saved
        assertEquals(1, saved.report.added)
        val p = points.findByName(projectId, "P")!!
        assertEquals(50.0, p.x, 1e-9)
        assertEquals(50.0, p.y, 1e-9)
        assertEquals(PointOrigin.CALCULATED, p.origin)

        val history = calculations.observeHistory(projectId).first()
        assertEquals(listOf("Wcięcie kątowe: P"), history.map { it.title })
        assertEquals(input, history.single().input)
        assertTrue(calculations.verify(saved.calculationId))

        // Zapis jest samowystarczalny: usunięcie punktu nie psuje historii.
        points.deletePoint(p.id)
        assertTrue(calculations.verify(saved.calculationId))
    }

    @Test
    fun `niwelacja - wyrównane wysokości zapisane jako H istniejących punktów, brakujące zgłoszone`() = runTest {
        add("x", 10.0, 10.0)
        val saved = calculations.run(projectId, AdvancedInputsTest().leveling) as CalculationSaveResult.Saved
        assertEquals(listOf("x"), saved.heightsUpdated)
        assertEquals(listOf("y"), saved.heightsMissing)
        val x = points.findByName(projectId, "x")!!
        assertEquals(104.555, x.h!!, 0.0005)
        assertEquals(10.0, x.x, 0.0) // współrzędne płaskie bez zmian
        assertTrue(calculations.verify(saved.calculationId))
    }

    @Test
    fun `nadpisanie wynikiem obliczenia zachowuje H, kod i oznaczenie osnowy`() = runTest {
        points.addPoint(projectId, PointDraft("T1", 1.0, 1.0, h = 230.5, code = "pal", isControl = true))
        points.savePoints(projectId, listOf(PointDraft("T1", 2.0, 3.0, origin = PointOrigin.CALCULATED)), ImportConflictPolicy.OVERWRITE)
        val t1 = points.findByName(projectId, "T1")!!
        assertEquals(2.0, t1.x, 0.0)
        assertEquals(230.5, t1.h!!, 0.0)
        assertEquals("pal", t1.code)
        assertTrue(t1.isControl)
    }

    @Test
    fun `nieudane obliczenie niczego nie zapisuje`() = runTest {
        val result = calculations.run(
            projectId,
            LinearIntersectionInput(PointSnapshot("A", 0.0, 0.0), PointSnapshot("B", 100.0, 0.0), 1.0, 1.0, Side.RIGHT, "P"),
        )
        assertEquals(CalculationSaveResult.Failed(GeodesyError.NO_INTERSECTION), result)
        assertTrue(calculations.observeHistory(projectId).first().isEmpty())
        assertNull(points.findByName(projectId, "P"))
    }

    @Test
    fun `wynik obliczenia z nazwą zajętą - pominięty zgodnie z polityką, historia zapisana`() = runTest {
        add("P", 1.0, 1.0)
        val saved = calculations.run(
            projectId,
            LinearIntersectionInput(PointSnapshot("A", 0.0, 0.0), PointSnapshot("B", 5.0, 0.0), 3.0, 4.0, Side.RIGHT, "P"),
        ) as CalculationSaveResult.Saved
        assertEquals(listOf("P"), saved.report.skipped)
        assertEquals(1.0, points.findByName(projectId, "P")!!.x, 0.0)
        assertEquals(1, calculations.observeHistory(projectId).first().size)
    }
}
