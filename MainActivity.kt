package com.alamin.promax

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var editToken: EditText
    private lateinit var editChatId: EditText
    private lateinit var editInterval: EditText
    private lateinit var btnToggle: Button
    private lateinit var txtStatus: TextView

    private val permissionRequestCode = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("apm_prefs", MODE_PRIVATE)
        editToken = findViewById(R.id.editToken)
        editChatId = findViewById(R.id.editChatId)
        editInterval = findViewById(R.id.editInterval)
        btnToggle = findViewById(R.id.btnToggle)
        txtStatus = findViewById(R.id.txtStatus)

        editToken.setText(prefs.getString("token", ""))
        editChatId.setText(prefs.getString("chat_id", ""))
        editInterval.setText(prefs.getInt("interval_sec", 60).toString())

        val running = prefs.getBoolean("running", false)
        updateButtonLabel(running)

        btnToggle.setOnClickListener {
            if (prefs.getBoolean("running", false)) {
                stopService(Intent(this, LocationForegroundService::class.java))
                prefs.edit().putBoolean("running", false).apply()
                updateButtonLabel(false)
                txtStatus.text = "Stopped"
            } else {
                saveSettings()
                requestPermissionsThenStart()
            }
        }
    }

    private fun saveSettings() {
        val interval = editInterval.text.toString().toIntOrNull()?.coerceAtLeast(10) ?: 60
        prefs.edit()
            .putString("token", editToken.text.toString().trim())
            .putString("chat_id", editChatId.text.toString().trim())
            .putInt("interval_sec", interval)
            .apply()
    }

    private fun requestPermissionsThenStart() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), permissionRequestCode)
        } else {
            startSharing()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionRequestCode) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                startSharing()
            } else {
                txtStatus.text = "Location permission is required to share location."
            }
        }
    }

    private fun startSharing() {
        val intent = Intent(this, LocationForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        prefs.edit().putBoolean("running", true).apply()
        updateButtonLabel(true)
        txtStatus.text = "Sharing location every ${prefs.getInt("interval_sec", 60)}s"
    }

    private fun updateButtonLabel(running: Boolean) {
        btnToggle.text = if (running) "Stop sharing location" else "Start sharing location"
    }
}
