package com.qindialer.app.telecom

import android.content.ContentValues
import android.content.Context
import android.media.MediaRecorder
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallRecorder(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recorder: MediaRecorder? = null
    private var tempFile: File? = null
    private var currentPeerLabel: String = ""
    private var timerJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0L)
    val recordingSeconds: StateFlow<Long> = _recordingSeconds.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun startRecording(peerNameOrNumber: String): Boolean {
        if (_isRecording.value) return true
        currentPeerLabel = peerNameOrNumber
            .replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
            .take(28)
            .ifBlank { "שיחה" }

        val sources = listOf(
            MediaRecorder.AudioSource.VOICE_CALL to "קו שיחה",
            MediaRecorder.AudioSource.VOICE_COMMUNICATION to "תקשורת קולית",
            MediaRecorder.AudioSource.MIC to "מיקרופון"
        )

        for ((source, label) in sources) {
            val file = File(context.cacheDir, "rec_${System.currentTimeMillis()}.m4a")
            val candidate = MediaRecorder()
            try {
                candidate.setAudioSource(source)
                candidate.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                candidate.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                candidate.setAudioEncodingBitRate(128_000)
                candidate.setAudioSamplingRate(44_100)
                candidate.setOutputFile(file.absolutePath)
                candidate.prepare()
                candidate.start()

                recorder = candidate
                tempFile = file
                _isRecording.value = true
                _recordingSeconds.value = 0L
                _statusMessage.value = "מקליט ($label)"
                startTimer()
                return true
            } catch (_: Exception) {
                runCatching { candidate.reset() }
                runCatching { candidate.release() }
                file.delete()
            }
        }

        _statusMessage.value = "הקלטה נכשלה — בדוק הרשאת מיקרופון"
        return false
    }

    fun stopRecording() {
        if (!_isRecording.value) return
        timerJob?.cancel()
        timerJob = null
        _isRecording.value = false

        val rec = recorder
        recorder = null
        try {
            rec?.stop()
        } catch (_: Exception) {
        } finally {
            runCatching { rec?.reset() }
            runCatching { rec?.release() }
        }

        val src = tempFile
        tempFile = null
        if (src != null && src.exists() && src.length() > 1024L) {
            scope.launch {
                saveToCallRecordingsFolder(src, currentPeerLabel)
                src.delete()
            }
        } else {
            src?.delete()
        }
        _recordingSeconds.value = 0L
        _statusMessage.value = "ההקלטה נשמרה בתיקיית CallRecordings"
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (_isRecording.value) {
                delay(1000L)
                _recordingSeconds.value += 1L
            }
        }
    }

    private fun saveToCallRecordingsFolder(sourceFile: File, peerLabel: String) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale("he", "IL")).format(Date())
        val displayName = "הקלטה_${peerLabel}_$stamp.m4a"
        val resolver = context.contentResolver

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
            put(
                MediaStore.Audio.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_MUSIC}/CallRecordings"
            )
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return
        try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (_: Exception) {
            resolver.delete(uri, null, null)
        }
    }
}