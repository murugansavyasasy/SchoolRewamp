package com.vs.schoolmessenger.School.Event

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.Model.EventCategory
import com.vs.schoolmessenger.School.Event.Model.SchoolEventItem
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.ItemEventHeadingBinding
import com.vs.schoolmessenger.databinding.ItemEventHistoryBinding
import java.time.LocalDate

/** One part of the history: "Upcoming Events" and its events. */
class EventSection(@StringRes val title: Int, val events: List<SchoolEventItem>)

class EventHistoryAdapter(
    private val onOpen: (SchoolEventItem) -> Unit,
    private val onOptions: ((SchoolEventItem, View) -> Unit)?
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private sealed interface Row
    private class Heading(@StringRes val title: Int) : Row
    private class Event(val item: SchoolEventItem) : Row

    private var rows = emptyList<Row>()
    private var categories = emptyList<EventCategory>()
    private var markedId: String? = null

    @SuppressLint("NotifyDataSetChanged") // a filter changes the whole list
    fun show(sections: List<EventSection>, categories: List<EventCategory>) {
        this.categories = categories
        rows = sections.filter { it.events.isNotEmpty() }.flatMap { listOf(Heading(it.title)) + it.events.map(::Event) }
        notifyDataSetChanged()
    }

    /** Colours the event with this id and returns its position; null takes the colour away. */
    fun mark(eventId: String?): Int? {
        val before = positionOf(markedId)
        markedId = eventId
        val now = positionOf(eventId)
        listOfNotNull(before, now).forEach(::notifyItemChanged)
        return now
    }

    private fun positionOf(eventId: String?): Int? =
        if (eventId == null) null else rows.indexOfFirst { (it as? Event)?.item?.id == eventId }.takeIf { it >= 0 }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) =
        if (rows[position] is Heading) R.layout.item_event_heading else R.layout.item_event_history

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == R.layout.item_event_heading) {
            HeadingHolder(ItemEventHeadingBinding.inflate(inflater, parent, false).root)
        } else {
            EventHolder(ItemEventHistoryBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Heading -> (holder as HeadingHolder).title.setText(row.title)
            is Event -> (holder as EventHolder).show(row.item)
        }
    }

    private class HeadingHolder(val title: TextView) : RecyclerView.ViewHolder(title)

    private inner class EventHolder(private val view: ItemEventHistoryBinding) : RecyclerView.ViewHolder(view.root) {

        private val context = view.root.context

        init {
            view.lytEvent.stackOnLargeText()
        }

        fun show(event: SchoolEventItem) {
            showCountdown(event.day)
            view.lblTitle.text = event.title?.trim()
            view.lblDescription.showOrHide(event.description?.trim())
            view.lblWhen.text = whenText(event)
            view.imgCategory.showCategory(categories.named(event.category))
            view.lblVenue.text = event.venue?.trim()
            view.lytVenue.isVisible = !event.venue.isNullOrBlank()
            showFiles(event.files.map { it.type })
            view.btnOptions.isVisible = onOptions != null && (event.can_edit || event.can_delete)
            view.btnOptions.setOnClickListener { onOptions?.invoke(event, it) }
            view.root.foreground = if (markedId == null || event.id != markedId) null
            else ColorDrawable(ContextCompat.getColor(context, R.color.sc_primary_soft))
            view.root.setOnClickListener { onOpen(event) }
        }

        private fun showCountdown(day: LocalDate?) {
            view.lytCountdown.isVisible = day != null
            if (day == null) return
            val countdown = day.countdown(context)
            val color = ContextCompat.getColor(
                context, if (day.daysFromToday() < 0) R.color.sc_ink_secondary else R.color.sc_primary_strong
            )
            view.lblCountTop.showOrHide(countdown.top)
            view.lblCount.showOrHide(countdown.number)
            view.lblCountBottom.showOrHide(countdown.bottom)
            listOf(view.lblCountTop, view.lblCount, view.lblCountBottom).forEach { it.setTextColor(color) }
        }

        /** "Sports 04:10 PM - 25 Dec 2026"; the time and date stay on one line where they fit. */
        private fun whenText(event: SchoolEventItem): String {
            val date = event.day?.inWords(context, "dd MMM yyyy") ?: event.date
            val isTextEnlarged = context.resources.configuration.fontScale > 1f
            val dash = if (isTextEnlarged) "$NO_BREAK- " else "$NO_BREAK-$NO_BREAK_AFTER$NO_BREAK"
            val moment = listOfNotNull(event.time, date).filter(String::isNotBlank)
                .joinToString(dash) { it.replace(' ', NO_BREAK) }
            return listOfNotNull(event.category?.trim(), moment).filter(String::isNotBlank).joinToString(" ")
        }

        private fun showFiles(types: List<FileType>) {
            view.lytFiles.isVisible = types.isNotEmpty()
            val signs = listOf(view.imgFile1, view.imgFile2, view.imgFile3)
            signs.forEachIndexed { i, sign ->
                sign.isVisible = i < types.size
                types.getOrNull(i)?.let { showSign(sign, it.eventLook) }
            }
            val more = types.size - signs.size
            view.lblMoreFiles.isVisible = more > 0
            view.lblMoreFiles.text = context.getString(R.string.sc_leave_more_days, more.toString())
        }

        private fun showSign(sign: ImageView, look: EventFileLook) {
            val tint = ContextCompat.getColor(context, look.tint)
            sign.setImageResource(look.icon)
            sign.imageTintList = ColorStateList.valueOf(tint)
            (sign.background.mutate() as? GradientDrawable)
                ?.setColor(ColorUtils.blendARGB(ContextCompat.getColor(context, R.color.white), tint, SOFT))
        }

        private fun TextView.showOrHide(value: String?) {
            text = value
            isVisible = !value.isNullOrBlank()
        }
    }

    private companion object {
        const val NO_BREAK = '\u00A0'
        const val NO_BREAK_AFTER = '\u2060' // a line may break after a hyphen, also before a no-break space
        const val SOFT = 0.1f
    }
}
