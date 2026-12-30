package com.vs.schoolmessenger.Parent.Communication

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.vs.schoolmessenger.R
import java.io.IOException

/**
 * Plays one voice message at a time. It holds no views, because the rows of a list are used again for other messages:
 * [onChange] tells which message has to be shown again. The screen calls [pause] and [release].
 */
class MessagePlayer(private val context: Context) {

    var onChange: (VoiceData) -> Unit = {}

    /** The message that plays, loads or waits. */
    var message: VoiceData? = null
        private set
    var position = 0
        private set
    var length = 0
        private set

    val isPlaying: Boolean
        get() = isReady && media?.isPlaying == true
    val isLoading: Boolean
        get() = message != null && !isReady

    private var media: MediaPlayer? = null
    private var isReady = false
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            position = media?.currentPosition ?: return
            tell()
            handler.postDelayed(this, TICK)
        }
    }

    fun toggle(message: VoiceData) = when {
        message !== this.message -> load(message)
        isLoading -> Unit
        isPlaying -> pause()
        else -> play()
    }

    private fun load(next: VoiceData) {
        release()
        message = next
        val newMedia = MediaPlayer()
        media = newMedia
        newMedia.setOnPreparedListener {
            isReady = true
            length = it.duration.coerceAtLeast(1)
            play()
        }
        newMedia.setOnCompletionListener {
            seekTo(0)
            pause()
        }
        newMedia.setOnErrorListener { _, _, _ ->
            failed()
            true
        }
        try {
            newMedia.setDataSource(next.content.orEmpty())
            newMedia.prepareAsync()
        } catch (e: IOException) {
            return failed()
        } catch (e: IllegalArgumentException) { // not an address
            return failed()
        }
        tell()
    }

    private fun failed() {
        release()
        Toast.makeText(context, R.string.something_went_wrong_please_try_again_later, Toast.LENGTH_SHORT).show()
    }

    private fun play() {
        media?.start()
        keepTicking(true)
        tell()
    }

    fun pause() {
        if (isLoading) return release() // left while loading: it must not start later
        keepTicking(false)
        if (isPlaying) media?.pause()
        tell()
    }

    fun seekTo(newPosition: Int) {
        if (!isReady) return
        position = newPosition
        media?.seekTo(newPosition)
        tell()
    }

    /** While a finger moves the position, the player must not move it too. */
    fun keepTicking(isOn: Boolean) {
        handler.removeCallbacks(tick)
        if (isOn && isPlaying) handler.postDelayed(tick, TICK)
    }

    fun release() {
        keepTicking(false)
        media?.release()
        media = null
        isReady = false
        position = 0
        length = 0
        val last = message ?: return
        message = null
        onChange(last)
    }

    private fun tell() {
        message?.let(onChange)
    }

    private companion object {
        const val TICK = 100L
    }
}
