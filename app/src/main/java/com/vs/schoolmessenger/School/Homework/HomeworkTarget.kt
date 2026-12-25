package com.vs.schoolmessenger.School.Homework

import android.view.LayoutInflater
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIdsResponse
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.Section
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.Standard
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.StandardResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.databinding.ItemHomeworkLabelBinding
import com.vs.schoolmessenger.databinding.ItemHomeworkSectionBinding
import com.vs.schoolmessenger.databinding.SelectRecipientBinding

/** Who a homework goes to. Everything in it comes from the academic year, standard and subject APIs. */
data class HomeworkPick(
    val year: AcademicYear,
    val standard: Standard,
    val sections: List<Section>,
    val subject: NameAndIds
)

/**
 * The "Send the homework to" page of RecipientActivity. It keeps what is chosen and shows it on the notebook;
 * the activity makes the API calls and does the sending.
 */
class HomeworkTarget(
    private val screen: SelectRecipientBinding,
    private val loadYears: () -> Unit,
    loadStandards: (yearId: Int) -> Unit,
    loadSubjects: (sectionIds: String) -> Unit
) {
    private val page = screen.layoutHomework
    private val context = screen.root.context

    private var years = emptyList<AcademicYear>()
    private var year: AcademicYear? = null
    private var standards = emptyList<Standard>()
    private var standard: Standard? = null
    private var sections = emptyList<Section>()
    private var subjects = emptyList<NameAndIds>()
    private var subject: NameAndIds? = null

    private val standardsRequest = LatestRequest(loadStandards)
    private val subjectsRequest = LatestRequest(loadSubjects)
    private var isSubjectLoading = false

    /** Everything that is needed to send, or null while something is missing. */
    val pick: HomeworkPick?
        get() {
            val year = year ?: return null
            val standard = standard ?: return null
            val subject = subject ?: return null
            return if (sections.isEmpty() || isSubjectLoading) null else HomeworkPick(year, standard, sections, subject)
        }

    init {
        screen.scrollRytList.isVisible = false
        page.root.isVisible = true
        // large text: the footer would take half the page, the notebook shows the same
        screen.lnrMsgSelected.isVisible = !context.isLargeText
        screen.rytSend.setBackgroundResource(R.drawable.sc_nb_cta)
        val sendColor = AppCompatResources.getColorStateList(context, R.color.sc_btn_primary_text)
        screen.lblSend.setTextColor(sendColor)
        screen.imgSendIcon.imageTintList = sendColor

        page.lblYear.setOnClickListener {
            ScDropdown.show(it, years.map(AcademicYear::year), years.indexOf(year)) { i -> chooseYear(years[i]) }
        }
        page.lblStandard.setOnClickListener {
            ScDropdown.show(it, standards.map(Standard::name), standards.indexOf(standard)) { i ->
                chooseStandard(standards[i])
            }
        }
        page.lblSubject.setOnClickListener {
            ScDropdown.show(it, subjects.map(NameAndIds::name), subjects.indexOf(subject)) { i ->
                subject = subjects[i]
                showChoice()
            }
        }
        page.chkAll.setOnClickListener {
            chooseSections(if (page.chkAll.isChecked) standard?.sections.orEmpty() else emptyList())
        }
        page.lblTryAgain.setOnClickListener { year?.let(::chooseYear) ?: loadYears() }

        page.lytYear.stackOnLargeText()
        setupLabel(page.rowStandard, R.string.sc_ob_standard)
        setupLabel(page.rowSection, R.string.sc_ob_section)
        setupLabel(page.rowSubject, R.string.sc_ob_subject)
    }

    private fun setupLabel(row: ItemHomeworkLabelBinding, name: Int) {
        row.lblName.setText(name)
        row.root.stackOnLargeText()
    }

    /** [loaded] is null when the server gave no answer. */
    fun showYears(loaded: List<AcademicYear>?) {
        if (loaded == null) {
            showEmpty(message = null)
            return
        }
        years = loaded.sortedByDescending { it.current_academic_year }
        if (years.none { it.current_academic_year }) {
            // the school has no current year: the shared page says whom to write to
            page.root.isVisible = false
            screen.scrollRytList.isVisible = true
            screen.lnrAcademicYearView.isVisible = false
            screen.tabLayout.isVisible = false
            screen.grouplabel.isVisible = false
            screen.rytStandardDropDown.isVisible = false
            screen.rytAcademicYear.isVisible = true
            return
        }
        page.lytYear.isVisible = true
        chooseYear(years.first())
    }

    private fun chooseYear(chosen: AcademicYear) {
        year = chosen
        page.lblYear.text = chosen.year
        chooseSections(emptyList())
        standardsRequest.ask(chosen.id)
    }

    fun showStandards(response: StandardResponse?) {
        if (!standardsRequest.isAnswered()) return
        standards = response?.takeIf { it.status }?.data.orEmpty()
        val first = standards.firstOrNull()
        if (first == null) {
            showEmpty(response?.message)
            return
        }
        page.lytEmpty.isVisible = false
        page.lytChoices.isVisible = true
        screen.bottomLayout.isVisible = true
        chooseStandard(first)
    }

    /** No standards in this year, or no answer ([message] is null). */
    private fun showEmpty(message: String?) {
        page.lytChoices.isVisible = false
        screen.bottomLayout.isVisible = false
        page.lytEmpty.isVisible = true
        page.lblEmpty.text = message ?: context.getString(R.string.something_went_wrong_please_try_again_later)
        page.lblOtherYear.isVisible = message != null && years.size > 1
        page.lblTryAgain.isVisible = message == null
    }

    private fun chooseStandard(chosen: Standard) {
        standard = chosen
        // Gson leaves a list that the API did not send as null
        val own = (chosen.sections as List<Section>?).orEmpty()
        page.lblStandard.text = chosen.name
        page.lytSections.removeAllViews()
        own.forEach { section -> addSectionRow(chosen, section) }
        page.lytSections.isVisible = own.isNotEmpty()
        page.chkAll.isVisible = own.isNotEmpty()
        page.lblNoSections.isVisible = own.isEmpty()
        chooseSections(emptyList())
    }

    private fun addSectionRow(standard: Standard, section: Section) {
        val row = ItemHomeworkSectionBinding.inflate(LayoutInflater.from(context), page.lytSections, true)
        row.chkSection.text = section.name
        row.chkSection.tag = section
        row.lblSectionStandard.text = standard.name
        row.root.stackOnLargeText()
        row.root.setOnClickListener {
            chooseSections(if (section in sections) sections - section else sections + section)
        }
    }

    private fun chooseSections(chosen: List<Section>) {
        // in the order of the list, not in the order of the taps
        sections = standard?.sections.orEmpty().filter { it in chosen }
        page.chkAll.isChecked = sections.isNotEmpty() && sections.size == standard?.sections?.size
        for (i in 0 until page.lytSections.childCount) {
            ItemHomeworkSectionBinding.bind(page.lytSections.getChildAt(i)).chkSection.run { isChecked = tag in sections }
        }
        if (sections.isEmpty()) {
            subject = null
            isSubjectLoading = false
            page.lytSubject.isVisible = false
        } else {
            // the subjects are those all chosen sections have
            isSubjectLoading = true
            subjectsRequest.ask(sections.joinToString(",") { it.id.toString() })
        }
        showChoice()
    }

    fun showSubjects(response: NameAndIdsResponse?) {
        if (!subjectsRequest.isAnswered() || sections.isEmpty()) return
        isSubjectLoading = false
        subjects = response?.takeIf { it.status }?.data.orEmpty()
        subject = subjects.find { it.id == subject?.id } ?: subjects.firstOrNull()
        page.lytSubject.isVisible = true
        page.lblSubject.isVisible = subjects.isNotEmpty()
        page.lblSubjectMessage.isVisible = subjects.isEmpty()
        page.lblSubjectMessage.text =
            response?.message ?: context.getString(R.string.something_went_wrong_please_try_again_later)
        showChoice()
    }

    /** Writes the choice on the notebook and in the footer. */
    private fun showChoice() {
        page.lblSubject.text = subject?.name
        write(page.rowStandard.lblWritten, standard?.name)
        write(page.rowSection.lblWritten, sections.joinToString(", ") { it.name })
        write(page.rowSubject.lblWritten, subject?.name)

        val count = sections.size
        screen.lblMsgSelectedSummary.text =
            if (count == 0) context.getString(R.string.sc_hw_no_section)
            else context.resources.getQuantityString(R.plurals.sc_msg_n_sections, count, count)
        listOf(screen.rytSend, screen.lblSend, screen.imgSendIcon).forEach { it.isEnabled = pick != null }
    }

    private fun write(line: TextView, value: String?) {
        val text = if (value.isNullOrBlank()) NOTHING else value
        if (line.text.toString() == text) return
        line.text = text
        line.alpha = 0f
        line.animate().alpha(1f).duration = INK_MS
    }

    private companion object {
        const val NOTHING = "—"
        const val INK_MS = 260L
    }
}
