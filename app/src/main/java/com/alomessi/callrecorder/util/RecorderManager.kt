package com.alomessi.callrecorder.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class RecorderManager(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null

    fun isRecording(): Boolean = recorder != null

    fun start(sourceName: String): Result<File> {
        return runCatching {
            stopQuietly()
            val dir = File(context.filesDir, "recordings").apply { mkdirs() }
            val file = File(dir, "call_${System.currentTimeMillis()}.m4a")
            val source = mapSource(sourceName)

            val mediaRecorder = MediaRecorder()
            mediaRecorder.setAudioSource(source)
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mediaRecorder.setAudioEncodingBitRate(128000)
            mediaRecorder.setAudioSamplingRate(44100)
            mediaRecorder.setOutputFile(file.absolutePath)
            mediaRecorder.prepare()
            mediaRecorder.start()

            recorder = mediaRecorder
            activeFile = file
            file
        }
    }

    fun stop(): File? {
        val currentFile = activeFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
            currentFile?.delete()
        } finally {
            recorder?.reset()
            recorder?.release()
            recorder = null
            activeFile = null
        }
        return currentFile?.takeIf { it.exists() }
    }

    fun stopQuietly() {
        try {
            stop()
        } catch (_: Exception) {
        }
    }

    private fun mapSource(name: String): Int {
        return when (name.uppercase()) {
            "MIC" -> MediaRecorder.AudioSource.MIC
            "VOICE_RECOGNITION" -> MediaRecorder.AudioSource.VOICE_RECOGNITION
            "VOICE_COMMUNICATION" -> MediaRecorder.AudioSource.VOICE_COMMUNICATION
            "CAMCORDER" -> MediaRecorder.AudioSource.CAMCORDER
            "VOICE_CALL" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaRecorder.AudioSource.VOICE_COMMUNICATION
            } else {
                MediaRecorder.AudioSource.VOICE_CALL
            }
            else -> MediaRecorder.AudioSource.DEFAULT
        }
    }
}
