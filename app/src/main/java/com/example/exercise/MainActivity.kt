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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.DirectionsRun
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.exercise.data.AppDatabase
import com.example.exercise.data.Workout
import com.example.exercise.ui.WorkoutDetailScreen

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
                    val nav = rememberNavController()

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
                            if (Build.VERSION.SDK_INT >= 29) {
                                // Background location asked separately by platform, this triggers settings flow.
                                // We include it in the request to hint users; final grant may require Settings.
                                perms += Manifest.permission.ACCESS_BACKGROUND_LOCATION
                            }
                            requestPermissions.launch(perms.toTypedArray())
                        }
                    }

                    Scaffold(
                        topBar = { TopAppBar(title = { Text("OutdoorExercise") }) },
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = nav.currentDestination?.route == "track",
                                    onClick = { nav.navigate("track") },
                                    icon = { Icon(Icons.Default.DirectionsRun, contentDescription = null) },
                                    label = { Text("Track") }
                                )
                                NavigationBarItem(
                                    selected = nav.currentDestination?.route == "history",
                                    onClick = { nav.navigate("history") },
                                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                                    label = { Text("History") }
                                )
                                NavigationBarItem(
                                    selected = nav.currentDestination?.route == "settings",
                                    onClick = { nav.navigate("settings") },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    label = { Text("Settings") }
                                )
                            }
                        }
                    ) { padding ->
                        NavHost(navController = nav, startDestination = "track", modifier = Modifier.padding(padding)) {
                            composable("track") {
                                TrackingScreen(
                                    state = uiState,
                                    onStart = { viewModel.startTracking(this@MainActivity) },
                                    onPause = { viewModel.pauseTracking(this@MainActivity) },
                                    onResume = { viewModel.resumeTracking(this@MainActivity) },
                                    onStop = { viewModel.stopTracking(this@MainActivity) },
                                )
                            }
                            composable("history") {
                                val ctx = this@MainActivity
                                val workouts = remember { mutableStateOf<List<Workout>>(emptyList()) }
                                LaunchedEffect(Unit) {
                                    AppDatabase.get(ctx).workoutDao().observeAll().collect { list ->
                                        workouts.value = list
                                    }
                                }
                                HistoryScreen(workouts = workouts.value) { id ->
                                    nav.navigate("detail/$id")
                                }
                            }
                            composable("detail/{id}") { backStackEntry ->
                                val idStr = backStackEntry.arguments?.getString("id")
                                val id = idStr?.toLongOrNull()
                                if (id != null) {
                                    WorkoutDetailScreen(workoutId = id)
                                } else {
                                    Text("Invalid workout id")
                                }
                            }
                            composable("settings") {
                                SettingsScreen()
                            }
                        }
                    }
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

@Composable
fun HistoryScreen(workouts: List<Workout>, onSelect: (Long) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(PaddingValues(24.dp)),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text("Workout History", style = MaterialTheme.typography.titleLarge)
        if (workouts.isEmpty()) {
            Text("No workouts yet")
        } else {
            for (w in workouts) {
                androidx.compose.material3.OutlinedButton(onClick = { onSelect(w.id) }) {
                    Text("${formatDate(w.startTimeMs)} • ${formatDuration(w.durationMs)} • ${String.format("%.2f km", w.distanceMeters/1000.0)}")
                }
            }
        }
    }
}

private fun formatDate(ms: Long): String {
    val df = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
    return df.format(java.util.Date(ms))
}

