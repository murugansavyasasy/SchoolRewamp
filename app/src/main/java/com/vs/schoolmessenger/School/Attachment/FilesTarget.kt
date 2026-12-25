package com.vs.schoolmessenger.School.Attachment

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updateMargins
import com.google.android.material.divider.MaterialDividerItemDecoration
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.Standard
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.setupSendColors
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.databinding.SelectRecipientBinding
import kotlin.math.ceil

/** "LKG, UKG and III" */
fun Context.inOneSentence(names: List<String>): String =
    if (names.size < 2) names.firstOrNull().orEmpty()
    else getString(R.string.sc_fl_and, names.dropLast(1).joinToString(", "), names.last())

/**
 * The look of RecipientActivity while it sends files: the year as a pill, the five targets as segments, and the
 * school corridor under the standards. The activity keeps the lists, the choice and the sending.
 */
class FilesTarget(
    private val screen: SelectRecipientBinding,
    private val loadYears: () -> Unit,
    private val loadYear: (AcademicYear) -> Unit
) {

    private val page = screen.layoutFiles
    private val context = screen.root.context
    private var years = emptyList<AcademicYear>()
    private var year: AcademicYear? = null

    init {
        page.root.isVisible = true
        page.scrollCorridor.clipToOutline = true
        page.lblTryAgain.setOnClickListener { year?.let(loadYear) ?: loadYears() }
        screen.lnrAcademicYearView.isVisible = false
        screen.tabLayout.isVisible = false // until the years are there
        screen.layoutYear.root.stackOnLargeText()
        screen.layoutYear.lblYear.setOnClickListener {
            ScDropdown.show(it, years.map(AcademicYear::year), years.indexOf(year)) { i ->
                showYear(years[i])
                loadYear(years[i])
            }
        }
        screen.txtNoData.setTextAppearance(R.style.SC_Text_Title)
        screen.recyclerView.addItemDecoration(
            MaterialDividerItemDecoration(context, LinearLayout.VERTICAL).apply {
                dividerThickness = px(R.dimen.one)
                dividerColor = ContextCompat.getColor(context, R.color.sc_divider)
                dividerInsetStart = px(R.dimen.fifty_six)
                isLastItemDecorated = false
            }
        )
        screen.setupSendColors()
        setupTabs()
    }

    private fun setupTabs() {
        screen.lblSendToLabel.isVisible = false
        val row = screen.lnrTabs
        row.setBackgroundResource(R.drawable.sc_fl_seg_track)
        val gap = px(R.dimen.four)
        row.setPadding(gap, gap, gap, gap)
        row.updateLayoutParams<LinearLayout.LayoutParams> { updateMargins(top = 0) }
        row.children.filterIsInstance<TextView>().forEach { tab ->
            tab.setCompoundDrawablesRelative(null, null, null, null)
            tab.setBackgroundResource(R.drawable.sc_atm_seg_state)
            tab.setTextColor(ContextCompat.getColorStateList(context, R.color.sc_nb_seg_content))
            tab.gravity = Gravity.CENTER
            tab.minHeight = px(R.dimen.fifty)
            tab.setPadding(px(R.dimen.two), gap, px(R.dimen.two), gap)
            tab.updateLayoutParams<LinearLayout.LayoutParams> {
                marginStart = 0
                height = LinearLayout.LayoutParams.MATCH_PARENT
            }
        }
        // no room for five names next to each other
        if (context.isLargeText) {
            row.stackOnLargeText()
            row.children.forEach { it.updateLayoutParams { height = LinearLayout.LayoutParams.WRAP_CONTENT } }
        } else {
            row.doOnLayout { row.post { keepWordsWhole(row) } }
        }
    }

    /**
     * Five equal tabs, as designed. On a small phone the tabs with long words get more of the row, and the text gets
     * smaller when the words still do not fit (Tamil).
     */
    private fun keepWordsWhole(row: LinearLayout) {
        val widestWords = row.children.filterIsInstance<TextView>().filter(View::isVisible).associateWith { tab ->
            ceil(tab.text.split(Regex("(?<=[ /])")).maxOf { tab.paint.measureText(it.trimEnd()) })
        }
        if (widestWords.all { (tab, word) -> word <= tab.width - tab.paddingStart - tab.paddingEnd }) return
        val sides = widestWords.keys.sumOf { it.paddingStart + it.paddingEnd + 1 } // 1: rounded up below
        val room = row.width - row.paddingStart - row.paddingEnd - sides
        val scale = minOf(1f, room / widestWords.values.sum())
        widestWords.forEach { (tab, word) ->
            tab.setTextSize(TypedValue.COMPLEX_UNIT_PX, tab.textSize * scale)
            tab.updateLayoutParams { width = ceil(word * scale).toInt() + tab.paddingStart + tab.paddingEnd }
        }
    }

    fun showYears(loaded: List<AcademicYear>) {
        years = loaded
        screen.layoutYear.root.isVisible = loaded.isNotEmpty()
        loaded.firstOrNull()?.let(::showYear)
    }

    private fun showYear(chosen: AcademicYear) {
        year = chosen
        screen.layoutYear.lblYear.text = chosen.year
    }

    /** After every change. [standards] is empty in the other tabs, they have no corridor. */
    fun show(standards: List<Standard>, chosen: List<Standard>) {
        val raised = px(R.dimen.two).toFloat()
        screen.lnrTabs.children.forEach { it.elevation = if (it.isSelected) raised else 0f }
        page.lblOtherYear.isVisible = false
        page.lblTryAgain.isVisible = false
        page.scrollCorridor.isVisible = standards.isNotEmpty()
        page.lblWhoGets.isVisible = standards.isNotEmpty()
        if (standards.isEmpty()) return

        val isChosen = standards.map { it in chosen }
        page.vwCorridor.show(standards.map(Standard::name), isChosen)?.let { door ->
            page.scrollCorridor.smoothScrollTo((door - page.scrollCorridor.width / 2f).toInt(), 0)
        }
        page.lblWhoGets.text = whoGetsIt(standards.filterIndexed { i, _ -> isChosen[i] }.map(Standard::name))
    }

    /** "LKG, UKG and III get this file." */
    private fun whoGetsIt(names: List<String>): String {
        if (names.isEmpty()) return context.getString(R.string.sc_fl_tick)
        return context.resources.getQuantityString(R.plurals.sc_fl_gets, names.size, context.inOneSentence(names))
    }

    /** The list is empty, or the server gave no answer. */
    fun showEmpty(hasAnswer: Boolean) {
        page.lblOtherYear.isVisible = hasAnswer && years.size > 1
        page.lblTryAgain.isVisible = !hasAnswer
    }

    private fun px(id: Int) = context.resources.getDimensionPixelSize(id)
}
