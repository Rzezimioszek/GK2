package com.wordpress.swiateklukasz.gk2.core.data.demo

import com.wordpress.swiateklukasz.gk2.core.data.calc.AngularIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CircularCurveInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.HeightSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.InverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.IntermediateReading
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogStation
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingNetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingObservationData
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkObservationData
import com.wordpress.swiateklukasz.gk2.core.data.calc.ObservationType
import com.wordpress.swiateklukasz.gk2.core.data.calc.OpenTraverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.PolarInput
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.data.repository.CalculationRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.CalculationSaveResult
import com.wordpress.swiateklukasz.gk2.core.data.repository.ImportConflictPolicy
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.Side
import com.wordpress.swiateklukasz.gk2.core.geodesy.TraverseAngles
import com.wordpress.swiateklukasz.gk2.core.geodesy.angularIntersection
import com.wordpress.swiateklukasz.gk2.core.geodesy.horizontalAngle
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Projekt przykładowy do poznania aplikacji: okolice działki 844/34 w Ryczowie (PL-2000 strefa 7),
 * osnowa, granica działki z ULDK i po jednym obliczeniu każdego głównego rodzaju w historii.
 * Obserwacje wyliczone z „prawdziwych” współrzędnych z małym, powtarzalnym szumem pomiarowym.
 */
