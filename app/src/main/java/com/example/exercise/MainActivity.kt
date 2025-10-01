package com.example.exercise

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    private val viewModel: TrackingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val requestPermissions = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { }

        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                    var asked by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        if (!asked) {
                            asked = true
                            val perms = mutableListOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            )
                            if (Build.VERSION.SDK_INT >= 33) {
                                perms += Manifest.permission.POST_NOTIFICATIONS
                            }
                            requestPermissions.launch(perms.toTypedArray())
                        }
                    }

                    TrackingScreen(
                        state = uiState,
                        onStart = { viewModel.startTracking(this@MainActivity) },
                        onPause = { viewModel.pauseTracking(this@MainActivity) },
                        onResume = { viewModel.resumeTracking(this@MainActivity) },
                        onStop = { viewModel.stopTracking(this@MainActivity) },
                    )
                }
            }
        }
    }
}

@Composable
fun TrackingScreen(
    state: TrackingUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(PaddingValues(24.dp)),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Duration: ${state.formattedDuration}")
        Text(text = "Distance: ${"%.2f".format(state.distanceMeters / 1000.0)} km")
        Text(text = "Pace: ${state.formattedPace}")

        when (state.status) {
            TrackingStatus.Idle -> Button(onClick = onStart) { Text("Start") }
            TrackingStatus.Running -> {
                Button(onClick = onPause) { Text("Pause") }
                Button(onClick = onStop) { Text("Stop") }
            }
            TrackingStatus.Paused -> {
                Button(onClick = onResume) { Text("Resume") }
                Button(onClick = onStop) { Text("Stop") }
            }
        }
    }
}

