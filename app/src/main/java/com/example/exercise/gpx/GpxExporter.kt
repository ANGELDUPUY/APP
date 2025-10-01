package com.example.exercise.gpx

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.exercise.data.WorkoutPoint
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GpxExporter {
    fun export(context: Context, workoutId: Long, points: List<WorkoutPoint>): Uri {
        val file = File(context.cacheDir, "workout_${workoutId}.gpx")
        FileOutputStream(file).use { out ->
            out.write(buildGpx(points).toByteArray())
        }
        return FileProvider.getUriForFile(context, "com.example.exercise.fileprovider", file)
    }

    private fun buildGpx(points: List<WorkoutPoint>): String {
        val header = """
            |<?xml version="1.0" encoding="UTF-8"?>
            |<gpx version="1.1" creator="OutdoorExercise" xmlns="http://www.topografix.com/GPX/1/1">
            |  <trk><name>Workout</name><trkseg>
        """.trimMargin()
        val sb = StringBuilder(header)
        val df = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        for (p in points) {
            sb.append("<trkpt lat=\"${p.latitude}\" lon=\"${p.longitude}\">")
            p.altitude?.let { sb.append("<ele>$it</ele>") }
            val time = df.format(Date(p.timestampMs))
            sb.append("<time>$time</time></trkpt>")
        }
        sb.append("</trkseg></trk></gpx>")
        return sb.toString()
    }
}

