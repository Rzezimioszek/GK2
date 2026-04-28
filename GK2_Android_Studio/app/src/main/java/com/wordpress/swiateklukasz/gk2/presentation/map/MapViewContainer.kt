package com.wordpress.swiateklukasz.gk2.presentation.map

import android.graphics.PointF
import java.util.Locale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import com.wordpress.swiateklukasz.gk2.presentation.components.GlassOverlay
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.cos
import kotlin.math.sin

private const val POINTS_SOURCE_ID = "points-source"
private const val POINTS_CIRCLE_LAYER_ID = "points-circle-layer"
private const val POINTS_LABEL_LAYER_ID = "points-label-layer"
private const val GEOMETRY_SOURCE_ID = "geometry-source"
private const val LINES_LAYER_ID = "lines-layer"
private const val CIRCLES_LAYER_ID = "circles-layer"

@Composable
fun MapViewContainer(
    points: List<GeoPoint>,
    visualizationData: VisualizationData = VisualizationData(),
    modifier: Modifier = Modifier,
    styleUrl: String = "https://demotiles.maplibre.org/style.json"
) {
    val context = LocalContext.current
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var selectedPoint by remember { mutableStateOf<GeoPoint?>(null) }
    
    remember {
        MapLibre.getInstance(context)
    }

    val mapView = remember {
        MapView(context).apply {
            getMapAsync { map ->
                mapInstance = map
                
                map.addOnMapClickListener { latLng ->
                    val pointF = map.projection.toScreenLocation(latLng)
                    val features = map.queryRenderedFeatures(pointF, POINTS_CIRCLE_LAYER_ID)
                    
                    if (features.isNotEmpty()) {
                        val name = features[0].getStringProperty("name")
                        selectedPoint = points.find { it.name == name }
                    } else {
                        selectedPoint = null
                    }
                    true
                }

                map.setStyle(styleUrl) { style ->
                    // Main points source
                    val source = GeoJsonSource(POINTS_SOURCE_ID, createFeatureCollection(points))
                    style.addSource(source)
                    
                    // Auxiliary geometry source
                    val geomSource = GeoJsonSource(GEOMETRY_SOURCE_ID, createGeometryCollection(visualizationData))
                    style.addSource(geomSource)

                    // Circles (Fill layer) - semi-transparent
                    val fillLayer = FillLayer(CIRCLES_LAYER_ID, GEOMETRY_SOURCE_ID).apply {
                        setProperties(
                            PropertyFactory.fillColor(GeodeticOrange.toArgb()),
                            PropertyFactory.fillOpacity(0.2f),
                            PropertyFactory.fillOutlineColor(GeodeticOrange.toArgb())
                        )
                        setFilter(org.maplibre.android.style.expressions.Expression.eq(
                            org.maplibre.android.style.expressions.Expression.get("type"), 
                            org.maplibre.android.style.expressions.Expression.literal("circle")
                        ))
                    }
                    style.addLayer(fillLayer)

                    // Lines
                    val lineLayer = LineLayer(LINES_LAYER_ID, GEOMETRY_SOURCE_ID).apply {
                        setProperties(
                            PropertyFactory.lineColor(GeodeticOrange.toArgb()),
                            PropertyFactory.lineWidth(2f),
                            PropertyFactory.lineOpacity(0.6f),
                            PropertyFactory.lineDasharray(arrayOf(2f, 2f))
                        )
                        setFilter(org.maplibre.android.style.expressions.Expression.eq(
                            org.maplibre.android.style.expressions.Expression.get("type"), 
                            org.maplibre.android.style.expressions.Expression.literal("line")
                        ))
                    }
                    style.addLayer(lineLayer)

                    // Points (Dots)
                    val circleLayer = CircleLayer(POINTS_CIRCLE_LAYER_ID, POINTS_SOURCE_ID).apply {
                        setProperties(
                            PropertyFactory.circleRadius(8f),
                            PropertyFactory.circleColor(GeodeticOrange.toArgb()),
                            PropertyFactory.circleStrokeWidth(2f),
                            PropertyFactory.circleStrokeColor("#FFFFFF")
                        )
                    }
                    style.addLayer(circleLayer)

                    // Labels
                    val symbolLayer = SymbolLayer(POINTS_LABEL_LAYER_ID, POINTS_SOURCE_ID).apply {
                        setProperties(
                            PropertyFactory.textField("{name}"),
                            PropertyFactory.textSize(12f),
                            PropertyFactory.textColor(GeodeticOrange.toArgb()),
                            PropertyFactory.textOffset(arrayOf(0f, 1.2f)),
                            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP)
                        )
                    }
                    style.addLayer(symbolLayer)
                    
                    if (points.isNotEmpty()) {
                        zoomToPoints(map, points, animated = false)
                    }
                }
            }
        }
    }

    LaunchedEffect(points, visualizationData) {
        mapInstance?.let { map ->
            map.getStyle { style ->
                val source = style.getSourceAs<GeoJsonSource>(POINTS_SOURCE_ID)
                source?.setGeoJson(createFeatureCollection(points))
                
                val geomSource = style.getSourceAs<GeoJsonSource>(GEOMETRY_SOURCE_ID)
                geomSource?.setGeoJson(createGeometryCollection(visualizationData))
                
                if (points.isNotEmpty()) {
                    zoomToPoints(map, points)
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        // Tooltip (Glassmorphism)
        AnimatedVisibility(
            visible = selectedPoint != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp)
        ) {
            selectedPoint?.let { point ->
                GlassOverlay(
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    Column {
                        Text(
                            text = point.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = GeodeticOrange,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "X: ${String.format(Locale.US, "%.3f", point.x)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Y: ${String.format(Locale.US, "%.3f", point.y)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (points.isNotEmpty()) {
            SmallFloatingActionButton(
                onClick = { mapInstance?.let { zoomToPoints(it, points) } },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                contentColor = GeodeticOrange
            ) {
                Text(
                    text = "📍 WYŚRODKUJ",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun createFeatureCollection(points: List<GeoPoint>): FeatureCollection {
    val features = points.map { geoPoint ->
        val point = Point.fromLngLat(geoPoint.y, geoPoint.x)
        Feature.fromGeometry(point).apply {
            addStringProperty("name", geoPoint.name)
        }
    }
    return FeatureCollection.fromFeatures(features)
}

private fun createGeometryCollection(data: VisualizationData): FeatureCollection {
    val features = mutableListOf<Feature>()

    // Linie (LineString)
    data.lines.forEach { (p1, p2) ->
        val lineString = LineString.fromLngLats(listOf(
            Point.fromLngLat(p1.y, p1.x),
            Point.fromLngLat(p2.y, p2.x)
        ))
        features.add(Feature.fromGeometry(lineString).apply {
            addStringProperty("type", "line")
        })
    }

    // Okręgi (Polygon - 64 punkty)
    data.circles.forEach { (center, radius) ->
        val points = mutableListOf<Point>()
        val steps = 64
        // Uproszczona konwersja promienia (metry na stopnie)
        // 1 stopień szerokości ~= 111132 metrów
        val radiusInDeg = radius / 111132.0
        
        for (i in 0 until steps) {
            val angle = Math.toRadians(i * 360.0 / steps)
            val lat = center.x + radiusInDeg * cos(angle)
            val lng = center.y + (radiusInDeg / cos(Math.toRadians(center.x))) * sin(angle)
            points.add(Point.fromLngLat(lng, lat))
        }
        points.add(points[0]) // Zamknij polygon
        
        val polygon = Polygon.fromLngLats(listOf(points))
        features.add(Feature.fromGeometry(polygon).apply {
            addStringProperty("type", "circle")
        })
    }

    return FeatureCollection.fromFeatures(features)
}

private fun zoomToPoints(map: MapLibreMap, points: List<GeoPoint>, animated: Boolean = true) {
    if (points.isEmpty()) return
    
    val minLat = points.minOf { it.x }
    val maxLat = points.maxOf { it.x }
    val minLng = points.minOf { it.y }
    val maxLng = points.maxOf { it.y }

    val bounds = LatLngBounds.Builder()
        .include(LatLng(maxLat, minLng))
        .include(LatLng(minLat, maxLng))
        .build()

    val cameraUpdate = CameraUpdateFactory.newLatLngBounds(bounds, 150)
    
    if (animated) {
        map.easeCamera(cameraUpdate, 1500)
    } else {
        map.moveCamera(cameraUpdate)
    }
}
