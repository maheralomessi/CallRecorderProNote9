package com.alomessi.callrecorder.util

import android.content.Context

class Prefs(context: Context) {
    private val prefs = context.getSharedPreferences("call_recorder_prefs", Context.MODE_PRIVATE)

    var autoRecord: Boolean
        get() = prefs.getBoolean("auto_record", true)
        set(value) = prefs.edit().putBoolean("auto_record", value).apply()

    var audioSource: String
        get() = prefs.getString("audio_source", "MIC") ?: "MIC"
        set(value) = prefs.edit().putString("audio_source", value).apply()

    var serviceEnabled: Boolean
        get() = prefs.getBoolean("service_enabled", false)
        set(value) = prefs.edit().putBoolean("service_enabled", value).apply()
}
