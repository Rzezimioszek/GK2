package com.wordpress.swiateklukasz.gk2.feature.project

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.core.data.io.ColumnOrder
import com.wordpress.swiateklukasz.gk2.core.data.calc.ContoursInput
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfExporter
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfOptions
import com.wordpress.swiateklukasz.gk2.core.data.io.PointExportFormat
import com.wordpress.swiateklukasz.gk2.core.data.io.dxfContours
import com.wordpress.swiateklukasz.gk2.core.data.io.dxfPolygons
import com.wordpress.swiateklukasz.gk2.core.data.model.Calculation
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointResult
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.data.repository.CalculationRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ImportConflictPolicy
import com.wordpress.swiateklukasz.gk2.core.data.repository.ImportReport
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.feature.points.FileGateway
import com.wordpress.swiateklukasz.gk2.ui.components.filterPoints
import com.wordpress.swiateklukasz.gk2.ui.pointsCount
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.wordpress.swiateklukasz.gk2.feature.history.export.ReportContext
import com.wordpress.swiateklukasz.gk2.feature.history.export.ResultCsv
import com.wordpress.swiateklukasz.gk2.feature.history.export.ResultExportFormat
import com.wordpress.swiateklukasz.gk2.feature.history.export.ResultPdf

/** Zdarzenia jednorazowe dla ekranu projektu. */
sealed interface ProjectEvent {
    data class Message(val text: String) : ProjectEvent
    data class ImportFinished(val fileName: String?, val report: ImportReport) : ProjectEvent
    data class Share(val uri: Uri, val mimeType: String, val title: String = "Udostępnij punkty") : ProjectEvent
}

