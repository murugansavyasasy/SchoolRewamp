package com.vs.schoolmessenger.School.SchoolStrength

import android.view.View
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.SchoolStrength.Adapter.SchoolStrengthAdapter
import com.vs.schoolmessenger.School.SchoolStrength.Model.SchoolData
import com.vs.schoolmessenger.School.SchoolStrength.Model.Standard
import com.vs.schoolmessenger.databinding.SchoolStrengthBinding
import java.util.Locale

/** Shows the strength of one academic year: summary, half circle and the standards. */
class SchoolStrengthReport(private val binding: SchoolStrengthBinding, private val style: StrengthStyle) {

    private val context = binding.root.context

    fun show(data: SchoolData, standards: List<Standard>) {
        showTotal(data)
        showStudents(data)
        showStaffs(data)
        showGauge(data.totalStaff.toCount(), data.totalStudents.toCount())
        binding.lblOverview.isVisible = standards.isNotEmpty()
        binding.rcyStandards.adapter = SchoolStrengthAdapter(standards, style)
    }

    private fun showTotal(data: SchoolData) {
        val staff = data.totalStaff.toCount()
        val students = data.totalStudents.toCount()
        val lastStaff = data.previous?.total_staff_strength?.toCount()
        val lastStudents = data.previous?.total_student_strength?.toCount()
        val lastTotal = if (lastStaff == null || lastStudents == null) null else lastStaff + lastStudents
        style.showNumber(binding.lblTotal, (staff + students).toString(), context.getString(R.string.total), TOTAL_LABEL_SCALE)
        style.showGrowth(binding.lblTotalGrowth, staff + students, lastTotal, data.previous?.message)
        style.showCount(binding.lblStaffCount, context.getString(R.string.Staffs), data.totalStaff, style.staff)
        style.showCount(binding.lblStudentCount, context.getString(R.string.Students), data.totalStudents, style.student)
        binding.barTotal.setParts(
            StrengthBarView.Part(staff, style.staff),
            StrengthBarView.Part(students, style.student)
        )
        binding.barTotal.grow()
        binding.lnrReport.doOnPreDraw { alignToStudents() }
    }

    /** The students label and the funnel start where the students part of the bar starts. */
    private fun alignToStudents() {
        val isRtl = binding.root.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val start = binding.barTotal.startOf(style.student)
        binding.frmStudents.background =
            start?.let { StrengthFunnelDrawable(context.resources, style.student, it, isRtl) }

        val label = binding.lblStudentCount
        val row = binding.flxTotalLabels
        val isBelow = label.top >= binding.lblStaffCount.bottom
        val labelStart = if (isRtl) row.width - label.right else label.left
        val room = row.width - label.width - labelStart
        val shift = if (start == null || isBelow) 0f else (start - labelStart).coerceIn(0f, room.coerceAtLeast(0).toFloat())
        label.translationX = if (isRtl) -shift else shift
        keepClearOfFunnelEdge(start ?: 0f, isRtl)
    }

    /** With few students the slanted funnel edge reaches the "8 Students" text, so the text moves past it. */
    private fun keepClearOfFunnelEdge(funnelStart: Float, isRtl: Boolean) {
        val label = binding.lblStudents
        val growth = binding.lblStudentGrowth
        val row = binding.flxStudents
        val textTop = row.top + label.top + label.baseline - label.textSize * CAPITAL_HEIGHT
        val edge = funnelStart * (1 - textTop / binding.frmStudents.height)
        val labelStart = binding.frmStudents.paddingStart + if (isRtl) row.width - label.right else label.left
        val gap = context.resources.getDimension(R.dimen.six)
        val isGrowthBelow = growth.top >= label.bottom
        val room = when {
            isGrowthBelow -> row.width - label.width
            isRtl -> label.left - growth.right
            else -> growth.left - label.right
        } - gap
        val shift = (edge + gap - labelStart).coerceIn(0f, room.coerceAtLeast(0f))
        label.translationX = if (isRtl) -shift else shift
    }

    private fun showStudents(data: SchoolData) {
        style.showNumber(binding.lblStudents, data.totalStudents.orZero(), context.getString(R.string.Students), LABEL_SCALE)
        style.showGrowth(
            binding.lblStudentGrowth, data.totalStudents.toCount(),
            data.previous?.total_student_strength?.toCount(), data.previous?.message
        )
        style.showCount(binding.lblBoys, context.getString(R.string.boys), data.boys, style.student)
        style.showCount(binding.lblGirls, context.getString(R.string.girls), data.girls, style.female)
        style.showCount(binding.lblOtherStudents, context.getString(R.string.lblOthers), data.otherStudents, style.other)
        binding.barStudents.setParts(
            StrengthBarView.Part(data.boys.toCount(), style.student),
            StrengthBarView.Part(data.girls.toCount(), style.female),
            StrengthBarView.Part(data.otherStudents.toCount(), style.other)
        )
        binding.barStudents.grow()
        binding.frmStudents.alpha = 0f
        binding.frmStudents.animate().alpha(1f).setStartDelay(FUNNEL_DELAY_MS).setDuration(FUNNEL_MS)
    }

    private fun showStaffs(data: SchoolData) {
        style.showNumber(binding.lblStaffs, data.totalStaff.orZero(), context.getString(R.string.Staffs), LABEL_SCALE)
        style.showGrowth(
            binding.lblStaffGrowth, data.totalStaff.toCount(),
            data.previous?.total_staff_strength?.toCount(), data.previous?.message
        )
        style.showCount(binding.lblMaleStaff, context.getString(R.string.male), data.maleStaff, style.staff)
        style.showCount(binding.lblFemaleStaff, context.getString(R.string.female), data.femaleStaff, style.female)
        style.showCount(binding.lblOtherStaff, context.getString(R.string.lblOthers), data.otherStaff, style.other)
        binding.barStaffs.setParts(
            StrengthBarView.Part(data.maleStaff.toCount(), style.staff),
            StrengthBarView.Part(data.femaleStaff.toCount(), style.female),
            StrengthBarView.Part(data.otherStaff.toCount(), style.other)
        )
        binding.barStaffs.grow()
    }

    private fun showGauge(staff: Int, students: Int) {
        val total = staff + students
        binding.gauge.setStrength(staff, students, style)
        binding.lblGaugeTotal.text = total.toString()
        binding.lblStaffShare.text = shareText(staff, total, R.string.Staffs)
        binding.lblStudentShare.text = shareText(students, total, R.string.Students)
        binding.lblStaffShare.setTextColor(style.staffText)
        style.tintIcon(binding.lblStaffShare, style.staffText)
    }

    /** "7 Staffs (46.7%)"; without anyone there is no share to show. */
    private fun shareText(count: Int, total: Int, label: Int): String {
        val name = "$count ${context.getString(label)}"
        return if (total == 0) name else "$name (${String.format(Locale.ENGLISH, "%.1f", count * 100f / total)}%)"
    }

    private companion object {
        const val TOTAL_LABEL_SCALE = 0.39f
        const val LABEL_SCALE = 0.57f
        const val CAPITAL_HEIGHT = 0.7f
        const val FUNNEL_DELAY_MS = 420L
        const val FUNNEL_MS = 520L
    }
}
