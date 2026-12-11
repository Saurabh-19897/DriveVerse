package com.driveverse.app.core.ui.map

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.driveverse.app.R
import com.driveverse.app.core.domain.routing.GeoPoint

@Composable
fun MapVerificationScreen() {
    MaterialTheme {
        Column(Modifier.fillMaxSize()) {
            Text(stringResource(R.string.map_demo_location), style = MaterialTheme.typography.bodySmall)
            DriveVerseMap(
                modifier = Modifier.weight(1f),
                camera = MapCamera(center = GeoPoint(0.0, 0.0), zoom = 3.0),
                markers = listOf(MapMarker(GeoPoint(0.0, 0.0), "Synthetic demo point")),
                route = listOf(GeoPoint(0.0, 0.0), GeoPoint(1.0, 1.0)),
            )
        }
    }
}
