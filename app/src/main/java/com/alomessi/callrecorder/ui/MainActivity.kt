package com.alomessi.callrecorder.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.alomessi.callrecorder.databinding.ActivityMainBinding
import com.alomessi.callrecorder.model.RecordingItem
import com.alomessi.callrecorder.service.CallMonitorService
import com.alomessi.callrecorder.util.FileUtils
import com.alomessi.callrecorder.util.Prefs
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: Prefs
    private lateinit var adapter: RecordingAdapter

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val denied = it.filterValues { granted -> !granted }.keys
        if (denied.isEmpty()) {
            toast("All needed permissions granted")
        } else {
            toast("Some permissions were denied: ${denied.joinToString()}")
        }
    }

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val status = intent?.getStringExtra(CallMonitorService.EXTRA_STATUS) ?: return
            binding.txtStatus.text = status
            loadRecordings()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = Prefs(this)
        setupAudioSourceSpinner()
        setupRecycler()
        restoreUiState()
        setupActions()
        loadRecordings()
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(CallMonitorService.ACTION_STATUS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(statusReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(statusReceiver, filter)
        }
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(statusReceiver)
    }

    private fun setupAudioSourceSpinner() {
        val sources = listOf("MIC", "VOICE_RECOGNITION", "VOICE_COMMUNICATION", "VOICE_CALL", "CAMCORDER")
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sources)
        binding.spinnerAudioSource.adapter = spinnerAdapter
    }

    private fun setupRecycler() {
        adapter = RecordingAdapter(
            onPlay = { playRecording(it) },
            onShare = { shareRecording(it) },
            onDelete = { deleteRecording(it) }
        )
        binding.recyclerRecordings.layoutManager = LinearLayoutManager(this)
        binding.recyclerRecordings.adapter = adapter
    }

    private fun restoreUiState() {
        binding.switchAutoRecord.isChecked = prefs.autoRecord
        val sources = (0 until binding.spinnerAudioSource.count).map { binding.spinnerAudioSource.getItemAtPosition(it).toString() }
        val selectedIndex = sources.indexOf(prefs.audioSource).takeIf { it >= 0 } ?: 0
        binding.spinnerAudioSource.setSelection(selectedIndex)
        binding.txtStatus.text = if (prefs.serviceEnabled) "Status: monitoring" else getString(com.alomessi.callrecorder.R.string.status_idle)
    }

    private fun setupActions() {
        binding.switchAutoRecord.setOnCheckedChangeListener { _, checked ->
            prefs.autoRecord = checked
        }

        binding.spinnerAudioSource.onItemSelectedListener = SimpleItemSelectedListener { selected ->
            prefs.audioSource = selected
        }

        binding.btnGrantPermissions.setOnClickListener {
            requestAllNeededPermissions()
        }

        binding.btnBattery.setOnClickListener {
            openBatteryOptimizationSettings()
        }

        binding.btnStart.setOnClickListener {
            if (!hasCorePermissions()) {
                requestAllNeededPermissions()
                return@setOnClickListener
            }
            val intent = Intent(this, CallMonitorService::class.java).apply {
                action = CallMonitorService.ACTION_START
            }
            ContextCompat.startForegroundService(this, intent)
            binding.txtStatus.text = "Status: starting service"
        }

        binding.btnStop.setOnClickListener {
            val intent = Intent(this, CallMonitorService::class.java).apply {
                action = CallMonitorService.ACTION_STOP
            }
            startService(intent)
        }
    }

    private fun requestAllNeededPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_PHONE_STATE,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions += Manifest.permission.POST_NOTIFICATIONS
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    private fun hasCorePermissions(): Boolean {
        val basePermissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            basePermissions += Manifest.permission.POST_NOTIFICATIONS
        }
        return basePermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun loadRecordings() {
        val dir = File(filesDir, "recordings")
        val items = dir.listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?.map {
                RecordingItem(
                    file = it,
                    title = it.name,
                    meta = "${FileUtils.formatDate(it.lastModified())} • ${FileUtils.formatSize(it.length())}"
                )
            }
            ?: emptyList()
        adapter.submitList(items)
    }

    private fun playRecording(item: RecordingItem) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", item.file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "audio/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Play recording"))
    }

    private fun shareRecording(item: RecordingItem) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", item.file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share recording"))
    }

    private fun deleteRecording(item: RecordingItem) {
        if (item.file.delete()) {
            toast("Recording deleted")
            loadRecordings()
        } else {
            toast("Could not delete file")
        }
    }

    private fun openBatteryOptimizationSettings() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !powerManager.isIgnoringBatteryOptimizations(packageName)) {
                startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                )
            } else {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
