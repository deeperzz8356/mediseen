package com.mediseen.app.activity

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import java.time.Instant
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.mediseen.app.MainActivity
import com.mediseen.app.R

class StepTrackingService : Service(), SensorEventListener {
    private lateinit var manager: SensorManager
    private lateinit var store: StepStore
    private var registered = false
    override fun onCreate() {
        super.onCreate()
        manager = getSystemService(SENSOR_SERVICE) as SensorManager
        store = StepStore(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("daily_steps", "Step tracking", NotificationManager.IMPORTANCE_LOW))
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "pause") {
            store.prefs.edit().putBoolean("tracking_paused", true).apply()
            stopSelf()
            return START_NOT_STICKY
        }
        if (store.prefs.getBoolean("tracking_paused", false) ||
            (Build.VERSION.SDK_INT >= 29 && ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED)) {
            stopSelf()
            return START_NOT_STICKY
        }
        val sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensor == null) { stopSelf(); return START_NOT_STICKY }
        try {
            ServiceCompat.startForeground(this, 701, notification(store.today()),
                if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0)
            if (!registered) registered = manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            if (!registered) { stopSelf(); return START_NOT_STICKY }
        } catch (_: SecurityException) { stopSelf(); return START_NOT_STICKY }
        return START_STICKY
    }
    private fun notification(count: Int): android.app.Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val pause = PendingIntent.getService(this, 1, Intent(this, StepTrackingService::class.java).setAction("pause"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, "daily_steps")
            .setSmallIcon(R.drawable.ic_steps).setContentTitle("MediSeen step tracking")
            .setContentText("$count of ${store.goal()} steps today · Counting automatically")
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(0, "Pause", pause).build()
    }
    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_STEP_COUNTER) return
        store.record(event.values[0].toInt(), Instant.now().minusNanos((SystemClock.elapsedRealtimeNanos() - event.timestamp).coerceAtLeast(0)))
        val count = store.display()
        // Updating the existing foreground notification does not require a new permission prompt.
        getSystemService(NotificationManager::class.java).notify(701, notification(count))
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    override fun onDestroy() { manager.unregisterListener(this); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
