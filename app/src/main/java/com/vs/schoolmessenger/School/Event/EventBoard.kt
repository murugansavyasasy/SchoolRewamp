package com.vs.schoolmessenger.School.Event

import android.view.LayoutInflater
import android.view.View
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import androidx.core.view.updatePaddingRelative
import androidx.core.widget.doAfterTextChanged
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.Model.EventCategory
import com.vs.schoolmessenger.School.Event.Model.SchoolEventData
import com.vs.schoolmessenger.School.Event.Model.SchoolEventItem
import com.vs.schoolmessenger.School.Event.Model.SchoolEventResponse
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.databinding.ItemEventCategoryBinding
import com.vs.schoolmessenger.databinding.LayoutEventBoardBinding
import kotlin.math.ceil

/**
 * Ongoing, upcoming and completed events by category, with search: the history of the staff (EventReport) and the
 * events of a child (Event). Without [onOptions] no event has a menu.
 */
class EventBoard(
    private val view: LayoutEventBoardBinding,
    private val searchButton: View,
    onOpen: (SchoolEventItem, EventCategory?) -> Unit,
    onTryAgain: () -> Unit,
    onOptions: ((SchoolEventItem, View) -> Unit)? = null
) {
    private val context = view.root.context
    private val resources = view.root.resources
    private var categories = emptyList<EventCategory>()
    private var category: EventCategory? = null // null = all
    private var sections = emptyList<EventSection>()

    private val historyAdapter = EventHistoryAdapter({ onOpen(it, categories.named(it.category)) }, onOptions)

    val hasEvents get() = sections.isNotEmpty()

    init {
        searchButton.contentDescription = context.getString(R.string.sc_ev_search)
        view.lytSearch.openWith(searchButton)
        view.lytSearch.edtSearch.setHint(R.string.sc_ev_search)
        view.lytSearch.edtSearch.doAfterTextChanged { if (hasEvents) showEvents() }
        // The round signs, not their wider labels, start at the edge of the page
        val side = resources.getDimensionPixelSize(R.dimen.sc_page_gutter) - resources.getDimensionPixelSize(R.dimen.ten)
        view.scrollCategories.updatePaddingRelative(start = side, end = side)
        view.rcyEvents.adapter = historyAdapter
        view.btnShowAll.setOnClickListener { choose(null) }
        view.lblTryAgain.setOnClickListener { onTryAgain() }
    }

    /** [answer] is null when the server gave none. */
    fun show(answer: SchoolEventResponse?) {
        // Gson leaves a list that the API did not send as null
        val data = (answer?.data as List<SchoolEventData>?)?.firstOrNull()
        categories = data?.categories.orEmpty()
        sections = listOf(
            EventSection(R.string.ongoing_events, data?.on_going.orEmpty()),
            EventSection(R.string.upcoming_events, data?.up_coming.orEmpty()),
            EventSection(R.string.completed_events, data?.completed.orEmpty())
        ).filter { it.events.isNotEmpty() }

        searchButton.isVisible = hasEvents
        view.lytCategories.isVisible = hasEvents && categories.isNotEmpty()
        showCategories()
        if (hasEvents) {
            choose(categories.find { it.id == category?.id })
        } else {
            view.rcyEvents.isVisible = false
            showEmpty(
                answer?.message ?: context.getString(R.string.something_went_wrong_please_try_again_later),
                R.drawable.ic_sc_event_other, canTryAgain = answer == null
            )
        }
    }

    fun closeSearch() = view.lytSearch.close()

    /** Goes to the event with this id and colours it; null takes the colour away. */
    fun mark(eventId: String?) {
        val position = historyAdapter.mark(eventId) ?: return
        view.lytCategories.setExpanded(false, false)
        view.rcyEvents.scrollToPosition(position)
    }

    private fun showCategories() {
        view.lytCategoryItems.removeAllViews()
        (listOf<EventCategory?>(null) + categories).forEach { item ->
            val sign = ItemEventCategoryBinding.inflate(LayoutInflater.from(context), view.lytCategoryItems, true)
            if (item == null) sign.imgCategory.setImageResource(R.drawable.ic_sc_event_all)
            else sign.imgCategory.showCategory(item)
            val name = item?.name ?: context.getString(R.string.all)
            sign.lblCategory.text = name
            // At least as wide as the longest word, so that no word breaks in the middle
            val longestWord = name.split(" ").maxOf { ceil(sign.lblCategory.paint.measureText(it)).toInt() }
            sign.lblCategory.width = maxOf(resources.getDimensionPixelSize(R.dimen.seventy_six), longestWord)
            sign.root.setOnClickListener { choose(item) }
        }
    }

    private fun choose(chosen: EventCategory?) {
        category = chosen
        val position = categories.indexOf(chosen) + 1 // the first one is All
        for (i in 0 until view.lytCategoryItems.childCount) {
            view.lytCategoryItems.getChildAt(i).isSelected = i == position
        }
        view.lytShowing.isVisible = chosen != null
        view.lblShowing.text = chosen?.name
        showEvents()
        view.rcyEvents.scrollToPosition(0)
    }

    /** The events of the chosen category that fit the search. */
    private fun showEvents() {
        val search = view.lytSearch.edtSearch.text.trim().toString()
        val found = sections.map { section -> EventSection(section.title, section.events.filter { fits(it, search) }) }
        val isFound = found.any { it.events.isNotEmpty() }
        historyAdapter.show(found, categories)
        view.rcyEvents.isVisible = isFound
        view.lytEmpty.isVisible = !isFound
        when {
            isFound -> return
            search.isNotEmpty() -> showEmpty(
                context.getString(R.string.sc_ev_no_match, search), R.drawable.ic_sc_search,
                R.string.sc_nb_no_match_hint
            )

            else -> showEmpty(
                context.getString(R.string.sc_ev_none_in, category?.name.orEmpty()), R.drawable.ic_sc_event_other,
                R.string.sc_ev_other_category
            )
        }
    }

    private fun fits(event: SchoolEventItem, search: String): Boolean {
        val isInCategory = category == null || categories.named(event.category)?.id == category?.id
        return isInCategory && listOf(event.title, event.description, event.venue, event.category, event.sent_by)
            .any { it.orEmpty().contains(search, ignoreCase = true) }
    }

    private fun showEmpty(text: String, @DrawableRes icon: Int, help: Int? = null, canTryAgain: Boolean = false) {
        view.lytEmpty.isVisible = true
        view.lblEmpty.text = text
        view.imgEmpty.setImageResource(icon)
        view.lblEmptyHelp.isVisible = help != null
        help?.let(view.lblEmptyHelp::setText)
        view.lblTryAgain.isVisible = canTryAgain
    }
}
