package com.vs.schoolmessenger.Parent.Timetable

import android.content.res.ColorStateList
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ItemPeriodBinding
import com.vs.schoolmessenger.databinding.TimeTableBinding
import java.time.DayOfWeek
import java.time.LocalDate

/** The lessons and breaks of the chosen child, one day of the week at a time. It opens on today. */
class TimeTable : BaseActivity<TimeTableBinding>() {

    override fun getViewBinding(): TimeTableBinding = TimeTableBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private lateinit var weekStrip: WeekStrip
    private val timetableRequest = LatestRequest<DayOfWeek> { day ->
        Constant.showLoading(this)
        appViewModel?.getTimeTable(accessToken, day.value, this) // the API also counts from 1, Monday
    }

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.timetable))
        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isTimeTabletList?.observe(this, ::onLoaded)
        }
        val today = LocalDate.now()
        binding.lblToday.text = today.format(Constant.EEE_comma_dd_MMM_yy, ScPickerSheet.localeOf(this))
        val week = List(DayOfWeek.values().size) { today.plusDays(it.toLong()) }
        weekStrip = WeekStrip(binding.lytWeek, week, ::loadDay)
        loadDay()
    }

    private fun loadDay() {
        binding.lblDay.text = weekStrip.chosen.format("EEEE", ScPickerSheet.localeOf(this))
        binding.lblNothing.isVisible = false
        showOnly(null)
        timetableRequest.ask(weekStrip.chosen.dayOfWeek)
    }

    private fun onLoaded(answer: TimeTableResponse?) {
        Constant.hideLoading(this)
        if (!timetableRequest.isAnswered()) return
        if (answer == null) {
            showOnly(binding.lytEmpty.root)
            binding.lytEmpty.showSign(getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadDay)
            return
        }
        val periods = if (answer.status) answer.data.orEmpty() else emptyList()
        if (periods.isEmpty()) {
            val message = answer.message?.takeUnless { it.isBlank() }
            binding.lblNothing.showOrHide(message ?: getString(R.string.no_timetable_available))
            binding.ghostWeek.show(GhostRows.WEEK, weekStrip.column)
            showOnly(binding.ghostWeek)
            return
        }
        binding.lytPeriods.removeAllViews()
        periods.forEach(::addPeriod)
        showOnly(binding.lytPeriods)
        addRewardPoints()
    }

    private fun addPeriod(period: TimeTableListData) {
        val row = ItemPeriodBinding.inflate(layoutInflater, binding.lytPeriods, true)
        val isBreak = period.hour_type == Constant.two
        val title = period.subject_name.takeUnless { isBreak || it.isNullOrBlank() } ?: period.name
        val staff = if (isBreak) period.staff_name else period.facalty_name
        row.lblStart.showOrHide(leftToRight(period.start_time))
        row.lblEnd.showOrHide(leftToRight(period.end_time))
        row.lblSubject.text = title.takeUnless { it.isNullOrBlank() } ?: Constant.iffin
        row.lblDetail.showOrHide(joinWithLine(listOf(period.name.takeUnless { it == title }, staff)))
        row.lblDuration.showOrHide(leftToRight(period.duration))
        if (isBreak) {
            row.lytPeriod.setBackgroundColor(ContextCompat.getColor(this, R.color.color_f2f4f7))
            row.bar.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.sc_radio_ring))
        }
        row.bar.isVisible = !isLargeText // the parts are below each other then
        row.lytPeriod.stackOnLargeText()
    }

    private fun showOnly(part: View?) {
        listOf(binding.lytPeriods, binding.ghostWeek, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@TimeTable))
            addProperty(APIKeyNames.activity, Constant.add_points_view_time_table)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints(accessToken, request, this)
    }
}
