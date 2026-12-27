package com.wordpress.swiateklukasz.gk2.feature.gnss

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.CoordinateTextStyle
import com.wordpress.swiateklukasz.gk2.feature.calc.help.CalculatorHelp
import com.wordpress.swiateklukasz.gk2.feature.calc.help.HelpSection
import com.wordpress.swiateklukasz.gk2.feature.calc.help.HelpSheet
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GnssScreen(projectId: Long, onBack: () -> Unit) {
    val vm = hiltViewModel<GnssViewModel, GnssViewModel.Factory>(key = "gnss-$projectId", creationCallback = { it.create(projectId) })
    val context = LocalContext.current
    fun granted() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    var permission by remember { mutableStateOf(granted()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permission = granted() }
    LaunchedEffect(permission) { vm.setPermitted(permission) }

    // Ekran nie gaśnie w trakcie pomiarów.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    GnssContent(
        vm = vm,
        permission = permission,
        onRequestPermission = { launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) },
        onOpenLocationSettings = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GnssContent(
    vm: GnssViewModel,
    permission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    val project by vm.project.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val measurement by vm.measurement.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var helpOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pomiar GNSS") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć") } },
                actions = {
                    IconButton(onClick = { helpOpen = true }) { Icon(Icons.Outlined.Info, contentDescription = "Objaśnienie pomiaru GNSS") }
                    IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Default.Settings, contentDescription = "Ustawienia pomiaru") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                !permission -> InfoCard(
                    "Brak dostępu do lokalizacji",
                    "Pomiar wymaga zgody na dokładną lokalizację. Pozycja nie jest nigdzie wysyłana.",
                    "Zezwól",
                    onRequestPermission,
                )
                !snap.providerEnabled -> InfoCard("Lokalizacja wyłączona", "Włącz lokalizację w ustawieniach telefonu.", "Otwórz ustawienia", onOpenLocationSettings)
            }
            val precision = project?.precision ?: 3
            val crs = project?.coordinateSystem
            val zoneOk = crs == null || snap.fix?.let { inZone(crs, it.latitude, it.longitude) } != false
            PositionCard(snap, crs?.label, snap.fix?.takeIf { zoneOk }?.let { vm.toProject(it, crs, snap.nmea) }, precision, settings.height, outOfZone = !zoneOk)
            MeasureCard(vm, snap, measurement, settings, precision, canMeasure = permission && snap.fix != null && crs != null && zoneOk, noCrs = project != null && crs == null)
            SatellitesCard(snap.satellites)
        }
    }

    if (helpOpen) HelpSheet("Objaśnienie: pomiar GNSS", gnssHelp(), onDismiss = { helpOpen = false })
    if (settingsOpen) SettingsSheet(settings, vm::updateSettings, onDismiss = { settingsOpen = false })
}

@Composable
internal fun InfoCard(title: String, text: String, action: String, onAction: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onAction) { Text(action) }
        }
    }
}

/** Kolor dokładności: zielony ≤ 1 m, bursztynowy ≤ 5 m, czerwony powyżej. */
@Composable
private fun accuracyColor(a: Float?): Color = when {
    a == null -> MaterialTheme.colorScheme.onSurfaceVariant
    a <= 1f -> Color(0xFF2E7D32)
    a <= 5f -> Color(0xFFB26A00)
    else -> MaterialTheme.colorScheme.error
}

