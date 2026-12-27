package com.wordpress.swiateklukasz.gk2.feature.locator

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordpress.swiateklukasz.gk2.R
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugPlace
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import com.wordpress.swiateklukasz.gk2.feature.calc.help.CalculatorHelp
import com.wordpress.swiateklukasz.gk2.feature.calc.help.HelpSection
import com.wordpress.swiateklukasz.gk2.feature.calc.help.HelpSheet
import com.wordpress.swiateklukasz.gk2.feature.calc.nextName
import com.wordpress.swiateklukasz.gk2.feature.map.hasLocationPermission
import com.wordpress.swiateklukasz.gk2.ui.formatArea
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import kotlinx.coroutines.launch

/** Lokalizator: adresy (UUG), działki, budynki i jednostki (ULDK) z nawigacją do znalezionego miejsca. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocatorScreen(projectId: Long, onBack: () -> Unit, onGuide: (GeographicCoordinates, label: String) -> Unit = { _, _ -> }) {
    val vm = hiltViewModel<LocatorViewModel, LocatorViewModel.Factory>(key = "locator-$projectId", creationCallback = { it.create(projectId) })
    val state by vm.state.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val project by vm.project.collectAsStateWithLifecycle()
    val taken by vm.takenNames.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var helpOpen by rememberSaveable { mutableStateOf(false) }
    var saveOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) vm.identifyHere()
        else scope.launch { snackbar.showSnackbar("Bez zgody na lokalizację można szukać tylko po nazwie lub identyfikatorze.") }
    }
    val here = {
        focus.clearFocus()
        if (hasLocationPermission(context)) vm.identifyHere()
        else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    val search = {
        focus.clearFocus()
        vm.search()
    }

    val selected = state.selected
    BackHandler(enabled = selected != null) { vm.closeSelected() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lokalizator") },
                navigationIcon = {
                    IconButton(onClick = { if (selected != null) vm.closeSelected() else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                },
                actions = { IconButton(onClick = { helpOpen = true }) { Icon(Icons.Outlined.Info, contentDescription = "Objaśnienie lokalizatora") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (selected == null) {
            SearchPane(
                state, history, Modifier.padding(padding).imePadding(),
                onKind = vm::setKind, onQuery = vm::setQuery, onSearch = search, onHere = here,
                onSelect = vm::select, onHistory = { focus.clearFocus(); vm.openHistory(it) }, onClearHistory = vm::clearHistory,
            )
        } else {
            val card: @Composable (Modifier) -> Unit = { m ->
                ResultCard(
                    selected, state, project?.coordinateSystem, m,
                    canSave = projectId > 0,
                    onObject = vm::targetObject,
                    onNearest = vm::targetNearest,
                    onNavigate = { t -> if (!navigate(context, t)) scope.launch { snackbar.showSnackbar("Brak aplikacji map i przeglądarki.") } },
                    onOtherApp = { t -> if (!openInMaps(context, t)) scope.launch { snackbar.showSnackbar("Brak aplikacji map.") } },
                    onGuide = { t -> onGuide(t.position, if (t.type == TargetType.OBJECT) selected.title else "${selected.title} — ${t.label}") },
                    onShare = { share(context, selected.title, shareText(selected, state.target, project?.coordinateSystem)) },
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(selected.title, shareText(selected, state.target, project?.coordinateSystem)))
                        scope.launch { snackbar.showSnackbar("Skopiowano dane i współrzędne") }
                    },
                    onSave = {
                        if (project?.coordinateSystem == null) {
                            scope.launch { snackbar.showSnackbar("Projekt jest w układzie lokalnym — ustaw PL-2000 lub PL-1992 w ustawieniach projektu.") }
                        } else {
                            saveOpen = true
                        }
                    },
                )
            }
            BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
                // Poziomo i na tablecie karta obok mapy, na telefonie pod nią.
                if (maxWidth > maxHeight && maxWidth >= 600.dp) {
                    Row(Modifier.fillMaxSize()) {
                        LocatorMap(selected, state.target, vm::targetPicked, Modifier.weight(1f).fillMaxHeight())
                        card(Modifier.width(360.dp).fillMaxHeight())
                    }
                } else {
                    val cardMax = maxHeight * 0.6f
                    Column(Modifier.fillMaxSize()) {
                        LocatorMap(selected, state.target, vm::targetPicked, Modifier.weight(1f).fillMaxWidth())
                        card(Modifier.fillMaxWidth().heightIn(max = cardMax))
                    }
                }
            }
        }
    }

    if (helpOpen) HelpSheet("Objaśnienie: lokalizator", locatorHelp(), onDismiss = { helpOpen = false })
    if (saveOpen && selected != null) {
        SaveDialog(
            suggestedName = nextName(taken),
            suggestedCode = selected.title,
            targetLabel = state.target?.label.orEmpty(),
            onDismiss = { saveOpen = false },
            onSave = { name, code -> vm.savePoint(name, code) { saveOpen = false } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchPane(
    state: LocatorState,
    history: List<LocatorHistoryEntry>,
    modifier: Modifier,
    onKind: (LocatorKind) -> Unit,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    onHere: () -> Unit,
    onSelect: (LocatorResult) -> Unit,
    onHistory: (LocatorHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
) {
    LazyColumn(modifier.fillMaxSize()) {
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LocatorKind.entries.forEach { k ->
                        FilterChip(selected = state.kind == k, onClick = { onKind(k) }, label = { Text(k.label) })
                    }
                }
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQuery,
                    label = { Text(state.kind.field) },
                    supportingText = { Text(state.kind.example) },
                    singleLine = true,
                    trailingIcon = if (state.query.isNotEmpty()) {
                        { IconButton(onClick = { onQuery("") }) { Icon(Icons.Default.Close, contentDescription = "Wyczyść") } }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onSearch, enabled = state.query.isNotBlank() && !state.loading) { Text("Szukaj") }
                    OutlinedButton(onClick = onHere, enabled = !state.loading) {
                        Icon(painterResource(R.drawable.ic_my_location), contentDescription = null, Modifier.padding(end = 8.dp))
                        Text("Co tu jest?")
                    }
                }
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(
                    "„Co tu jest?” wysyła położenie telefonu do usług GUGiK, aby znaleźć obiekt w tym miejscu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.locating) Text("Ustalam pozycję telefonu…", style = MaterialTheme.typography.bodyMedium)
                state.message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            }
        }
        if (state.results.isNotEmpty()) {
            item { ListHeader("Znaleziono: ${state.results.size} — wybierz") }
            items(state.results) { r -> ListRow(r.title, listOfNotNull(r.place.ifBlank { null }, r.id).joinToString("\n")) { onSelect(r) } }
        } else if (history.isNotEmpty() && !state.loading) {
            item { ListHeader("Ostatnie", "Wyczyść", onClearHistory) }
            items(history, key = { it.key }) { h ->
                ListRow(h.title, listOfNotNull(h.kind.label, h.place.ifBlank { null }).joinToString(" · ")) { onHistory(h) }
            }
        }
    }
}

@Composable
private fun ListHeader(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun ListRow(title: String, details: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (details.isNotBlank()) Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultCard(
    result: LocatorResult,
    state: LocatorState,
    projectSystem: CoordinateSystem?,
    modifier: Modifier,
    canSave: Boolean,
    onObject: () -> Unit,
    onNearest: () -> Unit,
    onNavigate: (NavTarget) -> Unit,
    onOtherApp: (NavTarget) -> Unit,
    onGuide: (NavTarget) -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onSave: () -> Unit,
) {
    val target = state.target
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column {
            Text(result.title, style = MaterialTheme.typography.titleLarge)
            if (result.place.isNotBlank()) Text(result.place, style = MaterialTheme.typography.bodyMedium)
            result.id?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            result.obj?.let { o ->
                if (o.function.isNotBlank()) Text("Funkcja: ${o.function}", style = MaterialTheme.typography.bodySmall)
                result.area?.let { area ->
                    val text = if (result.kind == LocatorKind.PARCEL || result.kind == LocatorKind.BUILDING) formatArea(area, 2) else "${formatFixed(area / 1e6, 1)} km²"
                    Text("Pole z geometrii: $text", style = MaterialTheme.typography.bodySmall)
                }
            }
            state.accuracy?.let {
                Text(
                    "Wskazano pozycją telefonu ±${formatFixed(it.toDouble(), 0)} m — przy granicy może to być sąsiedni obiekt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        Text("Cel nawigacji", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            defaultTarget(result)?.let { d ->
                FilterChip(selected = target?.type == TargetType.OBJECT, onClick = onObject, label = { Text(d.label) })
            }
            state.nearest?.let { n ->
                FilterChip(selected = target?.type == TargetType.NEAREST_ADDRESS, onClick = onNearest, label = { Text(nearestLabel(n)) })
            }
            if (target?.type == TargetType.PICKED) FilterChip(selected = true, onClick = {}, label = { Text("Wskazane na mapie") })
        }
        Text(
            if (target == null) "Przytrzymaj mapę, aby wskazać miejsce dojazdu." else "Przytrzymaj mapę, aby wskazać inne miejsce, np. wjazd.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (target != null) {
            coordinateLines(target.position, projectSystem).forEach { (name, value) ->
                Column {
                    Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { target?.let(onNavigate) }, enabled = target != null) { Text("Nawiguj") }
            OutlinedButton(onClick = { target?.let(onOtherApp) }, enabled = target != null) { Text("Inna aplikacja") }
            OutlinedButton(onClick = { target?.let(onGuide) }, enabled = target != null) { Text("Dojdź pieszo") }
            if (canSave) OutlinedButton(onClick = onSave, enabled = target != null) { Text("Zapisz punkt") }
            OutlinedButton(onClick = onCopy) { Text("Kopiuj") }
            OutlinedButton(onClick = onShare) { Text("Udostępnij") }
        }
    }
}

private fun nearestLabel(p: UugPlace) = "Adres: ${p.title}" + (p.distance?.let { " (${formatFixed(it, 0)} m)" } ?: "")

@Composable
private fun SaveDialog(suggestedName: String, suggestedCode: String, targetLabel: String, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(suggestedName) }
    var code by rememberSaveable { mutableStateOf(suggestedCode) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zapisz punkt w projekcie") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Miejsce: $targetLabel. To położenie orientacyjne, nie pomiar.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(name, { name = it }, label = { Text("Numer punktu") }, singleLine = true)
                OutlinedTextField(code, { code = it }, label = { Text("Kod / opis") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, code) }, enabled = name.isNotBlank()) { Text("Zapisz") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}

private fun view(context: Context, uri: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
    true
} catch (_: ActivityNotFoundException) {
    false
}

/** Nawigacja w Google Maps (lub zgodnej), potem dowolna aplikacja map, na końcu przeglądarka. */
private fun navigate(context: Context, t: NavTarget): Boolean =
    view(context, NavigationLinks.turnByTurn(t.position)) ||
        view(context, NavigationLinks.geo(t.position, t.label)) ||
        view(context, NavigationLinks.web(t.position))

