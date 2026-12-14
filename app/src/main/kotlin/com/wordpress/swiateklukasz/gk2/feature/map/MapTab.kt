package com.wordpress.swiateklukasz.gk2.feature.map

import android.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.CoordinateTextStyle
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet

private const val POINTS_SOURCE = "gk2-points"
private const val POINTS_LAYER = "gk2-points-circles"
private const val LABELS_LAYER = "gk2-points-labels"
private const val PARCELS_SOURCE = "gk2-parcels"
private const val PARCELS_LAYER = "gk2-parcels"

/**
 * Mapa punktów projektu na podkładzie (OpenFreeMap / ortofotomapa GUGiK) z opcjonalną
 * nakładką działek ewidencyjnych. Wymaga ustawionego układu współrzędnych projektu.
 */
@Composable
fun MapTab(points: List<Point>, coordinateSystem: CoordinateSystem?, precision: Int, onOpenSettings: () -> Unit) {
    if (coordinateSystem == null) {
        NoCoordinateSystem(points, onOpenSettings)
        return
    }
    val bounds = remember(points, coordinateSystem) { boundsOf(points, coordinateSystem) }
    if (bounds != null && !looksLikePoland(bounds)) {
        Message(
            "Punkty wypadają poza Polską w układzie ${coordinateSystem.label}. " +
                "Sprawdź układ współrzędnych w ustawieniach projektu.",
            "Ustawienia projektu", onOpenSettings,
        )
        return
    }

    var baseMap by rememberSaveable { mutableStateOf(BaseMap.STREETS) }
    var parcels by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var cameraFitted by rememberSaveable { mutableStateOf(false) }
    var zoom by remember { mutableStateOf(0.0) }
    val geoJson = remember(points, coordinateSystem) { pointsGeoJson(points, coordinateSystem) }
    val currentBounds by rememberUpdatedState(bounds)
    val labelColor = MaterialTheme.colorScheme.primary

    val context = LocalContext.current
    val mapView = remember { MapView(context).apply { onCreate(null) } }
    MapViewLifecycle(mapView)

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                mapView.also { view ->
                    view.getMapAsync { m ->
                        map = m
                        m.uiSettings.isRotateGesturesEnabled = false // północ zawsze u góry — jak na szkicu
                        m.uiSettings.isTiltGesturesEnabled = false
                        m.addOnCameraIdleListener { zoom = m.cameraPosition.zoom }
                        m.addOnMapClickListener { latLng ->
                            val screen = m.projection.toScreenLocation(latLng)
                            val hit = m.queryRenderedFeatures(screen, POINTS_LAYER).firstOrNull()
                            selectedId = hit?.getNumberProperty("id")?.toLong()
                            hit != null
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Styl (podkład) — przy zmianie ładujemy od nowa i dokładamy nasze warstwy.
        LaunchedEffect(map, baseMap) {
            val m = map ?: return@LaunchedEffect
            style = null
            val builder = when (baseMap) {
                BaseMap.STREETS -> Style.Builder().fromUri(MapSources.STREETS_STYLE)
                BaseMap.ORTHOPHOTO -> Style.Builder().fromJson(orthophotoStyleJson())
            }
            m.setStyle(builder) { loaded -> style = loaded }
        }

        // Nakładka działek i punkty — po załadowaniu stylu i przy zmianie danych.
        LaunchedEffect(style, parcels, geoJson) {
            val s = style ?: return@LaunchedEffect
            s.getLayer(PARCELS_LAYER)?.let { s.removeLayer(it) }
            s.getSource(PARCELS_SOURCE)?.let { s.removeSource(it) }
            if (parcels) {
                val tiles = TileSet("2.2.0", MapSources.PARCELS_WMS).apply {
                    attribution = "Działki © GUGiK (KIEG)"
                    minZoom = MapSources.PARCELS_MIN_ZOOM
                }
                s.addSource(RasterSource(PARCELS_SOURCE, tiles, 512))
                s.addLayer(RasterLayer(PARCELS_LAYER, PARCELS_SOURCE).withProperties(PropertyFactory.rasterOpacity(0.9f)))
            }
            val source = s.getSourceAs<GeoJsonSource>(POINTS_SOURCE)
            if (source == null) {
                s.addSource(GeoJsonSource(POINTS_SOURCE, geoJson))
                s.addLayer(
                    CircleLayer(POINTS_LAYER, POINTS_SOURCE).withProperties(
                        PropertyFactory.circleRadius(6f),
                        PropertyFactory.circleColor(
                            Expression.switchCase(
                                Expression.get("control"), Expression.color(Color.rgb(0, 121, 107)),
                                Expression.color(Color.rgb(196, 78, 0)),
                            ),
                        ),
                        PropertyFactory.circleStrokeColor(Color.WHITE),
                        PropertyFactory.circleStrokeWidth(2f),
                    ),
                )
                s.addLayer(
                    SymbolLayer(LABELS_LAYER, POINTS_SOURCE).withProperties(
                        PropertyFactory.textField(Expression.get("name")),
                        PropertyFactory.textFont(arrayOf(MapSources.LABEL_FONT)),
                        PropertyFactory.textSize(13f),
                        PropertyFactory.textOffset(arrayOf(0.9f, -0.9f)),
                        PropertyFactory.textAnchor("left"),
                        PropertyFactory.textColor(Color.BLACK),
                        PropertyFactory.textHaloColor(Color.WHITE),
                        PropertyFactory.textHaloWidth(2f),
                        PropertyFactory.textAllowOverlap(false),
                    ),
                )
            } else {
                source.setGeoJson(geoJson)
                // Warstwy punktów zawsze na wierzchu (nad nakładką działek).
                s.getLayer(POINTS_LAYER)?.let { s.removeLayer(it); s.addLayer(it) }
                s.getLayer(LABELS_LAYER)?.let { s.removeLayer(it); s.addLayer(it) }
            }
            if (!cameraFitted) {
                currentBounds?.let { fitCamera(map ?: return@let, it) }
                cameraFitted = true
            }
        }

        Row(
            Modifier.align(Alignment.TopStart).fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BaseMap.entries.forEach { option ->
                FilterChip(
                    selected = baseMap == option,
                    onClick = { baseMap = option },
                    label = { Text(option.label) },
                    leadingIcon = if (baseMap == option) { { Icon(Icons.Default.Check, null) } } else null,
                    colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surface),
                )
            }
            FilterChip(
                selected = parcels,
                onClick = { parcels = !parcels },
                label = { Text("Działki") },
                leadingIcon = if (parcels) { { Icon(Icons.Default.Check, null) } } else null,
                colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        }

        // Własny, zawsze widoczny podpis źródeł (okno atrybucji MapLibre nie pokazuje źródeł ze stylu JSON).
        Text(
            attributionText(baseMap, parcels),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )

        Column(Modifier.align(Alignment.BottomEnd).padding(12.dp), horizontalAlignment = Alignment.End) {
            if (bounds != null) {
                SmallFloatingActionButton(onClick = { map?.let { fitCamera(it, bounds) } }) {
                    Icon(Icons.Default.Place, contentDescription = "Pokaż wszystkie punkty")
                }
            }
        }

        val selected = points.firstOrNull { it.id == selectedId }
        if (selected != null) {
            // Odstęp od dołu: nie zasłaniamy logo i atrybucji źródeł mapy (wymóg licencji OSM/GUGiK).
            SelectedPointCard(
                selected, coordinateSystem, precision,
                Modifier.align(Alignment.BottomStart).padding(start = 12.dp, end = 72.dp, bottom = 40.dp),
            ) {
                selectedId = null
            }
        }
        if (parcels && zoom < MapSources.PARCELS_MIN_ZOOM) {
            Text(
                "Przybliż mapę, aby zobaczyć działki",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
            )
        }
    }
}

/** Podpis źródeł danych mapy — wymagany przez licencje OpenStreetMap (ODbL) i warunki GUGiK. */
internal fun attributionText(baseMap: BaseMap, parcels: Boolean): String = buildList {
    when (baseMap) {
        BaseMap.STREETS -> add("© OpenStreetMap, OpenFreeMap")
        BaseMap.ORTHOPHOTO -> add("Ortofotomapa © GUGiK")
    }
    if (parcels) add("Działki © GUGiK")
}.joinToString(" · ")

private fun fitCamera(map: MapLibreMap, b: GeoBounds) {
    if (b.north - b.south < 1e-6 && b.east - b.west < 1e-6) {
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(b.south, b.west), 17.0))
        return
    }
    val bounds = LatLngBounds.Builder().include(LatLng(b.south, b.west)).include(LatLng(b.north, b.east)).build()
    map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 120))
    if (map.cameraPosition.zoom > 19) map.moveCamera(CameraUpdateFactory.zoomTo(19.0))
}

