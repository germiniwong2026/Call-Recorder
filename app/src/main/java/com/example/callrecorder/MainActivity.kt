package com.example.callrecorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : AppCompatActivity() {

    private val requiredPermissions = mutableListOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.READ_PHONE_STATE
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    private val readyMessage =
        "Active — recording starts automatically for phone calls.\n\n" +
        "For WhatsApp calls, tap the button below once to enable detection " +
        "(this requires turning on Notification Access manually)."

    private val permissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        if (allGranted) {
            startWatcherService()
            findViewById<TextView>(R.id.statusText).text = readyMessage
        } else {
            findViewById<TextView>(R.id.statusText).text =
                "Some permissions were denied. The app cannot detect or record calls without them."
        }
        refreshRecordingsList()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (!hasAllPermissions()) {
            permissionLauncher.launch(requiredPermissions)
        } else {
            startWatcherService()
            findViewById<TextView>(R.id.statusText).text = readyMessage
        }

        findViewById<Button>(R.id.enableWhatsAppButton).setOnClickListener {
            // Notification access can't be requested as a normal runtime
            // permission — the user has to flip it on in this settings screen.
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        refreshRecordingsList()
    }

    override fun onResume() {
        super.onResume()
        refreshRecordingsList()
    }

    private fun startWatcherService() {
        val serviceIntent = Intent(this, CallWatcherService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }

    private fun hasAllPermissions(): Boolean =
        requiredPermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

    private fun refreshRecordingsList() {
        val dir = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "CallRecordings")
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() }
            ?.map { it.name } ?: emptyList()

        val listView = findViewById<ListView>(R.id.recordingsList)
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, files)
    }
}
