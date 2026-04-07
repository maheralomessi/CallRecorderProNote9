package com.alomessi.callrecorder.model

import java.io.File

data class RecordingItem(
    val file: File,
    val title: String,
    val meta: String
)
