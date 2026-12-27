package com.wordpress.swiateklukasz.gk2.core.data.repository

import androidx.room.withTransaction
import com.wordpress.swiateklukasz.gk2.core.data.Clock
import com.wordpress.swiateklukasz.gk2.core.data.io.ColumnOrder
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfContour
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfExporter
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfOptions
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfPoint
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfPolygon
import com.wordpress.swiateklukasz.gk2.core.data.io.ExportPoint
import com.wordpress.swiateklukasz.gk2.core.data.io.GeoJsonExporter
import com.wordpress.swiateklukasz.gk2.core.data.io.ParseIssue
import com.wordpress.swiateklukasz.gk2.core.data.io.PointExportFormat
import com.wordpress.swiateklukasz.gk2.core.data.io.PointTextExporter
import com.wordpress.swiateklukasz.gk2.core.data.io.PointTextParser
import com.wordpress.swiateklukasz.gk2.core.data.local.GK2Database
import com.wordpress.swiateklukasz.gk2.core.data.local.PointEntity
import com.wordpress.swiateklukasz.gk2.core.data.local.toModel
import com.wordpress.swiateklukasz.gk2.core.data.model.NaturalOrder
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointError
import com.wordpress.swiateklukasz.gk2.core.data.model.PointResult
import com.wordpress.swiateklukasz.gk2.core.data.model.validate
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Co zrobić, gdy importowany punkt ma nazwę już istniejącą w projekcie. */
enum class ImportConflictPolicy { SKIP, OVERWRITE }

/**
 * Raport importu.
 * @property skipped nazwy pominięte przez konflikt z istniejącymi punktami.
 * @property issues linie pliku, których nie dało się odczytać.
 */
data class ImportReport(
    val added: Int,
    val updated: Int,
    val skipped: List<String>,
    val issues: List<ParseIssue>,
)