@HiltViewModel(assistedFactory = ProjectViewModel.Factory::class)
class ProjectViewModel @AssistedInject constructor(
    @Assisted val projectId: Long,
    private val projects: ProjectRepository,
    private val points: PointRepository,
    private val calculations: CalculationRepository,
    private val files: FileGateway,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(projectId: Long): ProjectViewModel
    }

    val project: StateFlow<Project?> = projects.observeProject(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val allPoints: StateFlow<List<Point>?> = points.observePoints(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val visiblePoints: StateFlow<List<Point>?> = combine(allPoints, _query) { list, q -> list?.let { filterPoints(it, q) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val history: StateFlow<List<Calculation>?> = calculations.observeHistory(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _events = Channel<ProjectEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun setQuery(value: String) {
        _query.value = value
    }

    /** Zapis nowego ([pointId] == null) lub edytowanego punktu; wynik trafia do [onResult] (np. błąd w formularzu). */
    fun savePoint(pointId: Long?, draft: PointDraft, onResult: (PointResult) -> Unit) {
        viewModelScope.launch {
            val result = if (pointId == null) points.addPoint(projectId, draft) else points.updatePoint(pointId, draft)
            onResult(result)
        }
    }

    fun deletePoint(point: Point) {
        viewModelScope.launch {
            if (points.deletePoint(point.id)) _events.send(ProjectEvent.Message("Usunięto punkt ${point.name}"))
        }
    }

    /** Treść pliku do podglądu importu; null (z komunikatem), gdy nie da się go odczytać. */
    suspend fun readImportFile(uri: Uri): String? =
        runCatching { files.readText(uri) }
            .onFailure { _events.send(ProjectEvent.Message("Nie udało się wczytać pliku: ${it.message ?: "nieznany błąd"}")) }
            .getOrNull()

    fun importText(text: String, fileName: String?, order: ColumnOrder, policy: ImportConflictPolicy) {
        viewModelScope.launch {
            runCatching { points.importText(projectId, text, order, policy) }
                .onSuccess { _events.send(ProjectEvent.ImportFinished(fileName, it)) }
                .onFailure { _events.send(ProjectEvent.Message("Import nie powiódł się: ${it.message ?: "nieznany błąd"}")) }
        }
    }

    /** Co z historii może trafić do rysunku DXF: wieloboki pól i najnowsze warstwice. */
    fun dxfPolygonCount(): Int = dxfPolygons(history.value.orEmpty().map { it.input }).size
    fun lastContours(): ContoursInput? =
        history.value.orEmpty().sortedByDescending { it.createdAt }.firstNotNullOfOrNull { it.input as? ContoursInput }

    fun exportTo(uri: Uri, format: PointExportFormat, dxf: DxfOptions = DxfOptions()) {
        viewModelScope.launch {
            val result = runCatching { files.writeBytes(uri, exportBytes(format, dxf)) }
            _events.send(
                ProjectEvent.Message(
                    if (result.isSuccess) "Zapisano ${pointsCount(allPoints.value?.size ?: 0)}" else "Nie udało się zapisać pliku",
                ),
            )
        }
    }

    fun share(format: PointExportFormat, dxf: DxfOptions = DxfOptions()) {
        viewModelScope.launch {
            runCatching { files.shareableFile(exportFileName(format), exportBytes(format, dxf)) }
                .onSuccess { _events.send(ProjectEvent.Share(it, format.mimeType)) }
                .onFailure { _events.send(ProjectEvent.Message("Nie udało się przygotować pliku")) }
        }
    }

    fun exportFileName(format: PointExportFormat): String {
        val base = (project.value?.name ?: "punkty").replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').ifEmpty { "punkty" }
        return "$base.${format.extension}"
    }

    private suspend fun exportBytes(format: PointExportFormat, dxf: DxfOptions): ByteArray {
        val decimals = project.value?.precision ?: 3
        if (format != PointExportFormat.DXF) {
            return points.export(projectId, format, decimals, coordinateSystem = project.value?.coordinateSystem).toByteArray(Charsets.UTF_8)
        }
        // Warstwice liczą model terenu od nowa — poza wątkiem interfejsu.
        return withContext(Dispatchers.Default) {
            val polygons = if (dxf.polygons) dxfPolygons(history.value.orEmpty().map { it.input }) else emptyList()
            val contours = if (dxf.contours) lastContours()?.let { dxfContours(it) }.orEmpty() else emptyList()
            DxfExporter.bytes(points.exportDxf(projectId, decimals, dxf, polygons, contours))
        }
    }

    /** Obliczenia do eksportu: jedno ([calculationId]) albo cała historia (od najstarszego). */
    private fun calculationsFor(calculationId: Long?): List<Calculation> {
        val all = history.value.orEmpty()
        return if (calculationId != null) all.filter { it.id == calculationId } else all.sortedBy { it.createdAt }
    }

    private suspend fun resultBytes(format: ResultExportFormat, calculationId: Long?): ByteArray {
        val p = project.value ?: error("Brak projektu")
        val context = ReportContext(
            projectName = p.name,
            coordinateSystem = p.coordinateSystem?.label ?: "układ lokalny",
            unit = p.angleUnit,
            precision = p.precision,
            generatedAt = System.currentTimeMillis(),
        )
        val list = calculationsFor(calculationId)
        return withContext(Dispatchers.Default) {
            when (format) {
                ResultExportFormat.CSV -> ResultCsv.build(context, list).toByteArray(Charsets.UTF_8)
                ResultExportFormat.PDF -> ResultPdf.build(context, list)
            }
        }
    }

    fun resultsFileName(format: ResultExportFormat, calculationId: Long?): String {
        val base = (project.value?.name ?: "wyniki").replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').ifEmpty { "wyniki" }
        val suffix = if (calculationId != null) "_obliczenie_$calculationId" else "_wyniki"
        return "$base$suffix.${format.extension}"
    }

    fun exportResultsTo(uri: Uri, format: ResultExportFormat, calculationId: Long?) {
        viewModelScope.launch {
            val result = runCatching { files.writeBytes(uri, resultBytes(format, calculationId)) }
            _events.send(ProjectEvent.Message(if (result.isSuccess) "Zapisano wyniki (${format.name})" else "Nie udało się zapisać pliku"))
        }
    }

    fun shareResults(format: ResultExportFormat, calculationId: Long?) {
        viewModelScope.launch {
            runCatching { files.shareableFile(resultsFileName(format, calculationId), resultBytes(format, calculationId)) }
                .onSuccess { _events.send(ProjectEvent.Share(it, format.mimeType, "Udostępnij wyniki")) }
                .onFailure { _events.send(ProjectEvent.Message("Nie udało się przygotować pliku")) }
        }
    }

    fun updateSettings(name: String, unit: AngleUnit, precision: Int, coordinateSystem: CoordinateSystem?) {
        viewModelScope.launch { projects.updateSettings(projectId, name, unit, precision, coordinateSystem) }
    }

    fun deleteCalculation(calculation: Calculation) {
        viewModelScope.launch {
            calculations.delete(calculation.id)
            _events.send(ProjectEvent.Message("Usunięto z historii"))
        }
    }

    /** Ponowne przeliczenie zapisu; wynik do [onResult] (arkusz szczegółów zasłania snackbar). */
    fun verifyCalculation(calculation: Calculation, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(calculations.verify(calculation.id)) }
    }
}