private fun meters(v: Float?) = v?.let { if (it < 10) "± %.1f m".format(java.util.Locale.ROOT, it) else "± %.0f m".format(java.util.Locale.ROOT, it) } ?: "—"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PositionCard(snap: GnssSnapshot, crsLabel: String?, epoch: Epoch?, precision: Int, heightMode: HeightMode, outOfZone: Boolean) {
    val fix = snap.fix
    // Wiek pozycji odświeżany co sekundę.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val used = snap.satellites.count { it.usedInFix }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Dokładność pozioma", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (fix == null) "Szukam satelitów…" else meters(fix.horizontalAccuracy),
                        style = if (fix == null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accuracyColor(fix?.horizontalAccuracy),
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("pionowa", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(meters(fix?.verticalAccuracy), style = MaterialTheme.typography.titleLarge, color = accuracyColor(fix?.verticalAccuracy))
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Tag("satelity w pozycji: $used / ${snap.satellites.size}")
                snap.nmea.pdop?.let { Tag("PDOP ${fmt1(it)}") }
                snap.nmea.hdop?.let { Tag("HDOP ${fmt1(it)}") }
                snap.nmea.vdop?.let { Tag("VDOP ${fmt1(it)}") }
                Nmea.qualityLabel(snap.nmea.fixQuality)?.let { Tag(it) }
                fix?.let {
                    val age = ((now - it.receivedAt) / 1000).coerceAtLeast(0)
                    Tag(if (age <= 1) "aktualna" else "sprzed $age s", warn = age > 5)
                }
            }
            if (fix != null) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                if (outOfZone) {
                    Text(
                        "Pozycja poza zasięgiem układu ${crsLabel.orEmpty()} — współrzędne płaskie nie są liczone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (epoch != null) {
                    Text(crsLabel.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CoordRow("X", formatFixed(epoch.x, precision))
                    CoordRow("Y", formatFixed(epoch.y, precision))
                    CoordRow("H", epoch.h?.let { formatFixed(it, precision) } ?: if (heightMode == HeightMode.NONE) "nie zapisywana" else "brak")
                }
                Text(
                    "φ %.8f°  λ %.8f°".format(java.util.Locale.ROOT, fix.latitude, fix.longitude) +
                        (fix.ellipsoidalHeight?.let { "  h %.2f m".format(java.util.Locale.ROOT, it) } ?: ""),
                    style = CoordinateTextStyle.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun fmt1(v: Double) = "%.1f".format(java.util.Locale.ROOT, v)

@Composable
private fun Tag(text: String, warn: Boolean = false) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (warn) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}

@Composable
private fun CoordRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = CoordinateTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(value, style = CoordinateTextStyle.copy(fontSize = 20.sp))
    }
}

// ---------------------------------------------------------------- pomiar

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeasureCard(
    vm: GnssViewModel,
    snap: GnssSnapshot,
    measurement: Measurement,
    settings: GnssSettings,
    precision: Int,
    canMeasure: Boolean,
    noCrs: Boolean,
) {
    val name by vm.name.collectAsStateWithLifecycle()
    val code by vm.code.collectAsStateWithLifecycle()
    val taken by vm.takenNames.collectAsStateWithLifecycle()
    val codes by vm.codes.collectAsStateWithLifecycle()
    val running = measurement is Measurement.Running
    val duplicate = name.trim() in taken && measurement !is Measurement.Done

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pomiar punktu", style = MaterialTheme.typography.titleMedium)
            if (noCrs) {
                Text(
                    "Projekt jest w układzie lokalnym — pomiar wymaga układu PL-2000 lub PL-1992 (ustawienia projektu).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = vm::setName,
                    label = { Text("Numer") },
                    singleLine = true,
                    isError = duplicate,
                    enabled = !running,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                    textStyle = CoordinateTextStyle,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = vm::setCode,
                    label = { Text("Kod") },
                    singleLine = true,
                    enabled = !running,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.weight(1.3f),
                )
            }
            if (duplicate) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Punkt ${name.trim()} już istnieje.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.setName(nextPointName(name, taken)) }) { Text("Użyj ${nextPointName(name, taken)}") }
                }
            }
            if (codes.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(-4.dp)) {
                    codes.forEach { c -> FilterChip(selected = c == code, onClick = { vm.setCode(if (c == code) "" else c) }, label = { Text(c) }, enabled = !running) }
                }
            }
            Text("Liczba epok (średnia)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (EPOCH_CHOICES + settings.epochs).distinct().sorted().forEach { n ->
                    FilterChip(selected = settings.epochs == n, onClick = { vm.updateSettings { it.copy(epochs = n) } }, label = { Text("$n") }, enabled = !running)
                }
            }
            settings.maxAccuracy?.let {
                Text("Odrzucane epoki z dokładnością gorszą niż ${meters(it).removePrefix("± ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            when (measurement) {
                Measurement.Idle -> Button(onClick = vm::start, enabled = canMeasure && !duplicate, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text(
                        if (settings.epochs == 1) "Mierz ${name.trim()} (1 epoka)" else "Mierz ${name.trim()} (${settings.epochs} epok)",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                is Measurement.Running -> Running(measurement, vm, precision)
                is Measurement.Done -> Result(measurement, vm, precision, settings, canMeasure, nextName = name)
            }
        }
    }
}

private val EPOCH_CHOICES = listOf(1, 5, 10, 30, 60)

@Composable
private fun Running(m: Measurement.Running, vm: GnssViewModel, precision: Int) {
    val stats = epochStats(m.epochs)
    LinearProgressIndicator(progress = { m.epochs.size / m.target.toFloat() }, modifier = Modifier.fillMaxWidth())
    Text(
        "Epoka ${m.epochs.size} / ${m.target}" + if (m.rejected > 0) " · odrzucone: ${m.rejected}" else "",
        style = MaterialTheme.typography.titleMedium,
    )
    stats?.let { StatsView(it, precision) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = vm::cancel, modifier = Modifier.weight(1f)) { Text("Przerwij") }
        FilledTonalButton(onClick = vm::finishNow, enabled = m.epochs.isNotEmpty(), modifier = Modifier.weight(1f)) { Text("Zakończ teraz") }
    }
}

