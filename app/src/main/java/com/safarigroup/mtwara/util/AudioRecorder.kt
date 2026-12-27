package com.safarigroup.mtwara.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class AudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    fun start(): Boolean = runCatching {
        val out = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioChannels(1)
        r.setAudioEncodingBitRate(24_000)
        r.setAudioSamplingRate(16_000)
        r.setOutputFile(out.absolutePath)
        r.prepare()
        r.start()
        recorder = r
        file = out
        startedAt = System.currentTimeMillis()
        true
    }.getOrElse { release(); false }

    val amplitude: Int get() = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)

    
    fun stop(): Pair<File, Long>? {
        val duration = System.currentTimeMillis() - startedAt
        val ok = runCatching { recorder?.stop() }.isSuccess
        val out = file
        release()
        if (!ok || out == null || duration < 700) {
            out?.delete()
            return null
        }
        return out to duration
    }

    fun cancel() {
        runCatching { recorder?.stop() }
        file?.delete()
        release()
    }

    private fun release() {
        runCatching { recorder?.release() }
        recorder = null
        file = null
    }
}
