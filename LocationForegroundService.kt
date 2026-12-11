package com.alamin.promax

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Runs in the foreground only. Android requires a visible, non-dismissible
 * notification for the entire time a foreground location service is active,
 * so this can never track silently — the phone's user always sees it's on.
 */
class LocationForegroundService : Service() {

    private lateinit var prefs: SharedPreferences
    private lateinit var fusedClient: FusedLocationProviderClient
    private val http = OkHttpClient()
    private val handler = Handler(Looper.getMainLooper())
    private var lastLat: Double? = null
    private var lastLon: Double? = null

    private val channelId = "apm_location_channel"
    private val notifId = 42

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let {
                lastLat = it.latitude
                lastLon = it.longitude
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences("apm_prefs", MODE_PRIVATE)
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(notifId, buildNotification())
        startLocationUpdates()
        scheduleUpload()
        return START_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setContentIntent(pending)
            .build()
    }

    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 30_000L
        ).build()
        try {
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            // Permission was revoked after the service started; stop cleanly.
            stopSelf()
        }
    }

    private fun scheduleUpload() {
        val intervalMs = (prefs.getInt("interval_sec", 60).coerceAtLeast(10)) * 1000L
        handler.postDelayed(object : Runnable {
            override fun run() {
                uploadLocation()
                handler.postDelayed(this, intervalMs)
            }
        }, 3000L)
    }

    private fun uploadLocation() {
        val lat = lastLat ?: return
        val lon = lastLon ?: return
        val token = prefs.getString("token", null) ?: return
        val chatId = prefs.getString("chat_id", null) ?: return

        val url = "https://api.telegram.org/bot$token/sendLocation" +
            "?chat_id=$chatId&latitude=$lat&longitude=$lon"
        val request = Request.Builder().url(url).build()
        http.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) { /* retry next tick */ }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.close()
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        fusedClient.removeLocationUpdates(locationCallback)
        handler.removeCallbacksAndMessages(null)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
