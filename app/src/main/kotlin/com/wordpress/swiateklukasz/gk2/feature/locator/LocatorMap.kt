package com.wordpress.swiateklukasz.gk2.feature.locator

import android.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugClient
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import com.wordpress.swiateklukasz.gk2.feature.map.BaseMap
import com.wordpress.swiateklukasz.gk2.feature.map.GeoBounds
import com.wordpress.swiateklukasz.gk2.feature.map.MapSources
import com.wordpress.swiateklukasz.gk2.feature.map.MapViewLifecycle
import com.wordpress.swiateklukasz.gk2.feature.map.attributionText
import com.wordpress.swiateklukasz.gk2.feature.map.boundsOf
import com.wordpress.swiateklukasz.gk2.feature.map.fitCamera
import com.wordpress.swiateklukasz.gk2.feature.map.orthophotoStyleJson
import com.wordpress.swiateklukasz.gk2.feature.map.uldkGeoJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Point

private const val OBJECT_SOURCE = "gk2-locator-object"
private const val OBJECT_FILL = "gk2-locator-fill"
private const val OBJECT_LINE = "gk2-locator-line"
private const val TARGET_SOURCE = "gk2-locator-target"
private const val TARGET_LAYER = "gk2-locator-target-circle"

/** Mapa wyniku: granice obiektu i cel nawigacji (czerwony punkt); przytrzymanie wskazuje własny cel. */
@Composable
fun LocatorMap(result: LocatorResult, target: NavTarget?, onPick: (GeographicCoordinates) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val mapView = remember { MapView(context).apply { onCreate(null) } }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var baseMap by rememberSaveable { mutableStateOf(BaseMap.STREETS) }
    val pick by rememberUpdatedState(onPick)
    MapViewLifecycle(mapView)

    Box(modifier) {
        AndroidView(
            factory = {
                mapView.also { view ->
                    view.getMapAsync { m ->
                        map = m
                        m.uiSettings.isRotateGesturesEnabled = false
                        m.uiSettings.isTiltGesturesEnabled = false
                        // Źródła podaje stale widoczny podpis niżej — logo i przycisk by się z nim nakładały.
                        m.uiSettings.isLogoEnabled = false
                        m.uiSettings.isAttributionEnabled = false
                        m.addOnMapLongClickListener { p ->
                            pick(GeographicCoordinates(p.latitude, p.longitude))
                            true
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        LaunchedEffect(map, baseMap) {
            val m = map ?: return@LaunchedEffect
            style = null
            val builder = when (baseMap) {
                BaseMap.STREETS -> Style.Builder().fromUri(MapSources.STREETS_STYLE)
                BaseMap.ORTHOPHOTO -> Style.Builder().fromJson(orthophotoStyleJson())
            }
            m.setStyle(builder) { style = it }
        }

        // Kamera na wynik — nie czeka na podkład i nie wraca po zmianie podkładu.
        LaunchedEffect(map, result) {
            val m = map ?: return@LaunchedEffect
            val b = withContext(Dispatchers.Default) { result.obj?.let(::boundsOf) }
                ?: result.position?.let { GeoBounds(it.latitude, it.longitude, it.latitude, it.longitude) }
            if (b != null) mapView.post { fitCamera(m, b) }
        }

        LaunchedEffect(style, result) {
            val s = style ?: return@LaunchedEffect
            val geoJson = withContext(Dispatchers.Default) { result.obj?.takeIf { it.polygons.isNotEmpty() }?.let(::uldkGeoJson) }
            listOf(OBJECT_LINE, OBJECT_FILL).forEach { id -> s.getLayer(id)?.let { s.removeLayer(it) } }
            s.getSource(OBJECT_SOURCE)?.let { s.removeSource(it) }
            if (geoJson == null) return@LaunchedEffect
            s.addSource(GeoJsonSource(OBJECT_SOURCE, geoJson))
            val layers = listOf(
                FillLayer(OBJECT_FILL, OBJECT_SOURCE).withProperties(
                    PropertyFactory.fillColor(Color.rgb(255, 193, 7)), PropertyFactory.fillOpacity(0.25f),
                ),
                LineLayer(OBJECT_LINE, OBJECT_SOURCE).withProperties(
                    PropertyFactory.lineColor(Color.rgb(230, 81, 0)), PropertyFactory.lineWidth(3f),
                ),
            )
            layers.forEach { if (s.getLayer(TARGET_LAYER) != null) s.addLayerBelow(it, TARGET_LAYER) else s.addLayer(it) }
        }

        LaunchedEffect(style, target?.position) {
            val s = style ?: return@LaunchedEffect
            s.getLayer(TARGET_LAYER)?.let { s.removeLayer(it) }
            s.getSource(TARGET_SOURCE)?.let { s.removeSource(it) }
            val p = target?.position ?: return@LaunchedEffect
            s.addSource(GeoJsonSource(TARGET_SOURCE, Point.fromLngLat(p.longitude, p.latitude)))
            s.addLayer(
                CircleLayer(TARGET_LAYER, TARGET_SOURCE).withProperties(
                    PropertyFactory.circleRadius(8f),
                    PropertyFactory.circleColor(Color.rgb(211, 47, 47)),
                    PropertyFactory.circleStrokeColor(Color.WHITE),
                    PropertyFactory.circleStrokeWidth(3f),
                ),
            )
        }

        FilterChip(
            selected = baseMap == BaseMap.ORTHOPHOTO,
            onClick = { baseMap = if (baseMap == BaseMap.ORTHOPHOTO) BaseMap.STREETS else BaseMap.ORTHOPHOTO },
            label = { Text("Ortofotomapa") },
            colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        )
        Text(
            attributionText(baseMap, parcels = false, uldk = result.obj != null) + if (result.address != null) " · ${UugClient.ATTRIBUTION}" else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
