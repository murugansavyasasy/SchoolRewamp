package com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableViewDetails

import android.app.Dialog
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.IntentCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePaddingRelative
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.ExamSlot
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.asMark
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.orDash
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.tableColumns
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.toSlot
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableRewampModel.ExamTimetable
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableRewampModel.ExamTimetableSubject
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.BottomSheetExamRubricBinding
import com.vs.schoolmessenger.databinding.ExamTimeTableActivityItemBinding
import com.vs.schoolmessenger.databinding.ExamTimeTableViewDetailsBinding
import com.vs.schoolmessenger.databinding.ItemCertificateFactBinding
import com.vs.schoolmessenger.databinding.ItemExamColumnBinding
import com.vs.schoolmessenger.databinding.ItemExamSubjectBinding

/** The schedule of one exam: a table of subjects and activities, or a list when they do not fit in one. */
class ExamTimeTableViewDetails : BaseActivity<ExamTimeTableViewDetailsBinding>() {

    override fun getViewBinding(): ExamTimeTableViewDetailsBinding =
        ExamTimeTableViewDetailsBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        val exam = IntentCompat.getParcelableExtra(intent, EXTRA_EXAM, ExamTimetable::class.java)
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, exam?.examName.orEmpty())
        val subjects = exam?.subjects.orEmpty()
        if (subjects.isEmpty()) {
            binding.lytEmpty.showSign(getString(R.string.no_data_available), icon = R.drawable.ic_sc_exam_duo)
            return
        }
        val columns = subjects.tableColumns(if (isLargeText) 0 else mostColumns())
        showColumnNames(columns)
        subjects.forEach { if (columns.isEmpty()) addSubject(it) else addTableRow(it, columns) }
    }

    /** The columns that stand next to the subject names. */
    private fun mostColumns(): Int {
        val inset = resources.getDimensionPixelSize(R.dimen.sc_tablet_inset) * 2
        val subject = resources.getDimensionPixelSize(R.dimen.one_twenty_four)
        val room = resources.displayMetrics.widthPixels - inset - subject
        return room / resources.getDimensionPixelSize(R.dimen.hundred_twele)
    }

    private fun showColumnNames(columns: List<String>) {
        binding.lytColumns.isVisible = columns.isNotEmpty()
        columns.forEach {
            ItemExamColumnBinding.inflate(layoutInflater, binding.lytColumns, true).lblColumn.text = it
        }
    }

    private fun addTableRow(subject: ExamTimetableSubject, columns: List<String>) {
        val row = ItemExamSubjectBinding.inflate(layoutInflater, binding.lytSubjects, true)
        row.showSubject(subject)
        columns.forEach { column ->
            val cell = ExamTimeTableActivityItemBinding.inflate(layoutInflater, row.lytSlots, true)
            val slot = subject.activities.orEmpty().find { it.activityName == column }?.toSlot(subject.subjectName)
            if (slot == null) cell.lytSlot.visibility = View.INVISIBLE else cell.show(slot)
        }
    }

    /** The subject on a grey band, with its activities and their rubrics below it. */
    private fun addSubject(subject: ExamTimetableSubject) {
        val band = ItemExamSubjectBinding.inflate(layoutInflater, binding.lytSubjects, true)
        band.showSubject(subject)
        band.lytSlots.isVisible = false
        band.lytSubject.layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
        band.lytSubject.setBackgroundResource(R.color.communication_player_bg)
        subject.activities.orEmpty().forEach { activity ->
            val rubrics = activity.rubrics.orEmpty()
            if (rubrics.isEmpty()) addSlot(activity.toSlot(subject.subjectName), null)
            rubrics.forEach { addSlot(it.toSlot(subject.subjectName), activity.activityName) }
        }
    }

    private fun addSlot(slot: ExamSlot, activity: String?) {
        val item = ExamTimeTableActivityItemBinding.inflate(layoutInflater, binding.lytSubjects, true)
        item.root.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        item.lineStart.isVisible = false
        item.lineBottom.isVisible = true
        item.lytSlot.updatePaddingRelative(start = resources.getDimensionPixelSize(R.dimen.sixteen))
        item.lblActivity.showOrHide(activity)
        item.lblSlot.showOrHide(slot.name)
        item.show(slot)
    }

    private fun ItemExamSubjectBinding.showSubject(subject: ExamTimetableSubject) {
        lblSubject.text = subject.subjectName
        lblTotalMarks.text =
            getString(R.string.sc_ex_fact, getString(R.string.total_marks), subject.total_mark.asMark().orDash())
    }

    private fun ExamTimeTableActivityItemBinding.show(slot: ExamSlot) {
        val context = this@ExamTimeTableViewDetails
        lblDay.text = slot.day(context)
        lblMonth.showOrHide(slot.monthAndYear(context))
        lblSession.text = getString(R.string.sc_ex_fact, getString(R.string.session), slot.session(context))
        lytSlot.setOnClickListener { openSheet(slot, lytSlot) }
    }

    /** [cell] stays marked while its sheet is open. */
    private fun openSheet(slot: ExamSlot, cell: View) {
        val sheet = BottomSheetExamRubricBinding.inflate(layoutInflater)
        sheet.lblSlot.text = slot.name
        sheet.lblSubject.showOrHide(slot.subject)
        sheet.lblDay.text = slot.day(this)
        sheet.lblMonth.text = slot.monthAndYear(this)
        sheet.lblWeekday.text = slot.weekday(this)
        sheet.lytMonth.isVisible = slot.monthAndYear(this) != null
        slot.facts(this).forEach { (name, value) ->
            val fact = ItemCertificateFactBinding.inflate(layoutInflater, sheet.lytFacts, true)
            fact.lytFact.stackOnLargeText()
            if (isLargeText) fact.lblValue.textAlignment = View.TEXT_ALIGNMENT_VIEW_START // under its name
            fact.lblName.text = name
            fact.lblValue.text = value
        }
        val dialog = Dialog(this, R.style.ScPickerSheet)
        sheet.imgClose.setOnClickListener { dialog.dismiss() }
        cell.isSelected = true
        dialog.setOnDismissListener { cell.isSelected = false }
        dialog.showAsScSheet(this, sheet.root)
    }

    companion object {
        const val EXTRA_EXAM = "reciever_exam_data"
    }
}