@Singleton
class PointRepository @Inject constructor(
    private val db: GK2Database,
    private val clock: Clock,
) {
    private val pointDao = db.pointDao()
    private val projectDao = db.projectDao()

    /** Punkty projektu w porządku naturalnym numerów (P2 przed P10). */
    fun observePoints(projectId: Long): Flow<List<Point>> =
        pointDao.observeByProject(projectId).map { list -> list.map { it.toModel() }.sortedWith(byName) }

    suspend fun getPoints(projectId: Long): List<Point> =
        pointDao.getByProject(projectId).map { it.toModel() }.sortedWith(byName)

    suspend fun getPoint(id: Long): Point? = pointDao.getById(id)?.toModel()

    suspend fun findByName(projectId: Long, name: String): Point? = pointDao.getByName(projectId, name.trim())?.toModel()

    suspend fun addPoint(projectId: Long, draft: PointDraft): PointResult {
        val clean = draft.cleaned()
        clean.validate()?.let { return PointResult.Rejected(it) }
        return db.withTransaction {
            if (projectDao.getById(projectId) == null) return@withTransaction PointResult.Rejected(PointError.NOT_FOUND)
            if (pointDao.getByName(projectId, clean.name) != null) {
                return@withTransaction PointResult.Rejected(PointError.DUPLICATE_NAME)
            }
            val now = clock.now()
            val id = pointDao.insert(clean.toEntity(projectId, now))
            projectDao.touch(projectId, now)
            PointResult.Saved(id)
        }
    }

    suspend fun updatePoint(id: Long, draft: PointDraft): PointResult {
        val clean = draft.cleaned()
        clean.validate()?.let { return PointResult.Rejected(it) }
        return db.withTransaction {
            val existing = pointDao.getById(id) ?: return@withTransaction PointResult.Rejected(PointError.NOT_FOUND)
            val sameName = pointDao.getByName(existing.projectId, clean.name)
            if (sameName != null && sameName.id != id) return@withTransaction PointResult.Rejected(PointError.DUPLICATE_NAME)
            val now = clock.now()
            pointDao.update(clean.toEntity(existing.projectId, existing.createdAt).copy(id = id, updatedAt = now))
            projectDao.touch(existing.projectId, now)
            PointResult.Saved(id)
        }
    }

    suspend fun deletePoint(id: Long): Boolean = db.withTransaction {
        val existing = pointDao.getById(id) ?: return@withTransaction false
        pointDao.delete(id)
        projectDao.touch(existing.projectId, clock.now())
        true
    }

    /**
     * Zapis wielu punktów naraz (import, wyniki obliczeń) — wszystko albo nic.
     * Punkty z błędną nazwą/współrzędnymi należy odfiltrować wcześniej ([PointDraft.validate]).
     */
    suspend fun savePoints(projectId: Long, drafts: List<PointDraft>, policy: ImportConflictPolicy): ImportReport =
        db.withTransaction {
            require(projectDao.getById(projectId) != null) { "Brak projektu $projectId" }
            val now = clock.now()
            var added = 0
            var updated = 0
            val skipped = ArrayList<String>()
            drafts.map { it.cleaned() }.forEach { draft ->
                require(draft.validate() == null) { "Niepoprawny punkt ${draft.name}" }
                val existing = pointDao.getByName(projectId, draft.name)
                when {
                    existing == null -> {
                        pointDao.insert(draft.toEntity(projectId, now))
                        added++
                    }
                    policy == ImportConflictPolicy.OVERWRITE -> {
                        // Nadpisujemy tylko to, co źródło podaje: wynik obliczenia nie ma H ani kodu,
                        // plik może ich nie mieć — wtedy zostają dotychczasowe.
                        val merged = draft.copy(
                            h = draft.h ?: existing.h,
                            code = draft.code ?: existing.code,
                            isControl = draft.isControl || existing.isControl,
                        )
                        pointDao.update(merged.toEntity(projectId, existing.createdAt).copy(id = existing.id, updatedAt = now))
                        updated++
                    }
                    else -> skipped += draft.name
                }
            }
            if (added + updated > 0) projectDao.touch(projectId, now)
            ImportReport(added, updated, skipped, emptyList())
        }

    /**
     * Zapisuje wysokości H istniejących punktów (np. z wyrównania niwelacji).
     * @return nazwy zaktualizowane i nazwy, których nie ma w projekcie.
     */
    suspend fun updateHeights(projectId: Long, heights: Map<String, Double>): Pair<List<String>, List<String>> =
        db.withTransaction {
            val now = clock.now()
            val updated = ArrayList<String>()
            val missing = ArrayList<String>()
            heights.forEach { (name, h) ->
                val existing = pointDao.getByName(projectId, name)
                if (existing == null || !h.isFinite()) {
                    missing += name
                } else {
                    pointDao.update(existing.copy(h = h, updatedAt = now))
                    updated += name
                }
            }
            if (updated.isNotEmpty()) projectDao.touch(projectId, now)
            updated to missing
        }

    /** Import pliku „nr X Y H kod” (TXT/CSV). Linie z błędami są pomijane i opisane w raporcie. */
    suspend fun importText(
        projectId: Long,
        text: String,
        order: ColumnOrder = ColumnOrder.NUMBER_X_Y_H,
        policy: ImportConflictPolicy = ImportConflictPolicy.SKIP,
    ): ImportReport {
        val parsed = PointTextParser.parse(text, order)
        return savePoints(projectId, parsed.points, policy).copy(issues = parsed.issues)
    }

    /** Eksport punktów projektu (wszystkich albo wskazanych [ids]) z dokładnością projektu. */
    suspend fun export(
        projectId: Long,
        format: PointExportFormat,
        decimals: Int,
        ids: Set<Long>? = null,
        coordinateSystem: CoordinateSystem? = null,
    ): String {
        val selected = getPoints(projectId).filter { ids == null || it.id in ids }
        val points = selected.map { it.toExport() }
        return when (format) {
            PointExportFormat.TXT -> PointTextExporter.txt(points, decimals)
            PointExportFormat.CSV -> PointTextExporter.csv(points, decimals)
            PointExportFormat.GEOJSON -> GeoJsonExporter.export(points, decimals, coordinateSystem)
            PointExportFormat.DXF -> DxfExporter.export(selected.map { DxfPoint(it.toExport(), it.isControl) }, decimals = decimals)
        }
    }

    /** Rysunek DXF ze wszystkimi punktami projektu oraz wielobokami i warstwicami z obliczeń. */
    suspend fun exportDxf(
        projectId: Long,
        decimals: Int,
        options: DxfOptions,
        polygons: List<DxfPolygon> = emptyList(),
        contours: List<DxfContour> = emptyList(),
    ): String = DxfExporter.export(
        getPoints(projectId).map { DxfPoint(it.toExport(), it.isControl) }, polygons, contours, decimals, options,
    )

    fun observeCount(projectId: Long): Flow<Int> = pointDao.observeCount(projectId)

    private companion object {
        val byName = compareBy<Point, String>(NaturalOrder) { it.name }

        fun Point.toExport() = ExportPoint(name, x, y, h, code)

        fun PointDraft.cleaned() = copy(name = name.trim(), code = code?.trim()?.ifEmpty { null })

        fun PointDraft.toEntity(projectId: Long, createdAt: Long) = PointEntity(
            projectId = projectId,
            name = name,
            x = x,
            y = y,
            h = h,
            code = code,
            isControl = isControl,
            origin = origin.name,
            createdAt = createdAt,
            updatedAt = createdAt,
        )
    }
}
