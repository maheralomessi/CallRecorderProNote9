package com.alomessi.callrecorder.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileUtils {
    private val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun formatDate(timestamp: Long): String = formatter.format(Date(timestamp))

    fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        var size = bytes.toDouble()
        var index = 0
        while (size >= 1024 && index < units.lastIndex) {
            size /= 1024
            index++
        }
        return String.format(Locale.getDefault(), "%.1f %s", size, units[index])
    }
}