@Composable
private fun Result(m: Measurement.Done, vm: GnssViewModel, precision: Int, settings: GnssSettings, canMeasure: Boolean, nextName: String) {
    Surface(color = if (m.savedId != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                (if (m.savedId != null) "Zapisano ${m.name}" else "Wynik ${m.name}") + (if (m.code.isNotEmpty()) " · ${m.code}" else ""),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "${m.stats.count} ${epochWord(m.stats.count)}" + if (m.rejected > 0) ", odrzucone: ${m.rejected}" else "",
                style = MaterialTheme.typography.bodySmall,
            )
            StatsView(m.stats, precision)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (m.savedId != null) {
            OutlinedButton(onClick = vm::undo, modifier = Modifier.weight(1f)) { Text("Cofnij zapis") }
        } else {
            OutlinedButton(onClick = vm::dismissResult, modifier = Modifier.weight(1f)) { Text("Odrzuć") }
            FilledTonalButton(onClick = vm::save, modifier = Modifier.weight(1f)) { Text("Zapisz") }
        }
    }
    if (m.savedId != null || !settings.autoSave) {
        Button(onClick = { vm.dismissResult(); vm.start() }, enabled = canMeasure && (m.savedId != null), modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Mierz ${nextName.trim()}", style = MaterialTheme.typography.titleMedium)
        }
    }
}

private fun epochWord(n: Int) = when {
    n == 1 -> "epoka"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "epoki"
    else -> "epok"
}

