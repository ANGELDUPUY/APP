package com.example.exercise

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class TrackingStatus { Idle, Running, Paused }

data class TrackingUiState(
    val status: TrackingStatus = TrackingStatus.Idle,
    val elapsedMs: Long = 0L,
    val distanceMeters: Double = 0.0,
) {
    val formattedDuration: String
        get() {
            val totalSeconds = elapsedMs / 1000
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            return if (hours > 0) String.format("%d:%02d:%02d", hours, minutes, seconds) else String.format("%02d:%02d", minutes, seconds)
        }

    val formattedPace: String
        get() {
            val km = distanceMeters / 1000.0
            if (km <= 0.001) return "--:-- /km"
            val secPerKm = (elapsedMs / 1000.0) / km
            val minutes = (secPerKm / 60.0).toInt()
            val seconds = (secPerKm % 60.0).toInt()
            return String.format("%d:%02d /km", minutes, seconds)
        }
}

class TrackingViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(TrackingUiState())
    val uiState: StateFlow<TrackingUiState> = _uiState.asStateFlow()

    fun startTracking(context: Context) {
        context.startForegroundService(Intent(context, TrackingService::class.java).apply {
            action = TrackingService.ACTION_START
        })
        _uiState.value = _uiState.value.copy(status = TrackingStatus.Running)
        observeService(context)
    }

    fun pauseTracking(context: Context) {
        context.startService(Intent(context, TrackingService::class.java).apply { action = TrackingService.ACTION_PAUSE })
        _uiState.value = _uiState.value.copy(status = TrackingStatus.Paused)
    }

    fun resumeTracking(context: Context) {
        context.startService(Intent(context, TrackingService::class.java).apply { action = TrackingService.ACTION_RESUME })
        _uiState.value = _uiState.value.copy(status = TrackingStatus.Running)
    }

    fun stopTracking(context: Context) {
        context.startService(Intent(context, TrackingService::class.java).apply { action = TrackingService.ACTION_STOP })
        _uiState.value = TrackingUiState(TrackingStatus.Idle, 0, 0.0)
    }

    private fun observeService(context: Context) {
        // In a production app, use a bound service or DataStore/Room, or Broadcasts.
        // Here, we simulate observation via a process-wide singleton reference.
        val app = context.applicationContext as android.app.Application
        val serviceRef = ServiceEventsSingleton
        viewModelScope.launch {
            serviceRef.events.collect { event ->
                _uiState.value = _uiState.value.copy(
                    elapsedMs = event.elapsedMs,
                    distanceMeters = event.distanceMeters,
                )
            }
        }
    }
}

object ServiceEventsSingleton {
    private val _events = MutableStateFlow(TrackingEvent(0, 0.0))
    val events = _events.asStateFlow()

    fun emit(event: TrackingEvent) { _events.value = event }
}