@Singleton
class DemoProjectSeeder @Inject constructor(
    private val projects: ProjectRepository,
    private val points: PointRepository,
    private val calculations: CalculationRepository,
) {
    /** Otwiera istniejący projekt przykładowy albo tworzy nowy. @return id projektu. */
    suspend fun openOrCreate(): Long {
        projects.observeProjects().first().firstOrNull { it.name == NAME }?.let { return it.id }
        return create()
    }

    suspend fun create(): Long {
        val id = projects.createProject(NAME, AngleUnit.GRAD, 3)
        projects.updateSettings(id, NAME, AngleUnit.GRAD, 3, CoordinateSystem.PL2000_7)
        val random = Random(844_34)
        fun noisyAngle(a: Angle) = Angle(a.radians + Angle.grad(random.nextDouble(-0.0004, 0.0004)).radians) // ±4cc
        fun noisyLength(d: Double) = d + random.nextDouble(-0.005, 0.005) // ±5 mm

        // Osnowa (punkty stałe) z wysokościami.
        val control = listOf(
            Triple("O1", Coordinates(5540900.000, 7395700.000), 231.204),
            Triple("O2", Coordinates(5540950.000, 7395950.000), 230.812),
            Triple("O3", Coordinates(5540700.000, 7396000.000), 229.957),
            Triple("O4", Coordinates(5540620.000, 7395760.000), 230.403),
        )
        val parcel = listOf( // granica działki 844/34 z ULDK (PL-2000/7)
            Coordinates(5540830.50, 7395821.42), Coordinates(5540837.72, 7395812.06), Coordinates(5540818.59, 7395798.12),
            Coordinates(5540814.00, 7395812.16), Coordinates(5540818.11, 7395812.43), Coordinates(5540821.53, 7395814.18),
        )
        points.savePoints(
            id,
            control.map { (n, c, h) -> PointDraft(n, c.x, c.y, h, "osnowa", isControl = true) } +
                parcel.mapIndexed { i, c ->
                    PointDraft("844/34-${i + 1}", c.x, c.y, code = "granica 121806_2.0004.844/34 (ULDK)", origin = PointOrigin.IMPORTED)
                },
            ImportConflictPolicy.SKIP,
        )
        val c = control.associate { (n, xy, _) -> n to PointSnapshot.of(n, xy) }
        val o1 = c.getValue("O1"); val o2 = c.getValue("O2"); val o3 = c.getValue("O3"); val o4 = c.getValue("O4")

        // „Prawdziwe” położenia punktów wyznaczanych.
        val t1 = Coordinates(5540880.000, 7396010.000)
        val t2 = Coordinates(5540790.000, 7396030.000)
        val s1 = Coordinates(5540850.000, 7395800.000)
        val s2 = Coordinates(5540805.000, 7395770.000)
        val w1 = Coordinates(5540760.000, 7395640.000)

        val inputs = mutableListOf<CalculationInput>()
        inputs += InverseInput(o1, o2)
        // Biegunowa z O1 z nawiązaniem na O2.
        inputs += PolarInput(o1, o2, listOf(s1 to "S1", s2 to "S2").map { (p, n) ->
            PolarInput.PolarTarget(n, noisyAngle(horizontalAngle(o2.coordinates, o1.coordinates, p).getOrThrow()).radians, noisyLength(o1.coordinates.distanceTo(p)))
        })
        // Wcięcie kątowe z bazy O4–O1 (strona wybrana tak, by trafić w W1).
        run {
            val alpha = horizontalAngle(w1, o4.coordinates, o1.coordinates).getOrThrow().let { if (it > Angle.HALF) Angle.FULL - it else it }
            val beta = horizontalAngle(o4.coordinates, o1.coordinates, w1).getOrThrow().let { if (it > Angle.HALF) Angle.FULL - it else it }
            val side = Side.entries.minBy { s ->
                angularIntersection(o4.coordinates, o1.coordinates, alpha, beta, s).getOrThrow().distanceTo(w1)
            }
            inputs += AngularIntersectionInput(o4, o1, noisyAngle(alpha).radians, noisyAngle(beta).radians, side, "W1")
        }
        // Ciąg O1 → O2 → T1 → T2 → O3 → O4 (kąty lewe).
        run {
            val route = listOf(o1.coordinates, o2.coordinates, t1, t2, o3.coordinates, o4.coordinates)
            val angles = (1 until route.lastIndex).map { i ->
                noisyAngle(horizontalAngle(route[i - 1], route[i], route[i + 1]).getOrThrow()).radians
            }
            val distances = (1 until route.lastIndex - 1).map { i -> noisyLength(route[i].distanceTo(route[i + 1])) }
            inputs += OpenTraverseInput(o1, o2, o3, o4, angles, distances, TraverseAngles.LEFT, listOf("T1", "T2"))
        }
        // Pole działki 844/34 — porównaj z 0,0256 ha w księdze wieczystej.
        inputs += AreaInput(parcel.mapIndexed { i, p -> PointSnapshot.of("844/34-${i + 1}", p) })
        // Łuk kołowy w wierzchołku O1 między kierunkami na O4 i O2.
        inputs += CircularCurveInput(o4, o1, o2, radius = 60.0, step = 10.0, prefix = "Ł")
        // Niwelacja: repery O1, O2, O3 (osnowa wysokościowa); wyznaczane T1, T2.
        inputs += LevelingNetworkInput(
            benchmarks = listOf(HeightSnapshot("O1", 231.204), HeightSnapshot("O2", 230.812), HeightSnapshot("O3", 229.957)),
            observations = listOf(
                LevelingObservationData("O1", "T1", -0.402, 0.32),
                LevelingObservationData("T1", "T2", -0.611, 0.09),
                LevelingObservationData("T2", "O3", -0.231, 0.09),
                LevelingObservationData("O2", "T1", -0.012, 0.08),
            ),
        )

        // Dziennik niwelacji O1 → S1 → O4 z dwoma pomiarami na stanowisku i punktem pośrednim S2.
        inputs += LevelingLogInput(
            start = HeightSnapshot("O1", 231.204),
            stations = listOf(
                LevelingLogStation("S1", 1.214, 1.587, 1.302, 1.676, listOf(IntermediateReading("S2", 1.731))),
                LevelingLogStation("O4", 1.105, 1.531, 1.187, 1.612),
            ),
            end = HeightSnapshot("O4", 230.403),
            lengthKm = 0.29, toleranceMmPerKm = 20.0, setupToleranceMm = 4.0,
        )

        inputs.forEach { input ->
            val r = calculations.run(id, input)
            check(r is CalculationSaveResult.Saved) { "Projekt przykładowy: „${input.title}” nie liczy się: $r" }
        }

        // Wyrównanie ścisłe: T1, T2 z przybliżeń z ciągu, długości i kąty do osnowy.
        val approx = points.getPoints(id).filter { it.name == "T1" || it.name == "T2" }.map { PointSnapshot.of(it.name, it.coordinates) }
        if (approx.size == 2) {
            val mm = 0.005
            val cc = Angle.grad(0.0010).radians
            val obs = listOf(
                NetworkObservationData(ObservationType.DISTANCE, "O2", "T1", value = noisyLength(o2.coordinates.distanceTo(t1)), sigma = mm),
                NetworkObservationData(ObservationType.DISTANCE, "T1", "T2", value = noisyLength(t1.distanceTo(t2)), sigma = mm),
                NetworkObservationData(ObservationType.DISTANCE, "T2", "O3", value = noisyLength(t2.distanceTo(o3.coordinates)), sigma = mm),
                NetworkObservationData(ObservationType.ANGLE, "O2", "O1", "T1", noisyAngle(horizontalAngle(o1.coordinates, o2.coordinates, t1).getOrThrow()).radians, cc),
                NetworkObservationData(ObservationType.ANGLE, "T1", "O2", "T2", noisyAngle(horizontalAngle(o2.coordinates, t1, t2).getOrThrow()).radians, cc),
                NetworkObservationData(ObservationType.ANGLE, "T2", "T1", "O3", noisyAngle(horizontalAngle(t1, t2, o3.coordinates).getOrThrow()).radians, cc),
                NetworkObservationData(ObservationType.ANGLE, "O3", "T2", "O4", noisyAngle(horizontalAngle(t2, o3.coordinates, o4.coordinates).getOrThrow()).radians, cc),
            )
            val r = calculations.run(id, NetworkInput(listOf(o1, o2, o3, o4), approx, obs), policy = ImportConflictPolicy.OVERWRITE)
            check(r is CalculationSaveResult.Saved) { "Projekt przykładowy: wyrównanie sieci nie liczy się: $r" }
        }
        return id
    }

    companion object {
        const val NAME = "Przykład – Ryczów (PL-2000)"
    }
}
