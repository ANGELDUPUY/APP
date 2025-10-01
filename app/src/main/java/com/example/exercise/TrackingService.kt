package com.example.exercise

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.example.exercise.data.AppDatabase
import com.example.exercise.data.Workout
import com.example.exercise.data.WorkoutPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.exercise.prefs.UserPreferences
import kotlinx.coroutines.flow.first

class TrackingService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.Main)
    private var locationClient: FusedLocationProviderClient? = null
    private var locationCallback: LocationCallback? = null

    private var lastLocation: Location? = null
    private var distanceMeters: Double = 0.0
    private var isPaused: Boolean = false
    private val path: MutableList<Location> = mutableListOf()

    private val _events = MutableStateFlow(TrackingEvent(0L, 0.0))
    val events = _events.asStateFlow()

    private var tickerJob: Job? = null
    private var startTimestampMs: Long = 0L
    private var pausedOffsetMs: Long = 0L
    private var pauseStartedMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        locationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_PAUSE -> pauseTracking()
            ACTION_RESUME -> resumeTracking()
            ACTION_STOP -> stopTracking()
        }
        return START_STICKY
    }

    private fun startTracking() {
        if (startTimestampMs == 0L) {
            startTimestampMs = System.currentTimeMillis()
        }
        startForeground(NOTIF_ID, buildNotification("Running"))
        startTicker()
        startLocationUpdates()
    }

    private fun pauseTracking() {
        if (isPaused) return
        isPaused = true
        pauseStartedMs = System.currentTimeMillis()
        stopLocationUpdates()
        updateNotification("Paused")
    }

    private fun resumeTracking() {
        if (!isPaused) return
        isPaused = false
        pausedOffsetMs += System.currentTimeMillis() - pauseStartedMs
        startLocationUpdates()
        updateNotification("Running")
    }

    private fun stopTracking() {
        stopLocationUpdates()
        stopTicker()
        val end = System.currentTimeMillis()
        val duration = _events.value.elapsedMs
        val distance = _events.value.distanceMeters
        // persist asynchronously
        serviceScope.launch(Dispatchers.IO) {
            val db = AppDatabase.get(this@TrackingService)
            val workoutId = db.workoutDao().insert(
                Workout(
                    startTimeMs = startTimestampMs,
                    endTimeMs = end,
                    durationMs = duration,
                    distanceMeters = distance,
                )
            )
            if (path.isNotEmpty()) {
                val points = path.map { loc ->
                    WorkoutPoint(
                        workoutId = workoutId,
                        timestampMs = loc.time,
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        altitude = if (loc.hasAltitude()) loc.altitude else null,
                        accuracy = if (loc.hasAccuracy()) loc.accuracy else null,
                    )
                }
                db.workoutPointDao().insertAll(points)
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startTicker() {
        if (tickerJob != null) return
        tickerJob = serviceScope.launch {
            while (true) {
                val elapsed = System.currentTimeMillis() - startTimestampMs - if (isPaused) (System.currentTimeMillis() - pauseStartedMs) else pausedOffsetMs
                _events.value = TrackingEvent(elapsed, distanceMeters)
                ServiceEventsSingleton.emit(_events.value)
                updateNotification("${formatDuration(elapsed)}  ${formatDistance(distanceMeters)}")
                kotlinx.coroutines.delay(1000)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun startLocationUpdates() {
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setWaitForAccurateLocation(false)
            .setMinUpdateDistanceMeters(2f)
            .build()
        if (locationCallback == null) {
            locationCallback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    if (isPaused) return
                    for (loc in result.locations) {
                        lastLocation?.let { last ->
                            val delta = last.distanceTo(loc).toDouble()
                            // basic smoothing against jumps and auto-pause
                            if (delta in 0.5..50.0) {
                                val speedMs = if (loc.hasSpeed()) loc.speed.toDouble() else delta / 2.0
                                serviceScope.launch(Dispatchers.IO) {
                                    val prefs = UserPreferences(this@TrackingService).flow.first()
                                    if (prefs.autoPause && speedMs < prefs.autoPauseSpeedMs) {
                                        // do not accumulate distance when below threshold
                                    } else {
                                        distanceMeters += delta
                                        path.add(loc)
                                        lastLocation = loc
                                    }
                                }
                            }
                        }
                        if (lastLocation == null) {
                            lastLocation = loc
                            path.add(loc)
                        }
                    }
                }
            }
        }
        locationClient?.requestLocationUpdates(req, locationCallback as LocationCallback, mainLooper)
    }

    private fun stopLocationUpdates() {
        locationCallback?.let { cb -> locationClient?.removeLocationUpdates(cb) }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, getString(R.string.notification_channel_name), NotificationManager.IMPORTANCE_LOW)
            channel.description = getString(R.string.notification_channel_desc)
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(content: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )
        val pauseIntent = Intent(this, TrackingService::class.java).apply { action = ACTION_PAUSE }
        val resumeIntent = Intent(this, TrackingService::class.java).apply { action = ACTION_RESUME }
        val stopIntent = Intent(this, TrackingService::class.java).apply { action = ACTION_STOP }
        val pausePi = PendingIntent.getService(this, 1, pauseIntent, PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0))
        val resumePi = PendingIntent.getService(this, 2, resumeIntent, PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0))
        val stopPi = PendingIntent.getService(this, 3, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0))
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(content)
            .setContentIntent(pi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, getString(R.string.action_pause), pausePi)
            .addAction(0, getString(R.string.action_resume), resumePi)
            .addAction(0, getString(R.string.action_stop), stopPi)
            .build()
    }

    private fun updateNotification(content: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(content))
    }

    private fun formatDuration(ms: Long): String {
        val totalSeconds = ms / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) String.format("%d:%02d:%02d", hours, minutes, seconds) else String.format("%02d:%02d", minutes, seconds)
    }

    private fun formatDistance(meters: Double): String {
        return String.format("%.2f km", meters / 1000.0)
    }

    companion object {
        const val CHANNEL_ID = "tracking"
        const val NOTIF_ID = 1001

        const val ACTION_START = "com.example.exercise.action.START"
        const val ACTION_PAUSE = "com.example.exercise.action.PAUSE"
        const val ACTION_RESUME = "com.example.exercise.action.RESUME"
        const val ACTION_STOP = "com.example.exercise.action.STOP"
    }
}

data class TrackingEvent(
    val elapsedMs: Long,
    val distanceMeters: Double,
)

