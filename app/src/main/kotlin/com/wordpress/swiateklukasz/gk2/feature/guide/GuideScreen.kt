package com.wordpress.swiateklukasz.gk2.feature.guide

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import com.wordpress.swiateklukasz.gk2.feature.calc.help.CalculatorHelp
import com.wordpress.swiateklukasz.gk2.feature.calc.help.HelpSection
import com.wordpress.swiateklukasz.gk2.feature.calc.help.HelpSheet
import com.wordpress.swiateklukasz.gk2.feature.gnss.GnssFix
import com.wordpress.swiateklukasz.gk2.feature.gnss.InfoCard
import com.wordpress.swiateklukasz.gk2.feature.gnss.inZone
import com.wordpress.swiateklukasz.gk2.navigation.GuideRoute
import com.wordpress.swiateklukasz.gk2.ui.components.PointPickerField
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import kotlinx.coroutines.delay

/** Dojście do punktu: strzałka, odległość i azymut z pozycji telefonu do punktu projektu albo miejsca z Lokalizatora. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(route: GuideRoute, onBack: () -> Unit) {
    val vm = hiltViewModel<GuideViewModel, GuideViewModel.Factory>(key = "guide-${route.projectId}", creationCallback = { it.create(route.projectId) })
    val project by vm.project.collectAsStateWithLifecycle()
    val points by vm.points.collectAsStateWithLifecycle()
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    val compass by vm.compass.collectAsStateWithLifecycle()
    val context = LocalContext.current
    fun granted() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    var permission by remember { mutableStateOf(granted()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permission = granted() }
    LaunchedEffect(permission) { vm.setPermitted(permission) }

    // Ekran nie gaśnie w drodze do punktu.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var pointId by rememberSaveable { mutableStateOf(route.pointId) }
    var helpOpen by rememberSaveable { mutableStateOf(false) }
    val point = points.firstOrNull { it.id == pointId }
    val target = remember(route, point, project?.coordinateSystem) { targetOf(route, point, project?.coordinateSystem) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dojście do punktu") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć") } },
                actions = { IconButton(onClick = { helpOpen = true }) { Icon(Icons.Outlined.Info, contentDescription = "Objaśnienie dojścia do punktu") } },
            )
        },
    ) { inner ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(inner)) {
            val wide = maxWidth >= 600.dp && maxWidth > maxHeight
            val controls: @Composable () -> Unit = {
                if (route.latitude == null) {
                    PointPickerField("Punkt docelowy", point, points, project?.precision ?: 3, onSelect = { pointId = it.id })
                    if (project != null && project?.coordinateSystem == null) {
                        Text(
                            "Projekt jest w układzie lokalnym — ustaw PL-2000 lub PL-1992 w ustawieniach projektu.",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else if (target != null) {
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(target.name, style = MaterialTheme.typography.titleMedium)
                            Text(target.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                when {
                    !permission -> InfoCard(
                        "Brak dostępu do lokalizacji",
                        "Dojście wymaga zgody na dokładną lokalizację. Pozycja nie jest nigdzie wysyłana.",
                        "Zezwól",
                    ) { launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
                    !snap.providerEnabled -> InfoCard("Lokalizacja wyłączona", "Włącz lokalizację w ustawieniach telefonu.", "Otwórz ustawienia") {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                }
            }
            val pointer: @Composable () -> Unit = {
                val fix = snap.fix
                if (target != null && permission && snap.providerEnabled) {
                    if (fix == null) {
                        Text("Szukam satelitów… Wyjdź na otwartą przestrzeń.", style = MaterialTheme.typography.titleMedium)
                    } else {
                        GuidePointer(target, fix, compass, project)
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Pane(Modifier.weight(1f)) { controls() }
                    Pane(Modifier.weight(1f)) { pointer() }
                }
            } else {
                Pane(Modifier.padding(horizontal = 16.dp)) { controls(); pointer() }
            }
        }
    }
    if (helpOpen) HelpSheet("Objaśnienie: dojście do punktu", guideHelp(), onDismiss = { helpOpen = false })
}

@Composable
private fun Pane(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxHeight().fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

/** Miejsce z trasy (Lokalizator) liczone jest we właściwej strefie PL-2000, punkt projektu — w układzie projektu. */
private fun targetOf(route: GuideRoute, point: Point?, system: CoordinateSystem?): GuideTarget? {
    if (route.latitude != null && route.longitude != null) {
        val zone = CoordinateSystem.pl2000ZoneFor(route.longitude)
        val at = zone.fromGeographic(GeographicCoordinates(route.latitude, route.longitude))
        return GuideTarget(route.label, "X ${formatFixed(at.x, 2)}  Y ${formatFixed(at.y, 2)}  (${zone.label})", at, zone)
    }
    if (point == null || system == null) return null
    return GuideTarget(point.name, point.code.orEmpty(), point.coordinates, system)
}

