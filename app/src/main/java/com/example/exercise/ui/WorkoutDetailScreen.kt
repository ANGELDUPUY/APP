package com.example.exercise.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.exercise.data.AppDatabase
import com.example.exercise.data.WorkoutPoint
import com.example.exercise.gpx.GpxExporter
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng

@Composable
fun WorkoutDetailScreen(workoutId: Long) {
    val context = LocalContext.current
    val pointsState = remember { mutableStateOf<List<WorkoutPoint>>(emptyList()) }

    LaunchedEffect(workoutId) {
        AppDatabase.get(context).workoutPointDao().observeForWorkout(workoutId).collect { pts ->
            pointsState.value = pts
        }
    }

    val latLngs = pointsState.value.map { LatLng(it.latitude, it.longitude) }
    val cameraState = rememberCameraPositionState {
        if (latLngs.isNotEmpty()) {
            position = CameraPosition.fromLatLngZoom(latLngs.first(), 15f)
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(PaddingValues(16.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Workout Route", style = MaterialTheme.typography.titleLarge)
            GoogleMap(
                modifier = Modifier.weight(1f),
                cameraPositionState = cameraState,
                uiSettings = MapUiSettings(myLocationButtonEnabled = false, zoomControlsEnabled = false)
            ) {
                if (latLngs.isNotEmpty()) {
                    Polyline(points = latLngs)
                }
            }
            Button(onClick = {
                val uri = GpxExporter.export(context, workoutId, pointsState.value)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/gpx+xml"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share GPX"))
            }) {
                Text("Share GPX")
            }
        }
    }
}

