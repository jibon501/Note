package com.example.remindernotes.voice

import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.FileInputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** একসাথে একটি ভয়েস নোটই বাজে; একই নোটে আবার চাপলে থামে */
object VoicePlayer {
    private var player: MediaPlayer? = null
    private val _playing = MutableStateFlow<String?>(null)
    val playing: StateFlow<String?> = _playing

    fun toggle(path: String) {
        if (_playing.value == path) {
            stop()
            return
        }
        stop()
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            // ফাইলের নামে ':' আছে; setDataSource(String) সেটাকে URL ভেবে ভুল করে, তাই FileDescriptor দিয়ে খুলি
            FileInputStream(path).use { mp.setDataSource(it.fd) }
            mp.setOnCompletionListener { stop() }
            mp.prepare()
            mp.start()
            player = mp
            _playing.value = path
        } catch (e: Exception) {
            stop()
        }
    }

    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        _playing.value = null
    }
}