@Composable
private fun StatsView(s: EpochStats, precision: Int) {
    CoordRow("X", formatFixed(s.x, precision))
    CoordRow("Y", formatFixed(s.y, precision))
    s.h?.let { CoordRow("H", formatFixed(it, precision)) }
    if (s.count > 1) {
        Text(
            "σX ${formatFixed(s.sx, 2)}  σY ${formatFixed(s.sy, 2)}" + (s.sh?.let { "  σH ${formatFixed(it, 2)}" } ?: "") +
                " m · rozrzut ${formatFixed(s.maxSpread, 2)} m · błąd średniej ${formatFixed(s.meanPositionError, 2)} m",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------------------------------------------------------------- satelity

private fun constellationColor(c: Constellation) = when (c) {
    Constellation.GPS -> Color(0xFF1E88E5)
    Constellation.GLONASS -> Color(0xFFE53935)
    Constellation.GALILEO -> Color(0xFFFFA000)
    Constellation.BEIDOU -> Color(0xFF43A047)
    Constellation.QZSS -> Color(0xFF8E24AA)
    Constellation.SBAS -> Color(0xFF757575)
    Constellation.IRNSS -> Color(0xFF00897B)
    Constellation.UNKNOWN -> Color(0xFF9E9E9E)
}

@Composable
private fun SatellitesCard(sats: List<Satellite>) {
    var sky by rememberSaveable { mutableStateOf(true) }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Satelity", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { sky = !sky }) { Text(if (sky) "Ukryj mapę nieba" else "Mapa nieba") }
            }
            if (sats.isEmpty()) {
                Text("Brak danych o satelitach — wyjdź pod otwarte niebo.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            Row(Modifier.fillMaxWidth()) {
                Text("System", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text("w poz. / widoczne", style = MaterialTheme.typography.labelMedium, modifier = Modifier.widthIn(min = 120.dp))
                Text("C/N0", style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.widthIn(min = 64.dp))
            }
            summarize(sats).forEach { s ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).padding(end = 0.dp)) {
                        Surface(shape = CircleShape, color = constellationColor(s.constellation), modifier = Modifier.fillMaxSize()) {}
                    }
                    Text("  ${s.constellation.label}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text("${s.used} / ${s.visible}", style = CoordinateTextStyle, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(min = 120.dp))
                    Text(s.meanCn0?.let { "%.0f dB-Hz".format(java.util.Locale.ROOT, it) } ?: "—", style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.widthIn(min = 64.dp))
                }
            }
            val total = summarize(sats)
            Text(
                "Razem: ${total.sumOf { it.used }} w pozycji z ${total.sumOf { it.visible }} widocznych",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (sky) SkyPlot(sats, Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }
}

/** Mapa nieba: zenit w środku, horyzont na brzegu, północ u góry; wypełnione — użyte w pozycji. */
@Composable
private fun SkyPlot(sats: List<Satellite>, modifier: Modifier) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.widthIn(max = 320.dp).fillMaxWidth().aspectRatio(1f)) {
            val r = size.minDimension / 2 - 18.dp.toPx()
            val c = Offset(size.width / 2, size.height / 2)
            listOf(1f, 2f / 3, 1f / 3).forEach { drawCircle(grid, r * it, c, style = Stroke(1.dp.toPx())) }
            drawLine(grid, Offset(c.x, c.y - r), Offset(c.x, c.y + r))
            drawLine(grid, Offset(c.x - r, c.y), Offset(c.x + r, c.y))
            val style = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = label)
            listOf("N" to Offset(0f, -1f), "E" to Offset(1f, 0f), "S" to Offset(0f, 1f), "W" to Offset(-1f, 0f)).forEach { (t, d) ->
                val layout = measurer.measure(t, style)
                val p = c + d * (r + 10.dp.toPx())
                drawText(layout, topLeft = Offset(p.x - layout.size.width / 2, p.y - layout.size.height / 2))
            }
            sats.filter { it.elevation > 0 }.forEach { s ->
                val rr = r * (90f - s.elevation) / 90f
                val a = Math.toRadians(s.azimuth.toDouble())
                val p = Offset(c.x + (rr * sin(a)).toFloat(), c.y - (rr * cos(a)).toFloat())
                val color = constellationColor(s.constellation)
                val dot = 6.dp.toPx()
                if (s.usedInFix) drawCircle(color, dot, p) else drawCircle(color, dot, p, style = Stroke(1.5.dp.toPx()))
            }
        }
    }
}