@Composable
private fun GuidePointer(target: GuideTarget, fix: GnssFix, compass: CompassState, project: Project?) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1_000); now = System.currentTimeMillis() } }
    if (!inZone(target.system, fix.latitude, fix.longitude)) {
        Text(
            "Jesteś poza zasięgiem układu ${target.system.label} — odległość i kierunek byłyby błędne.",
            color = MaterialTheme.colorScheme.error,
        )
        return
    }
    val here = GeographicCoordinates(fix.latitude, fix.longitude)
    val g = guidance(target.system.fromGeographic(here), target.at)
    // Kompas podaje azymut magnetyczny: + deklinacja = geograficzny, + zbieżność południków = topograficzny.
    val correction = remember(fix.time) {
        GeomagneticField(fix.latitude.toFloat(), fix.longitude.toFloat(), (fix.ellipsoidalHeight ?: 200.0).toFloat(), fix.time).declination +
            trueNorthInGrid(target.system, here)
    }
    val heading = compass.heading?.let { normalize360(it + correction) }
    val turn = heading?.let { turnAngle(g.azimuth, it) }
    val radius = searchRadius(fix.horizontalAccuracy)
    val arrived = g.distance <= radius
    val age = ((now - fix.receivedAt) / 1000).coerceAtLeast(0)

    Arrow((turn ?: g.azimuth).toFloat(), arrived, turn?.let { "Cel ${directionText(it)}" } ?: "Kierunek względem północy")
    Text(
        distanceText(g.distance),
        style = MaterialTheme.typography.displayMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Text(
        when {
            arrived -> "Jesteś w granicach dokładności telefonu. Szukaj w promieniu ok. $radius m."
            turn != null -> directionText(turn).replaceFirstChar { it.uppercase() }
            else -> "Strzałka pokazuje kierunek względem północy (góra ekranu = północ)."
        },
        style = MaterialTheme.typography.titleMedium,
        color = if (arrived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
    if (age > 5) {
        Text("Pozycja sprzed $age s — czekam na nową.", color = MaterialTheme.colorScheme.error)
    }
    if (!compass.available) {
        Text("Ten telefon nie ma kompasu.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else if (!compass.reliable) {
        Text(
            "Kompas wymaga kalibracji: zatocz telefonem kilka ósemek, z dala od metalu.",
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
    }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val unit = project?.angleUnit ?: AngleUnit.DEG
            Info("Azymut do celu", coarseAngle(g.azimuth, unit))
            heading?.let { Info("Kierunek telefonu", coarseAngle(it, unit)) }
            Info("Na północ (ΔX)", signed(g.dx))
            Info("Na wschód (ΔY)", signed(g.dy))
            Info("Dokładność pozycji", fix.horizontalAccuracy?.let { "± ${formatFixed(it.toDouble(), 1)} m" } ?: "nieznana")
        }
    }
}

/** Dokładność telefonu to metry — dziesiąte części tylko z bliska. */
internal fun distanceText(d: Double): String = when {
    d >= 10_000 -> "${formatFixed(d / 1000, 1)} km"
    d >= 1_000 -> "${formatFixed(d / 1000, 2)} km"
    d >= 30 -> "${formatFixed(d, 0)} m"
    else -> "${formatFixed(d, 1)} m"
}

/** Kompas i pozycja telefonu nie dają części grada ani stopnia. */
private fun coarseAngle(degrees: Double, unit: AngleUnit): String = when (unit) {
    AngleUnit.GRAD -> "${formatFixed(degrees / 0.9, 0)}g"
    AngleUnit.DEG -> "${formatFixed(degrees, 0)}°"
    AngleUnit.RAD -> "${formatFixed(Math.toRadians(degrees), 2)} rad"
}

private fun signed(v: Double) = (if (v > 0) "+" else "") + "${formatFixed(v, 1)} m"

@Composable
private fun Info(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Arrow(degrees: Float, arrived: Boolean, description: String) {
    val color = if (arrived) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
    val ring = if (arrived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.size(220.dp).semantics { contentDescription = description }) {
        val r = size.minDimension / 2
        drawCircle(ring, r - 4.dp.toPx(), style = Stroke((if (arrived) 6 else 2).dp.toPx()))
        rotate(degrees) {
            val c = center
            drawPath(
                Path().apply {
                    moveTo(c.x, c.y - r * 0.78f)
                    lineTo(c.x + r * 0.42f, c.y + r * 0.52f)
                    lineTo(c.x, c.y + r * 0.28f)
                    lineTo(c.x - r * 0.42f, c.y + r * 0.52f)
                    close()
                },
                color,
            )
            drawCircle(color, 4.dp.toPx(), Offset(c.x, c.y - r + 4.dp.toPx()))
        }
    }
}

private fun guideHelp() = CalculatorHelp(
    "Strzałka i odległość prowadzą do punktu projektu albo miejsca z Lokalizatora. Narzędzie pomaga odnaleźć punkt w terenie, np. osnowę lub kamień graniczny. Nie służy do tyczenia.",
    listOf(
        HelpSection(
            "Jak używać",
            listOf(
                "Wybierz punkt i idź tak, by strzałka wskazywała górę ekranu. Telefon można trzymać płasko lub pionowo.",
                "Gdy odległość jest mniejsza niż dokładność pozycji, dalsze podążanie za strzałką nie ma sensu — szukaj w podanym promieniu.",
            ),
        ),
        HelpSection(
            "Obliczenia",
            listOf(
                "= d = √(ΔX² + ΔY²),   A = arctg(ΔY / ΔX)",
                "Kierunek telefonu to azymut magnetyczny z kompasu poprawiony o deklinację i zbieżność południków, więc jest porównywalny z azymutem topograficznym.",
            ),
        ),
        HelpSection(
            "Dokładność",
            listOf(
                "Pozycja z telefonu ma zwykle kilka metrów błędu, a między drzewami i budynkami więcej.",
                "Kompas zakłócają metal, magnesy w etui i linie energetyczne. Po komunikacie o kalibracji zatocz telefonem kilka ósemek.",
                "Pozycja jest używana tylko na telefonie i nie jest nigdzie wysyłana.",
            ),
        ),
    ),
)