@Composable
private fun SelectedPointCard(point: Point, system: CoordinateSystem, precision: Int, modifier: Modifier, onClose: () -> Unit) {
    val g = remember(point, system) { system.toGeographic(Coordinates(point.x, point.y)) }
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 12.dp, end = 4.dp)) {
            Column {
                Text(point.name + (point.code?.let { "  ·  $it" } ?: ""), style = MaterialTheme.typography.titleMedium)
                Text("X ${formatFixed(point.x, precision)}  Y ${formatFixed(point.y, precision)}", style = CoordinateTextStyle)
                Text(
                    "φ ${formatFixed(g.latitude, 7)}°  λ ${formatFixed(g.longitude, 7)}°",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Zamknij") }
        }
    }
}

@Composable
private fun NoCoordinateSystem(points: List<Point>, onOpenSettings: () -> Unit) {
    val guess = remember(points) { CoordinateSystem.guess(points.map { Coordinates(it.x, it.y) }) }
    Message(
        "Mapa wymaga układu współrzędnych projektu (PL-2000 lub PL-1992). Projekt jest teraz w układzie lokalnym." +
            (guess?.let { "\n\nWspółrzędne punktów wyglądają na: ${it.label}." } ?: ""),
        "Ustaw układ współrzędnych", onOpenSettings,
    )
}

@Composable
private fun Message(text: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onAction, modifier = Modifier.padding(top = 16.dp)) { Text(action) }
    }
}

/** Przekazuje cykl życia ekranu do MapView (wymaga tego MapLibre). */
@Composable
private fun MapViewLifecycle(mapView: MapView) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        // Ekran mógł już być wznowiony, gdy mapa powstała (zmiana karty).
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStart()
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            owner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
}