// ---------------------------------------------------------------- ustawienia

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SettingsSheet(settings: GnssSettings, onChange: ((GnssSettings) -> GnssSettings) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Ustawienia pomiaru", style = MaterialTheme.typography.titleLarge)
            Text("Liczba epok", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 3, 5, 10, 20, 30, 60, 120, 180).forEach { n ->
                    FilterChip(selected = settings.epochs == n, onClick = { onChange { it.copy(epochs = n) } }, label = { Text("$n") })
                }
            }
            Text("Epoka to jedna pozycja z odbiornika (zwykle co 1 s). Punkt zapisywany jest jako średnia.", style = MaterialTheme.typography.bodySmall)
            HorizontalDivider()
            Text("Próg dokładności poziomej", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = settings.maxAccuracy == null, onClick = { onChange { it.copy(maxAccuracy = null) } }, label = { Text("bez progu") })
                listOf(1f, 2f, 3f, 5f, 10f).forEach { a ->
                    FilterChip(selected = settings.maxAccuracy == a, onClick = { onChange { it.copy(maxAccuracy = a) } }, label = { Text("≤ ${a.toInt()} m") })
                }
            }
            Text("Epoki z gorszą deklarowaną dokładnością nie wchodzą do średniej.", style = MaterialTheme.typography.bodySmall)
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Zapisuj od razu po pomiarze", style = MaterialTheme.typography.titleSmall)
                    Text("Numer zwiększa się automatycznie; zapis można cofnąć.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = settings.autoSave, onCheckedChange = { v -> onChange { it.copy(autoSave = v) } })
            }
            HorizontalDivider()
            Text("Wysokość H", style = MaterialTheme.typography.titleSmall)
            HeightMode.entries.forEach { mode ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    RadioButton(selected = settings.height == mode, onClick = { onChange { it.copy(height = mode) } })
                    Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Text(
                "Wysokość n.p.m. pochodzi z modelu geoidy telefonu (Android 14+) albo z odbiornika (NMEA) — to przybliżenie, nie wysokość w PL-EVRF2007. " +
                    "Wysokość elipsoidalna jest ok. 30–40 m większa od normalnej.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun gnssHelp() = CalculatorHelp(
    summary = "Pozycja z odbiornika GNSS telefonu przeliczana na układ projektu. Punkt zapisywany jest jako średnia z wybranej liczby epok.",
    sections = listOf(
        HelpSection(
            "Dokładność",
            listOf(
                "Dokładność pozioma i pionowa to szacunek odbiornika (ok. 68% pomiarów mieści się w tym promieniu).",
                "Typowo 2–5 m; telefony dwuczęstotliwościowe (L1/L5, E1/E5a) pod otwartym niebem osiągają ok. 1 m. To nie jest pomiar RTK.",
                "PDOP/HDOP/VDOP opisują geometrię satelitów — im mniej, tym lepiej (poniżej 2 to dobra geometria).",
                "Satelity „w pozycji” to te, których sygnały odbiornik użył do obliczenia pozycji.",
            ),
        ),
        HelpSection(
            "Pomiar i średnia",
            listOf(
                "Wybierz liczbę epok — każda epoka to jedna pozycja (zwykle co sekundę). Wynik to średnia współrzędnych.",
                "σX, σY, σH — odchylenie standardowe pojedynczej epoki; błąd średniej = √(σX² + σY²)/√n.",
                "Rozrzut — największa odległość epoki od średniej.",
                "Próg dokładności (ustawienia) odrzuca epoki z gorszą deklarowaną dokładnością.",
                "„Zakończ teraz” zapisuje średnią z epok zebranych do tej pory.",
            ),
        ),
        HelpSection(
            "Szybki zapis",
            listOf(
                "Po zapisie numer punktu zwiększa się sam (P009 → P010, 12 → 13), z pominięciem numerów zajętych.",
                "Kod wpisz raz — zostaje dla kolejnych punktów. Ostatnio używane kody są pod polem do wyboru jednym dotknięciem.",
                "Cofnij zapis usuwa punkt i przywraca numer.",
                "Ekran nie gaśnie, dopóki jest otwarty.",
            ),
        ),
        HelpSection(
            "Układ i wysokości",
            listOf(
                "Współrzędne WGS84 przeliczane są do układu projektu (PL-2000 lub PL-1992); ETRF2000 utożsamiany jest z WGS84 (różnice rzędu kilkudziesięciu cm).",
                "Wysokość n.p.m. z modelu geoidy telefonu jest przybliżona — do prac wysokościowych użyj niwelacji.",
            ),
        ),
    ),
)
