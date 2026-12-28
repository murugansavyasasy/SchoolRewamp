package com.vs.schoolmessenger.Parent.Attendance

import android.app.Activity
import android.content.Intent
import android.text.style.RelativeSizeSpan
import android.view.View
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updatePaddingRelative
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Dashboard.Parent.ParentDashboard
import com.vs.schoolmessenger.Parent.Attendance.AttendanceReport.AttendanceReport
import com.vs.schoolmessenger.Parent.Attendance.Model.getStudentStats
import com.vs.schoolmessenger.Parent.Attendance.Model.getStudentStatsData
import com.vs.schoolmessenger.Parent.EventsHolidays.HolidayActivity.Holidays
import com.vs.schoolmessenger.Parent.RequestLeave.LeaveRequest
import com.vs.schoolmessenger.Parent.RequestLeave.NewLeaveRequest
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.AttendanceBinding
import com.vs.schoolmessenger.databinding.ItemAttendanceLinkBinding
import java.time.LocalDate
import kotlin.math.roundToInt

/** Attendance of the child: this week, the numbers of the year, and the ways to ask for leave and to see it. */
class Attendance : BaseActivity<AttendanceBinding>() {

    private var appViewModel: App? = null

    override fun getViewBinding() = AttendanceBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        if (isLargeText) giveNumbersTheirOwnRow()

        binding.btnRequestLeave.setOnClickListener { open(NewLeaveRequest::class.java) }
        binding.lnkRequests.show(R.string.leave_requests, R.drawable.ic_sc_list, LeaveRequest::class.java)
        binding.lnkHistory.show(R.string.leave_history, R.drawable.ic_sc_nb_history, AttendanceReport::class.java)
        binding.lnkHolidays.show(R.string.HoliDay, R.drawable.ic_sc_nb_calendar_blank, Holidays::class.java)

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isStudentStats?.observe(this, ::onStatsAnswered)
        }
        loadStats()
    }

    private fun giveNumbersTheirOwnRow() {
        binding.lytStats.stackOnLargeText()
        binding.lytStats.children.forEach { it.updatePaddingRelative(start = 0) }
    }

    private fun ItemAttendanceLinkBinding.show(@StringRes name: Int, @DrawableRes icon: Int, page: Class<out Activity>) {
        lblLink.setText(name)
        imgLink.setImageResource(icon)
        root.setOnClickListener { open(page) }
    }

    private fun open(page: Class<out Activity>) = startActivity(Intent(this, page))

    private fun loadStats() {
        val token = SharedPreference.getChildDetails(this)?.access_token ?: return
        binding.lytEmpty.root.isVisible = false
        Constant.showLoading(this)
        appViewModel?.isStudentStats(token, this)
    }

    private fun onStatsAnswered(answer: getStudentStats?) {
        Constant.hideLoading(this)
        // Gson leaves the list null when the API does not send it
        val stats = answer?.takeIf { it.status }?.data.orEmpty().firstOrNull()
        when {
            stats != null -> showStats(stats)
            answer == null -> showEmpty(getString(R.string.Something_went_wrong_Please_try_again), ::loadStats)
            else -> showEmpty(answer.message.orEmpty().ifBlank { getString(R.string.no_data_found) })
        }
    }

    private fun showStats(stats: getStudentStatsData) {
        val today = LocalDate.now()
        val week = WeekDay.weekOf(stats.weekly_status, today)
        binding.week.root.isVisible = week.isNotEmpty()
        if (week.isNotEmpty()) binding.week.showWeek(week, today)

        val attended = stats.attendance_percentage.orEmpty().toDoubleOrNull() ?: 0.0
        val total = stats.total_working_days.takeIf { it > 0.0 } ?: 1.0
        val ongoing = (stats.completed_working_days / total * 100).roundToInt().coerceIn(0, 100)
        binding.lytStats.isVisible = true
        binding.lblAttendance.text = percent(attended.toString())
        binding.lblLeaveTaken.text = stats.absent_days.toString()
        binding.lblOngoing.text = percent(ongoing.toString())
    }

    private fun percent(number: String): CharSequence = buildSpannedString {
        append(number)
        inSpans(RelativeSizeSpan(PERCENT_SIZE)) { append("%") }
    }

    private fun showEmpty(message: String, onTryAgain: (() -> Unit)? = null) {
        listOf<View>(binding.week.root, binding.lytStats).forEach { it.isVisible = false }
        binding.lytEmpty.showSign(message, icon = R.drawable.ic_sc_calendar_check_duo, onTryAgain = onTryAgain)
    }

    override fun onBackPressed() {
        super.onBackPressed()
        val intent = Intent(this, ParentDashboard::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }

    private companion object {
        const val PERCENT_SIZE = 0.6f
    }
}
