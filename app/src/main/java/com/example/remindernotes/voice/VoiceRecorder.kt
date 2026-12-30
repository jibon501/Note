package com.example.remindernotes.voice

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** রেকর্ড হয় অ্যাপের নিজস্ব ফোল্ডারে (files/voice), ফাইলের নাম: dd-mm-yy-HH:mm.m4a */
class VoiceRecorder(private val ctx: Context) {

    class Result(val path: String, val label: String)

    private var recorder: MediaRecorder? = null
    private var file: File? = null

    fun start(): Boolean {
        return try {
            val dir = File(ctx.filesDir, "voice").apply { mkdirs() }
            val base = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yy-HH:mm", Locale.ENGLISH))
            var f = File(dir, "$base.m4a")
            var n = 2
            while (f.exists()) {            // একই মিনিটে আরেকটি হলে -2, -3 ...
                f = File(dir, "$base-$n.m4a")
                n++
            }
            file = f

            @Suppress("DEPRECATION")
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(96_000)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            true
        } catch (e: Exception) {
            cancel()
            false
        }
    }

    /** সংরক্ষণ: সফল হলে ফাইলের তথ্য, খুব ছোট বা ব্যর্থ হলে null */
    fun stop(): Result? {
        val r = recorder ?: return null
        val f = file
        recorder = null
        file = null
        return try {
            r.stop()
            r.release()
            f?.let { Result(it.absolutePath, it.nameWithoutExtension) }
        } catch (e: Exception) {
            runCatching { r.release() }
            f?.delete()
            null
        }
    }

    /** বাতিল: রেকর্ড থামিয়ে ফাইল মুছে দেয় (stop() এর পর কিছু করে না) */
    fun cancel() {
        val r = recorder
        val f = file
        recorder = null
        file = null
        if (r != null) {
            runCatching { r.stop() }
            runCatching { r.release() }
        }
        f?.delete()
    }
}
