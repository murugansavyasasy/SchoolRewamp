package com.vs.schoolmessenger.School.Event

import android.content.Intent
import android.view.View
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import androidx.core.view.updatePaddingRelative
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.Model.EventCategory
import com.vs.schoolmessenger.School.Event.Model.SchoolEventData
import com.vs.schoolmessenger.School.Event.Model.SchoolEventItem
import com.vs.schoolmessenger.School.Event.Model.SchoolEventResponse
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.databinding.EventReportBinding
import com.vs.schoolmessenger.databinding.ItemEventCategoryBinding
import kotlin.math.ceil

/** Events history: ongoing, upcoming and completed events, by category, with edit and delete where the API allows it. */
class EventReport : BaseActivity<EventReportBinding>() {

    override fun getViewBinding(): EventReportBinding = EventReportBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var categories = emptyList<EventCategory>()
    private var category: EventCategory? = null // null = all
    private var sections = emptyList<EventSection>()

    private val historyAdapter = EventHistoryAdapter(::openEvent, ::openOptions)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        setupSearch()
        // The round signs, not their wider labels, start at the edge of the page
        val side = resources.getDimensionPixelSize(R.dimen.sc_page_gutter) - resources.getDimensionPixelSize(R.dimen.ten)
        binding.scrollCategories.updatePaddingRelative(start = side, end = side)
        binding.rcyEvents.adapter = historyAdapter
        binding.btnShowAll.setOnClickListener { choose(null) }
        binding.lblTryAgain.setOnClickListener { loadHistory() }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.IsGetEventSchoolReport?.observe(this, ::onLoaded)
            it.isEventDelete?.observe(this) { answer -> onDeleted(answer?.status == true, answer?.message) }
        }
        loadHistory()
    }

    private fun setupSearch() {
        binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(R.string.sc_ev_search)
        binding.lytSearch.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.lytSearch.edtSearch.setHint(R.string.sc_ev_search)
        binding.lytSearch.edtSearch.doAfterTextChanged { if (sections.isNotEmpty()) showEvents() }
    }

    private fun loadHistory() {
        Constant.showLoading(this)
        appViewModel?.IsGetEventSchoolReport(accessToken, this)
    }

    private fun onLoaded(answer: SchoolEventResponse?) {
        Constant.hideLoading(this)
        // Gson leaves a list that the API did not send as null
        val data = (answer?.data as List<SchoolEventData>?)?.firstOrNull()
        categories = data?.categories.orEmpty()
        sections = listOf(
            EventSection(R.string.ongoing_events, data?.on_going.orEmpty()),
            EventSection(R.string.upcoming_events, data?.up_coming.orEmpty()),
            EventSection(R.string.completed_events, data?.completed.orEmpty())
        ).filter { it.events.isNotEmpty() }

        binding.toolbarLayout.imgSearchToolBar.isVisible = sections.isNotEmpty()
        binding.lytCategories.isVisible = sections.isNotEmpty() && categories.isNotEmpty()
        showCategories()
        if (sections.isEmpty()) {
            binding.rcyEvents.isVisible = false
            showEmpty(
                answer?.message ?: getString(R.string.something_went_wrong_please_try_again_later),
                R.drawable.ic_sc_event_other, canTryAgain = answer == null
            )
        } else {
            choose(categories.find { it.id == category?.id })
        }
    }

    private fun showCategories() {
        binding.lytCategoryItems.removeAllViews()
        (listOf<EventCategory?>(null) + categories).forEach { item ->
            val view = ItemEventCategoryBinding.inflate(layoutInflater, binding.lytCategoryItems, true)
            if (item == null) view.imgCategory.setImageResource(R.drawable.ic_sc_event_all)
            else view.imgCategory.showCategory(item)
            val name = item?.name ?: getString(R.string.all)
            view.lblCategory.text = name
            // At least as wide as the longest word, so that no word breaks in the middle
            val longestWord = name.split(" ").maxOf { ceil(view.lblCategory.paint.measureText(it)).toInt() }
            view.lblCategory.width = maxOf(resources.getDimensionPixelSize(R.dimen.seventy_six), longestWord)
            view.root.setOnClickListener { choose(item) }
        }
    }

    private fun choose(chosen: EventCategory?) {
        category = chosen
        val position = categories.indexOf(chosen) + 1 // the first one is All
        for (i in 0 until binding.lytCategoryItems.childCount) {
            binding.lytCategoryItems.getChildAt(i).isSelected = i == position
        }
        binding.lytShowing.isVisible = chosen != null
        binding.lblShowing.text = chosen?.name
        showEvents()
        binding.rcyEvents.scrollToPosition(0)
    }

    /** The events of the chosen category that fit the search. */
    private fun showEvents() {
        val search = binding.lytSearch.edtSearch.text.trim().toString()
        val found = sections.map { section -> EventSection(section.title, section.events.filter { fits(it, search) }) }
        val hasEvents = found.any { it.events.isNotEmpty() }
        historyAdapter.show(found, categories)
        binding.rcyEvents.isVisible = hasEvents
        binding.lytEmpty.isVisible = !hasEvents
        when {
            hasEvents -> return
            search.isNotEmpty() -> showEmpty(
                getString(R.string.sc_ev_no_match, search), R.drawable.ic_sc_search, R.string.sc_nb_no_match_hint
            )

            else -> showEmpty(
                getString(R.string.sc_ev_none_in, category?.name.orEmpty()), R.drawable.ic_sc_event_other,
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
        binding.lytEmpty.isVisible = true
        binding.lblEmpty.text = text
        binding.imgEmpty.setImageResource(icon)
        binding.lblEmptyHelp.isVisible = help != null
        help?.let(binding.lblEmptyHelp::setText)
        binding.lblTryAgain.isVisible = canTryAgain
    }

    private fun openEvent(event: SchoolEventItem) = EventDetail.open(this, event, categories.named(event.category))

    private fun openOptions(event: SchoolEventItem, button: View) {
        val options = buildList {
            if (event.can_edit) add(R.string.edit to { editEvent(event) })
            if (event.can_delete) add(R.string.delete to { askToDelete(event) })
        }
        ScDropdown.show(button, options.map { getString(it.first) }, selected = -1) { options[it].second() }
    }

    private fun editEvent(event: SchoolEventItem) {
        Constant.isClickEdit = true
        startActivity(Intent(this, CreateEvent::class.java).putExtra(Constant.event_data, Gson().toJson(event)))
    }

    private fun askToDelete(event: SchoolEventItem) = PtmPopups.confirm(
        this, getString(R.string.confirmation), getString(R.string.are_you_sure_want_to_delete)
    ) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty(APIKeyNames.id, event.id) }
        appViewModel?.isEventDelete(accessToken, request, this)
    }

    private fun onDeleted(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (isDone) {
            binding.lytSearch.close()
            loadHistory()
        } else {
            PtmPopups.message(
                this, getString(R.string.fail),
                message ?: getString(R.string.something_went_wrong_please_try_again_later)
            )
        }
    }
}
