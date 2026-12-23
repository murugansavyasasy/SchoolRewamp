package com.vs.schoolmessenger.School.LSRW.Utils

import android.content.res.ColorStateList
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.vs.schoolmessenger.R

/**
 * The student's voice answers (rows lsrw_voice_row), played on the page while the teacher scores.
 * One plays at a time; files load in the background. The screen calls [pause] and [release].
 */
class LsrwVoicePlayer(container: ViewGroup, urls: List<String>, color: Int, tint: Int) {

    private class Row(val url: String, view: View) {
        val play: View = view.findViewById(R.id.frmVoicePlay)
        val icon: ImageView = view.findViewById(R.id.imgVoicePlay)
        val loading: View = view.findViewById(R.id.pbVoice)
        val seek: SeekBar = view.findViewById(R.id.skVoice)
        val time: TextView = view.findViewById(R.id.lblVoiceTime)
    }

    private val context = container.context
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var current: Row? = null
    private var ready = false

    private val tick = object : Runnable {
        override fun run() {
            showPosition()
            handler.postDelayed(this, 250)
        }
    }

    init {
        urls.forEach { url ->
            val view = LayoutInflater.from(context).inflate(R.layout.lsrw_voice_row, container, false)
            val row = Row(url, view)
            view.backgroundTintList = ColorStateList.valueOf(tint)
            row.play.backgroundTintList = ColorStateList.valueOf(color)
            row.seek.progressTintList = ColorStateList.valueOf(color)
            row.seek.thumbTintList = ColorStateList.valueOf(color)
            row.seek.isEnabled = false // until the file is loaded
            row.play.setOnClickListener { toggle(row) }
            row.seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser && ready && row === current) {
                        player?.seekTo(progress)
                        showTime(row, progress)
                    }
                }

                override fun onStartTrackingTouch(bar: SeekBar) = handler.removeCallbacks(tick)
                override fun onStopTrackingTouch(bar: SeekBar) {
                    if (row === current && ready && player?.isPlaying == true) handler.post(tick)
                }
            })
            container.addView(view)
        }
    }

    private fun toggle(row: Row) {
        when {
            row !== current -> load(row)
            !ready -> Unit // still loading
            player?.isPlaying == true -> pause()
            else -> play()
        }
    }

    private fun load(row: Row) {
        release()
        current = row
        row.loading.visibility = View.VISIBLE
        row.icon.visibility = View.INVISIBLE
        val media = MediaPlayer()
        player = media
        media.setOnPreparedListener {
            ready = true
            row.loading.visibility = View.GONE
            row.icon.visibility = View.VISIBLE
            row.seek.max = it.duration.coerceAtLeast(1)
            row.seek.isEnabled = true
            play()
        }
        media.setOnCompletionListener {
            handler.removeCallbacks(tick)
            it.seekTo(0)
            row.seek.progress = 0
            showTime(row, 0)
            showIcon(row, false)
        }
        media.setOnErrorListener { _, _, _ ->
            failed()
            true
        }
        try {
            media.setDataSource(row.url)
            media.prepareAsync()
        } catch (e: Exception) {
            failed()
        }
    }

    private fun failed() {
        release()
        Toast.makeText(context, R.string.something_went_wrong_please_try_again_later, Toast.LENGTH_SHORT).show()
    }

    private fun play() {
        player?.start()
        current?.let { showIcon(it, true) }
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    fun pause() {
        if (!ready) return release() // left while loading: don't start playing later
        handler.removeCallbacks(tick)
        player?.let { if (it.isPlaying) it.pause() }
        current?.let { showIcon(it, false) }
    }

    fun release() {
        handler.removeCallbacks(tick)
        player?.release()
        player = null
        ready = false
        current?.let {
            it.loading.visibility = View.GONE
            it.icon.visibility = View.VISIBLE
            it.seek.progress = 0
            it.seek.isEnabled = false
            it.time.text = ""
            showIcon(it, false)
        }
        current = null
    }

    private fun showPosition() {
        val row = current ?: return
        val at = player?.currentPosition ?: return
        row.seek.progress = at
        showTime(row, at)
    }

    private fun showTime(row: Row, at: Int) {
        fun text(ms: Int) = DateUtils.formatElapsedTime(ms / 1000L)
        row.time.text = "${text(at)} / ${text(row.seek.max)}"
    }

    private fun showIcon(row: Row, playing: Boolean) {
        row.icon.setImageResource(if (playing) R.drawable.ic_sc_pause_fill else R.drawable.ic_sc_lw_play)
        row.play.contentDescription =
            context.getString(if (playing) R.string.sc_lw_pause_voice else R.string.sc_lw_play_voice)
    }
}
