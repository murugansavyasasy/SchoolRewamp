package com.vs.schoolmessenger.Parent.Communication

import android.annotation.SuppressLint
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.text.inSpans
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Dashboard.School.FontSpan
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.LSRW.openLinksOnly
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.makeLinksTappable
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.databinding.ItemMessageBinding

/**
 * The voice and text messages of the school. An unread one has a "New" sign, until it is played or tapped;
 * [onRead] gets it then.
 */
class MessageAdapter(
    private val player: MessagePlayer, private val onRead: (VoiceData) -> Unit
) : RecyclerView.Adapter<MessageAdapter.MessageHolder>() {

    private var messages = emptyList<VoiceData>()
    private var highlighted: VoiceData? = null

    init {
        player.onChange = { message -> refresh(message, PLAYER) }
    }

    @SuppressLint("NotifyDataSetChanged") // always a whole new list: loaded, searched or filtered
    fun show(list: List<VoiceData>) {
        messages = list
        notifyDataSetChanged()
    }

    /** Gives [message] another background, null takes it away. */
    fun highlight(message: VoiceData?) {
        val changed = listOfNotNull(highlighted, message)
        highlighted = message
        changed.forEach { refresh(it) }
    }

    /** With [part] only that part of the row is written again. */
    private fun refresh(message: VoiceData, part: Any? = null) {
        val index = messages.indexOfFirst { it === message }
        if (index >= 0) notifyItemChanged(index, part)
    }

    override fun getItemCount() = messages.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = MessageHolder(
        ItemMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: MessageHolder, position: Int) = holder.bind(position)

    override fun onBindViewHolder(holder: MessageHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && payloads.all { it === PLAYER }) holder.showPlayer(messages[position])
        else super.onBindViewHolder(holder, position, payloads)
    }

    inner class MessageHolder(private val row: ItemMessageBinding) : RecyclerView.ViewHolder(row.root) {

        private val context = row.root.context
        private val nameFont = ResourcesCompat.getFont(context, R.font.app_font_semibold)
        private val message: VoiceData?
            get() = messages.getOrNull(bindingAdapterPosition)

        init {
            row.lytMessage.stackOnLargeText()
            row.lytTitle.stackOnLargeText()
            row.lblEmergency.showStartIcon(R.drawable.ic_sc_siren, R.color.sc_danger, R.dimen.eighteen)
            row.btnPlay.setOnClickListener {
                message?.let {
                    read(it)
                    player.toggle(it)
                }
            }
            row.skWave.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    if (isInPlayer() && !player.isLoading) player.seekTo(progress) else bar.progress = 0
                }

                override fun onStartTrackingTouch(bar: SeekBar) {
                    if (isInPlayer()) player.keepTicking(false)
                }

                override fun onStopTrackingTouch(bar: SeekBar) {
                    if (isInPlayer()) player.keepTicking(true)
                }
            })
        }

        private fun isInPlayer() = message != null && message === player.message

        fun bind(position: Int) {
            val message = messages[position]
            val isFirstOfDay = position == 0 || messages[position - 1].date != message.date
            row.lblDay.text = message.dayText(context)
            row.lytDay.isVisible = isFirstOfDay && row.lblDay.text.isNotBlank()

            val time = message.time.orEmpty().trim() // "09:30 AM"
            row.lblClock.text = time.substringBefore(' ')
            row.lblHalfOfDay.showOrHide(time.substringAfter(' ', missingDelimiterValue = ""))
            row.lytTime.contentDescription = time

            row.lblTitle.showOrHide(message.title?.trim())
            row.lblNew.isVisible = message.is_unread == true
            row.lblEmergency.isVisible = message.isVoice && message.is_emergency == true
            row.lytVoice.isVisible = message.isVoice
            if (message.isVoice) showPlayer(message)
            row.lblText.showOrHide(message.content?.trim().takeUnless { message.isVoice })
            row.lblText.makeLinksTappable()
            row.lblText.openLinksOnly()
            row.lblSentBy.showOrHide(message.sent_by?.takeUnless { it.isBlank() }?.let(::postedBy))

            val colour = if (message === highlighted) R.color.sc_primary_soft else R.color.white
            row.root.setBackgroundColor(ContextCompat.getColor(context, colour))
            row.root.setOnClickListener { if (!message.isVoice) read(message) } // a voice message is read by playing it
            row.root.isClickable = !message.isVoice && message.is_unread == true
        }

        /** "Posted By-PRIYA N", with the name darker and heavier. */
        private fun postedBy(name: String) = buildSpannedString {
            append(context.getString(R.string.posted_by)).append("-")
            color(ContextCompat.getColor(context, R.color.sc_ink)) {
                nameFont?.let { inSpans(FontSpan(it)) { append(name) } } ?: append(name)
            }
        }

        fun showPlayer(message: VoiceData) {
            val isInPlayer = message === player.message
            val isPlaying = isInPlayer && player.isPlaying
            val isLoading = isInPlayer && player.isLoading
            row.pbLoading.isVisible = isLoading
            row.imgPlay.isInvisible = isLoading
            row.imgPlay.setImageResource(if (isPlaying) R.drawable.ic_sc_pause_fill else R.drawable.ic_sc_play_fill)
            val action = if (isPlaying) R.string.sc_msg_pause_recording else R.string.sc_msg_play_recording
            row.btnPlay.contentDescription = listOfNotNull(context.getString(action), message.title).joinToString()

            val hasLength = isInPlayer && !isLoading
            val length = if (hasLength) player.length else message.seconds * MILLIS
            val at = if (hasLength) player.position else 0
            row.skWave.max = length.coerceAtLeast(1)
            row.skWave.progress = at
            row.lblLength.text = leftToRight(listOf(at, length).joinToString("/") { it.asClock() })
        }

        private fun Int.asClock() = DateUtils.formatElapsedTime(toLong() / MILLIS)

        private fun read(message: VoiceData) {
            if (message.is_unread != true) return
            message.is_unread = false
            row.lblNew.isVisible = false
            onRead(message)
        }
    }

    private companion object {
        val PLAYER = Any()
        const val MILLIS = 1000
    }
}
