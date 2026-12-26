package com.vs.schoolmessenger.School.Event

import android.text.SpannableStringBuilder
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.CheckBox
import androidx.annotation.DrawableRes
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.text.color
import androidx.core.text.scale
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIdsResponse
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.Section
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.Standard
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.StandardResponse
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.enableSend
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.setupSendColors
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.showNoCurrentYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.databinding.ItemEventAudienceBinding
import com.vs.schoolmessenger.databinding.ItemEventChoiceBinding
import com.vs.schoolmessenger.databinding.SelectRecipientBinding

/** Who an event goes to. [ids] is empty for the entire school; [count] is "2 standards" or "Entire School". */
class EventPick(val year: AcademicYear, val type: Int, val ids: List<Int>, val count: String)

/**
 * The "Send the event to" page of RecipientActivity: the kinds of receivers, and the standards, sections or groups
 * under the selected one. The activity makes the API calls and does the sending.
 */
class EventTarget(
    private val screen: SelectRecipientBinding,
    isStaff: Boolean,
    private val loadYears: () -> Unit,
    loadStandards: (yearId: Int) -> Unit,
    loadGroups: (yearId: Int) -> Unit
) {
    private enum class Audience(@StringRes val title: Int, @DrawableRes val icon: Int, @PluralsRes val count: Int?) {
        SCHOOL(R.string.entire_school, R.drawable.ic_sc_building_bold, null),
        STANDARDS(R.string.Standards, R.drawable.ic_sc_recip_chalkboard, R.plurals.sc_msg_n_standards),
        SECTIONS(R.string.sections, R.drawable.ic_sc_recip_chalkboard, R.plurals.sc_msg_n_sections),
        GROUPS(R.string.Groups, R.drawable.ic_sc_users_three_bold, R.plurals.sc_msg_n_groups);

        /** The target type of the send API. */
        val type: Int
            get() = when (this) {
                SCHOOL -> Constant.isSchool
                STANDARDS -> Constant.isStandard
                SECTIONS -> Constant.isSection
                GROUPS -> Constant.isGroup
            }
    }

    /** One line to tick. [note] is the day a group was made. */
    private class Choice(val id: Int, val name: String, val note: String? = null)

    private val page = screen.layoutEvent
    private val context = screen.root.context

    /** Staff send to their own sections and groups, as before. */
    private val audiences =
        if (isStaff) listOf(Audience.SECTIONS, Audience.GROUPS)
        else listOf(Audience.SCHOOL, Audience.STANDARDS, Audience.GROUPS)
    private val rows = audiences.associateWith(::addRow)
    private var audience = if (isStaff) Audience.SECTIONS else Audience.STANDARDS

    private var years = emptyList<AcademicYear>()
    private var year: AcademicYear? = null
    private var standards: List<Standard>? = null // null = not loaded for this year
    private var standard: Standard? = null
    private var groups: List<NameAndIds>? = null
    private var choices = emptyList<Choice>()
    private var ticked = emptySet<Int>()

    private val standardsRequest = LatestRequest(loadStandards)
    private val groupsRequest = LatestRequest(loadGroups)

    /** Everything that is needed to send, or null while nothing is ticked. */
    val pick: EventPick?
        get() {
            val year = year ?: return null
            val countOf = audience.count
                ?: return EventPick(year, audience.type, emptyList(), context.getString(audience.title))
            if (ticked.isEmpty()) return null
            val count = context.resources.getQuantityString(countOf, ticked.size, ticked.size)
            // in the order of the list, not in the order of the taps
            return EventPick(year, audience.type, choices.map(Choice::id).filter { it in ticked }, count)
        }

    init {
        screen.scrollRytList.isVisible = false
        page.root.isVisible = true
        screen.setupSendColors()
        screen.lnrMsgSelected.isVisible = !context.isLargeText
        page.lytYear.root.stackOnLargeText()
        page.lytYear.lblYear.setOnClickListener {
            ScDropdown.show(it, years.map(AcademicYear::year), years.indexOf(year)) { i -> chooseYear(years[i]) }
        }
        page.lblStandard.setOnClickListener {
            val all = standards.orEmpty()
            ScDropdown.show(it, all.map(Standard::name), all.indexOf(standard)) { i ->
                standard = all[i]
                showChoices(message = null)
            }
        }
        page.edtSearch.doAfterTextChanged { showItems() }
        page.lblTryAgain.setOnClickListener { year?.let(::chooseYear) ?: loadYears() }
    }

    private fun addRow(audience: Audience): ItemEventAudienceBinding {
        val row = ItemEventAudienceBinding.inflate(LayoutInflater.from(context), page.lytAudiences, true)
        row.imgAudience.setImageResource(audience.icon)
        row.lblAudience.text = context.getString(audience.title).trim()
        row.lytRow.setOnClickListener { choose(audience) }
        return row
    }

    /** [loaded] is null when the server gave no answer. */
    fun showYears(loaded: List<AcademicYear>?) {
        if (loaded == null) {
            showNoAnswer(true)
            return
        }
        years = loaded.sortedByDescending { it.current_academic_year }
        if (years.none { it.current_academic_year }) {
            screen.showNoCurrentYear(page.root)
            return
        }
        page.lytYear.root.isVisible = true
        chooseYear(years.first())
    }

    private fun chooseYear(chosen: AcademicYear) {
        year = chosen
        page.lytYear.lblYear.text = chosen.year
        standards = null
        standard = null
        groups = null
        choose(audience)
    }

    private fun choose(chosen: Audience) {
        val year = year ?: return
        audience = chosen
        ticked = emptySet()
        rows.forEach { (kind, row) -> row.lytRow.isSelected = kind == chosen }
        (page.lytChoices.parent as ViewGroup).removeView(page.lytChoices)
        rows[chosen]?.root?.addView(page.lytChoices)
        page.edtSearch.text.clear()
        when (chosen) {
            Audience.SCHOOL -> showChoices(message = null)
            Audience.STANDARDS, Audience.SECTIONS ->
                if (standards == null) standardsRequest.ask(year.id) else showChoices(message = null)
            Audience.GROUPS -> if (groups == null) groupsRequest.ask(year.id) else showChoices(message = null)
        }
    }

    fun showStandards(response: StandardResponse?) {
        if (!standardsRequest.isAnswered()) return
        standards = response?.let { it.takeIf(StandardResponse::status)?.data.orEmpty() }
        standard = standards?.firstOrNull()
        if (audience != Audience.GROUPS) showAnswer(response != null, response?.message)
    }

    fun showGroups(response: NameAndIdsResponse?) {
        if (!groupsRequest.isAnswered()) return
        groups = response?.let { it.takeIf(NameAndIdsResponse::status)?.data.orEmpty() }
        if (audience == Audience.GROUPS) showAnswer(response != null, response?.message)
    }

    private fun showAnswer(hasAnswer: Boolean, message: String?) {
        if (hasAnswer) showChoices(message) else showNoAnswer(true)
    }

    private fun showNoAnswer(isShown: Boolean) {
        page.lblNoAnswer.isVisible = isShown
        page.lblTryAgain.isVisible = isShown
        page.lytAudiences.isVisible = !isShown
        screen.bottomLayout.isVisible = !isShown
    }

    /** Fills the list under the selected row. [message] is what the API says when it sends no entries. */
    private fun showChoices(message: String?) {
        showNoAnswer(false)
        ticked = emptySet()
        choices = when (audience) {
            Audience.SCHOOL -> emptyList()
            Audience.STANDARDS -> standards.orEmpty().map { Choice(it.id, it.name) }
            // Gson leaves a list that the API did not send as null
            Audience.SECTIONS -> (standard?.sections as List<Section>?).orEmpty().map { Choice(it.id, it.name) }
            Audience.GROUPS -> groups.orEmpty().map { Choice(it.id, it.name, it.created_on as String?) }
        }
        page.lytChoices.isVisible = audience != Audience.SCHOOL
        page.lblStandard.isVisible = audience == Audience.SECTIONS && standard != null
        page.lblStandard.text = standard?.name
        page.edtSearch.isVisible = audience == Audience.GROUPS && choices.isNotEmpty()
        page.lblMessage.isVisible = choices.isEmpty()
        page.lblMessage.text = when {
            !message.isNullOrBlank() -> message
            audience == Audience.SECTIONS -> context.getString(R.string.no_section_found)
            else -> context.getString(R.string.no_list_found)
        }
        showItems()
    }

    private fun showItems() {
        val search = page.edtSearch.text.trim()
        val shown = choices.filter { it.name.contains(search, ignoreCase = true) }
        page.lytItems.removeAllViews()
        if (shown.isNotEmpty()) {
            addItem(context.getString(R.string.Selectall)) { isTicked ->
                val ids = shown.map(Choice::id)
                tick(if (isTicked) ticked + ids else ticked - ids.toSet())
            }
        }
        shown.forEach { choice ->
            addItem(label(choice)) { isTicked -> tick(if (isTicked) ticked + choice.id else ticked - choice.id) }
                .tag = choice.id
        }
        tick(ticked)
    }

    private fun addItem(text: CharSequence, onTick: (Boolean) -> Unit): CheckBox {
        val item = ItemEventChoiceBinding.inflate(LayoutInflater.from(context), page.lytItems, true).root
        item.text = text
        item.setOnClickListener { onTick(item.isChecked) }
        return item
    }

    private fun label(choice: Choice): CharSequence {
        if (choice.note.isNullOrBlank()) return choice.name
        val day = Constant.convertDateTimeFormat(choice.note)
        return SpannableStringBuilder(choice.name).append("\n").scale(NOTE_SIZE) {
            color(ContextCompat.getColor(context, R.color.sc_ink_secondary)) {
                append(context.getString(R.string.sc_msg_group_created_on, day))
            }
        }
    }

    private fun tick(ids: Set<Int>) {
        ticked = ids
        val items = (0 until page.lytItems.childCount).map { page.lytItems.getChildAt(it) as CheckBox }
        items.drop(1).forEach { it.isChecked = it.tag in ids }
        items.firstOrNull()?.isChecked = items.drop(1).all(CheckBox::isChecked)
        screen.lblMsgSelectedSummary.text = pick?.count ?: context.getString(R.string.sc_msg_none_yet)
        screen.enableSend(pick != null)
    }

    private companion object {
        const val NOTE_SIZE = 0.8f
    }
}
