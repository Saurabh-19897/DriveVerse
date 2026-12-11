package com.driveverse.app.core.ui.map

import android.os.Bundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.driveverse.app.BuildConfig
import com.driveverse.app.R
import com.driveverse.app.core.domain.routing.GeoPoint
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.annotations.PolylineOptions
import android.graphics.Color as AndroidColor

data class MapCamera(val center: GeoPoint = GeoPoint(0.0, 0.0), val zoom: Double = 2.0)

data class MapMarker(val point: GeoPoint, val title: String, val snippet: String? = null)

enum class MapLoadState {
    LOADING,
    READY,
    ERROR,
}

@Composable
fun DriveVerseMap(
    modifier: Modifier = Modifier,
    styleUrl: String = BuildConfig.MAP_STYLE_URL,
    camera: MapCamera = MapCamera(),
    markers: List<MapMarker> = emptyList(),
    route: List<GeoPoint> = emptyList(),
    onStateChanged: (MapLoadState) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestStateCallback by rememberUpdatedState(onStateChanged)
    val mapView = remember(context) {
        MapLibre.getInstance(context)
        MapView(context)
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var state by remember { mutableStateOf(MapLoadState.LOADING) }
    var retryNumber by remember { mutableIntStateOf(0) }

    DisposableEffect(mapView, lifecycle) {
        mapView.onCreate(Bundle())
        var started = false
        var resumed = false
        var destroyed = false
        fun releaseMapView() {
            if (destroyed) return
            if (resumed) {
                mapView.onPause()
                resumed = false
            }
            if (started) {
                mapView.onStop()
                started = false
            }
            mapView.onDestroy()
            destroyed = true
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!started && !destroyed) {
                    mapView.onStart()
                    started = true
                }
                Lifecycle.Event.ON_RESUME -> if (!resumed && !destroyed) {
                    mapView.onResume()
                    resumed = true
                }
                Lifecycle.Event.ON_PAUSE -> if (resumed && !destroyed) {
                    mapView.onPause()
                    resumed = false
                }
                Lifecycle.Event.ON_STOP -> if (started && !destroyed) {
                    mapView.onStop()
                    started = false
                }
                Lifecycle.Event.ON_DESTROY -> releaseMapView()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        mapView.getMapAsync { readyMap -> map = readyMap }
        onDispose {
            lifecycle.removeObserver(observer)
            releaseMapView()
        }
    }

    LaunchedEffect(map, styleUrl, retryNumber) {
        val readyMap = map ?: return@LaunchedEffect
        state = MapLoadState.LOADING
        latestStateCallback(state)
        try {
            readyMap.setStyle(styleUrl) {
                state = MapLoadState.READY
                latestStateCallback(state)
            }
        } catch (_: Exception) {
            state = MapLoadState.ERROR
            latestStateCallback(state)
        }
        delay(25_000)
        if (state == MapLoadState.LOADING) {
            state = MapLoadState.ERROR
            latestStateCallback(state)
        }
    }

    LaunchedEffect(map, state, camera, markers, route) {
        val readyMap = map ?: return@LaunchedEffect
        if (state != MapLoadState.READY) return@LaunchedEffect
        val target = camera.center
        readyMap.moveCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(LatLng(target.latitude, target.longitude))
                    .zoom(camera.zoom)
                    .build(),
            ),
        )
        readyMap.clear()
        markers.forEach { marker ->
            readyMap.addMarker(
                MarkerOptions()
                    .position(LatLng(marker.point.latitude, marker.point.longitude))
                    .title(marker.title)
                    .snippet(marker.snippet),
            )
        }
        if (route.size >= 2) {
            readyMap.addPolyline(
                PolylineOptions()
                    .addAll(route.map { LatLng(it.latitude, it.longitude) })
                    .color(AndroidColor.BLUE)
                    .width(5f),
            )
        }
    }

    Box(modifier = modifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        when (state) {
            MapLoadState.LOADING -> Surface(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.map_loading), modifier = Modifier.padding(top = 12.dp))
                }
            }
            MapLoadState.ERROR -> Surface(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.map_unavailable))
                    Button(onClick = { retryNumber += 1 }) { Text(stringResource(R.string.map_retry)) }
                }
            }
            MapLoadState.READY -> Unit
        }
        Text(
            text = stringResource(R.string.map_attribution),
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
