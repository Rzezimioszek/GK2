package com.wordpress.swiateklukasz.gk2.core.data.repository

import androidx.room.withTransaction
import com.wordpress.swiateklukasz.gk2.core.data.Clock
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationJson
import com.wordpress.swiateklukasz.gk2.core.data.local.CalculationEntity
import com.wordpress.swiateklukasz.gk2.core.data.local.GK2Database
import com.wordpress.swiateklukasz.gk2.core.data.model.Calculation
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyError
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

sealed interface CalculationSaveResult {
    /**
     * @property heightsUpdated punkty, którym zapisano wyrównaną wysokość.
     * @property heightsMissing nazwy z wynikiem wysokości, których nie ma w projekcie.
     */
    data class Saved(
        val calculationId: Long,
        val report: ImportReport,
        val heightsUpdated: List<String> = emptyList(),
        val heightsMissing: List<String> = emptyList(),
    ) : CalculationSaveResult
    data class Failed(val error: GeodesyError) : CalculationSaveResult
}

@Singleton
class CalculationRepository @Inject constructor(
    private val db: GK2Database,
    private val points: PointRepository,
    private val clock: Clock,
) {
    private val dao = db.calculationDao()

    fun observeHistory(projectId: Long): Flow<List<Calculation>> =
        dao.observeByProject(projectId).map { list -> list.mapNotNull { it.toModel() } }

    suspend fun getCalculation(id: Long): Calculation? = dao.getById(id)?.toModel()

    /**
     * Liczy obliczenie, zapisuje je w historii i (opcjonalnie) dodaje wyznaczone punkty do projektu
     * — w jednej transakcji: albo zapis i punkty, albo nic.
     */
    suspend fun run(
        projectId: Long,
        input: CalculationInput,
        savePoints: Boolean = true,
        policy: ImportConflictPolicy = ImportConflictPolicy.SKIP,
    ): CalculationSaveResult {
        val output = when (val r = input.compute()) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return CalculationSaveResult.Failed(r.error)
        }
        return db.withTransaction {
            val report = if (savePoints && output.points.isNotEmpty()) {
                points.savePoints(
                    projectId,
                    output.points.map { PointDraft(it.name, it.x, it.y, origin = PointOrigin.CALCULATED) },
                    policy,
                )
            } else {
                ImportReport(0, 0, emptyList(), emptyList())
            }
            val id = dao.insert(
                CalculationEntity(
                    projectId = projectId,
                    type = CalculationJson.typeOf(input),
                    title = input.title,
                    inputJson = CalculationJson.encodeInput(input),
                    outputJson = CalculationJson.encodeOutput(output),
                    formatVersion = CalculationJson.FORMAT_VERSION,
                    createdAt = clock.now(),
                ),
            )
            val (updated, missing) = if (savePoints && output.heights.isNotEmpty()) {
                points.updateHeights(projectId, output.heights)
            } else {
                emptyList<String>() to emptyList()
            }
            CalculationSaveResult.Saved(id, report, updated, missing)
        }
    }

    /**
     * Sprawdza zapis: liczy ponownie z zapisanego wejścia i porównuje z zapisanym wynikiem.
     * @return true, gdy wyniki są zgodne (do 1e-9 względnie).
     */
    suspend fun verify(id: Long): Boolean {
        val calculation = getCalculation(id) ?: return false
        val again = (calculation.input.compute() as? GeodesyResult.Success)?.value ?: return false
        val stored = calculation.output
        if (again.points.map { it.name } != stored.points.map { it.name }) return false
        if (again.values.keys != stored.values.keys) return false
        val pointsEqual = again.points.zip(stored.points).all { (a, b) -> close(a.x, b.x) && close(a.y, b.y) }
        val valuesEqual = again.values.all { (k, v) -> close(v, stored.values.getValue(k)) }
        val heightsEqual = again.heights.keys == stored.heights.keys &&
            again.heights.all { (k, v) -> close(v, stored.heights.getValue(k)) }
        return pointsEqual && valuesEqual && heightsEqual
    }

    suspend fun delete(id: Long): Boolean = dao.delete(id) > 0

    private fun close(a: Double, b: Double) = abs(a - b) <= 1e-9 * maxOf(1.0, abs(a), abs(b))

    /** Zapisy, których nie da się odczytać (np. z nowszej wersji), pomijamy zamiast wywracać listę. */
    private fun CalculationEntity.toModel(): Calculation? = runCatching {
        Calculation(
            id = id,
            projectId = projectId,
            title = title,
            input = CalculationJson.decodeInput(inputJson, formatVersion),
            output = CalculationJson.decodeOutput(outputJson),
            createdAt = createdAt,
        )
    }.getOrNull()
}
