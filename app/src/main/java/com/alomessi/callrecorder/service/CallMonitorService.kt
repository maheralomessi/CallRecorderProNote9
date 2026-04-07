package com.alomessi.callrecorder.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.alomessi.callrecorder.R
import com.alomessi.callrecorder.ui.MainActivity
import com.alomessi.callrecorder.util.Prefs
import com.alomessi.callrecorder.util.RecorderManager

class CallMonitorService : Service() {

    private lateinit var telephonyManager: TelephonyManager
    private lateinit var prefs: Prefs
    private lateinit var recorderManager: RecorderManager
    private var lastState: Int = TelephonyManager.CALL_STATE_IDLE

    private val phoneStateListener = object : PhoneStateListener() {
        override fun onCallStateChanged(state: Int, phoneNumber: String?) {
            handleCallState(state)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        recorderManager = RecorderManager(this)
        telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        when (action) {
            ACTION_START -> startMonitor()
            ACTION_STOP -> stopMonitor()
        }
        return START_STICKY
    }

    private fun startMonitor() {
        startForeground(NOTIFICATION_ID, buildNotification("Monitoring call state"))
        prefs.serviceEnabled = true
        sendStatus("Status: monitoring")
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            @Suppress("DEPRECATION")
            telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_CALL_STATE)
        } else {
            sendStatus("Status: phone permission missing")
        }
    }

    private fun stopMonitor() {
        prefs.serviceEnabled = false
        @Suppress("DEPRECATION")
        telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_NONE)
        recorderManager.stopQuietly()
        sendStatus("Status: stopped")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleCallState(state: Int) {
        if (state == lastState) return
        lastState = state

        when (state) {
            TelephonyManager.CALL_STATE_OFFHOOK -> {
                if (prefs.autoRecord && !recorderManager.isRecording()) {
                    val result = recorderManager.start(prefs.audioSource)
                    result.onSuccess {
                        sendStatus("Status: recording with ${prefs.audioSource}")
                    }.onFailure {
                        sendStatus("Status: failed - ${it.message}")
                    }
                }
            }
            TelephonyManager.CALL_STATE_IDLE -> {
                if (recorderManager.isRecording()) {
                    recorderManager.stop()
                    sendStatus("Status: saved recording")
                } else {
                    sendStatus("Status: idle")
                }
            }
            TelephonyManager.CALL_STATE_RINGING -> {
                sendStatus("Status: ringing")
            }
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Call monitoring",
                NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "Foreground service for call state monitoring"
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun sendStatus(message: String) {
        val intent = Intent(ACTION_STATUS).apply {
            putExtra(EXTRA_STATUS, message)
        }
        sendBroadcast(intent)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(message))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.alomessi.callrecorder.START"
        const val ACTION_STOP = "com.alomessi.callrecorder.STOP"
        const val ACTION_STATUS = "com.alomessi.callrecorder.STATUS"
        const val EXTRA_STATUS = "extra_status"
        private const val CHANNEL_ID = "call_monitor_channel"
        private const val NOTIFICATION_ID = 2001
    }
}