/** Wybór spośród zainstalowanych aplikacji map. */
private fun openInMaps(context: Context, t: NavTarget): Boolean = try {
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, Uri.parse(NavigationLinks.geo(t.position, t.label))), "Otwórz w aplikacji"))
    true
} catch (_: ActivityNotFoundException) {
    false
}

private fun share(context: Context, title: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, title))
}

private fun locatorHelp() = CalculatorHelp(
    summary = "Wyszukuje adresy, działki, budynki i jednostki administracyjne w usługach GUGiK i prowadzi do nich w aplikacji nawigacyjnej. Wymaga internetu.",
    sections = listOf(
        HelpSection(
            "Wyszukiwanie",
            listOf(
                "Adres: miejscowość, ulica i numer. Gdy wieś nie ma ulic: miejscowość, numer. Nazwa miejscowości wymaga polskich znaków.",
                "Działka: identyfikator albo nazwa obrębu i numer, np. Ryczów 844/34.",
                "Gmina i powiat: kod TERYT albo dowolna leżąca w nich miejscowość.",
                "„Co tu jest?” pokazuje obiekt wybranego rodzaju w miejscu, w którym jesteś.",
            ),
        ),
        HelpSection(
            "Cel nawigacji",
            listOf(
                "Środek działki to punkt wewnątrz jej granic, możliwie daleko od nich. Może leżeć z dala od drogi.",
                "Najbliższy adres jest szukany do 100 m od środka działki lub budynku i często lepiej wskazuje dojazd.",
                "Najpewniej jest przytrzymać mapę w miejscu wjazdu. Czerwony punkt pokazuje wybrany cel.",
                "„Nawiguj” uruchamia Google Maps, a „Inna aplikacja” pozwala wybrać spośród zainstalowanych map.",
                "„Dojdź pieszo” pokazuje strzałkę i odległość do celu — na ostatnie metry, poza drogami.",
            ),
        ),
        HelpSection(
            "Dane",
            listOf(
                "Działki, budynki i jednostki: ULDK. Adresy: UUG. Oba serwisy prowadzi GUGiK.",
                "Zapytanie lub wskazane współrzędne trafiają do tych usług, a cel do wybranej aplikacji nawigacyjnej.",
                "Historia wyszukiwań jest przechowywana w aplikacji; usuwa ją przycisk „Wyczyść”.",
                "Granice i współrzędne mają charakter poglądowy i nie zastępują danych z ośrodka dokumentacji.",
            ),
        ),
    ),
)
