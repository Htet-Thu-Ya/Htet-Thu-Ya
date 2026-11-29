package com.example.data.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class VoiceNoteRecordingResult(
    val audioBase64: String,
    val durationSec: Int
)

data class VoiceNotePlaybackState(
    val activeMessageId: String? = null,
    val isPlaying: Boolean = false,
    val progressRatio: Float = 0f,
    val currentSec: Int = 0
)

class VoiceNoteAudioManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStartMs: Long = 0L
    private var maxDurationJob: Job? = null

    private var player: MediaPlayer? = null
    private var playbackProgressJob: Job? = null
    private var tempPlaybackFile: File? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _playbackState = MutableStateFlow(VoiceNotePlaybackState())
    val playbackState: StateFlow<VoiceNotePlaybackState> = _playbackState.asStateFlow()

    fun startRecording(onMaxDurationReached: (() -> Unit)? = null): Result<Unit> {
        stopRecordingInternal(deleteFile = true)
        stopPlayback()
        return try {
            val file = File(appContext.cacheDir, "vn_rec_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(16000)
            mr.setAudioChannels(1)
            mr.setAudioEncodingBitRate(24000)
            mr.setMaxDuration(MAX_DURATION_MS)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            recordingFile = file
            recordingStartMs = System.currentTimeMillis()
            _isRecording.value = true
            _recordingSeconds.value = 0

            maxDurationJob?.cancel()
            maxDurationJob = scope.launch {
                while (isActive && _isRecording.value) {
                    val elapsedSec = ((System.currentTimeMillis() - recordingStartMs) / 1000L).toInt()
                    _recordingSeconds.value = elapsedSec.coerceIn(0, MAX_DURATION_SEC)
                    if (elapsedSec >= MAX_DURATION_SEC) {
                        onMaxDurationReached?.invoke()
                        break
                    }
                    delay(250L)
                }
            }
            Result.success(Unit)
        } catch (t: Throwable) {
            stopRecordingInternal(deleteFile = true)
            Result.failure(t)
        }
    }

    fun stopAndEncodeRecording(): Result<VoiceNoteRecordingResult> {
        val file = recordingFile
        val elapsedMs = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
        stopRecordingInternal(deleteFile = false)

        if (file == null || !file.exists()) {
            return Result.failure(IllegalStateException("အသံဖိုင် မရှိပါ"))
        }
        val durationSec = ((elapsedMs + 500L) / 1000L).toInt().coerceAtLeast(1)
        if (elapsedMs < MIN_DURATION_MS) {
            file.delete()
            return Result.failure(IllegalStateException("အသံဖိုင် အနည်းဆုံး ၁ စက္ကန့် ထား၍ ဖမ်းယူပါ"))
        }

        return try {
            val bytes = file.readBytes()
            file.delete()
            if (bytes.isEmpty()) {
                return Result.failure(IllegalStateException("အသံဖိုင် အချက်အလက် မရရှိပါ"))
            }
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length > MAX_BASE64_CHARS) {
                return Result.failure(IllegalStateException("အသံဖိုင် အရွယ်အစား ကြီးလွန်းနေပါသည် (၃၀ စက္ကန့်အတွင်း ပြောပါ)"))
            }
            Result.success(VoiceNoteRecordingResult(encoded, durationSec.coerceAtMost(MAX_DURATION_SEC)))
        } catch (t: Throwable) {
            file.delete()
            Result.failure(t)
        }
    }

    fun cancelRecording() {
        stopRecordingInternal(deleteFile = true)
    }

    fun togglePlayback(messageId: String, audioBase64: String) {
        if (audioBase64.isBlank()) return
        val current = _playbackState.value
        if (current.activeMessageId == messageId && current.isPlaying) {
            stopPlayback()
            return
        }
        stopPlayback()

        try {
            val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
            if (bytes.isEmpty()) return
            val outFile = File(appContext.cacheDir, "vn_play_${messageId.hashCode()}.m4a")
            outFile.writeBytes(bytes)
            tempPlaybackFile = outFile

            val mp = MediaPlayer()
            mp.setDataSource(outFile.absolutePath)
            mp.setOnCompletionListener {
                stopPlayback()
            }
            mp.setOnErrorListener { _, _, _ ->
                stopPlayback()
                true
            }
            mp.prepare()
            mp.start()
            player = mp

            _playbackState.value = VoiceNotePlaybackState(
                activeMessageId = messageId,
                isPlaying = true,
                progressRatio = 0f,
                currentSec = 0
            )
            playbackProgressJob?.cancel()
            playbackProgressJob = scope.launch {
                while (isActive && player != null) {
                    val activePlayer = player ?: break
                    val isNowPlaying = runCatching { activePlayer.isPlaying }.getOrDefault(false)
                    if (!isNowPlaying) break
                    val dur = runCatching { activePlayer.duration }.getOrDefault(0).coerceAtLeast(1)
                    val pos = runCatching { activePlayer.currentPosition }.getOrDefault(0).coerceAtLeast(0)
                    _playbackState.value = VoiceNotePlaybackState(
                        activeMessageId = messageId,
                        isPlaying = true,
                        progressRatio = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                        currentSec = pos / 1000
                    )
                    delay(120L)
                }
            }
        } catch (_: Throwable) {
            stopPlayback()
        }
    }

    fun stopPlayback() {
        playbackProgressJob?.cancel()
        playbackProgressJob = null
        runCatching {
            player?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        }
        player = null
        runCatching { tempPlaybackFile?.delete() }
        tempPlaybackFile = null
        _playbackState.value = VoiceNotePlaybackState()
    }

    private fun stopRecordingInternal(deleteFile: Boolean) {
        maxDurationJob?.cancel()
        maxDurationJob = null
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.reset()
            recorder?.release()
        }
        recorder = null
        if (deleteFile) {
            runCatching { recordingFile?.delete() }
        }
        recordingFile = null
        _isRecording.value = false
        _recordingSeconds.value = 0
    }

    fun release() {
        stopRecordingInternal(deleteFile = true)
        stopPlayback()
    }

    companion object {
        const val MAX_DURATION_SEC = 30
        const val MAX_DURATION_MS = 30_000
        const val MIN_DURATION_MS = 650L
        const val MAX_BASE64_CHARS = 180_000
    }
}
