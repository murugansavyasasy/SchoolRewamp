package com.vs.schoolmessenger.School.AbsenteesReport

import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.AbsenteesReport.Adapter.AbsenteesReportDetailAdapter
import com.vs.schoolmessenger.School.AbsenteesReport.Adapter.AbsenteesStudentListDetailAdapter
import com.vs.schoolmessenger.School.AbsenteesReport.Model.AbsenteeData
import com.vs.schoolmessenger.School.AbsenteesReport.Model.AbsenteeStudentsResponse
import com.vs.schoolmessenger.School.AbsenteesReport.Model.AbsenteesResponse
import com.vs.schoolmessenger.School.AbsenteesReport.Model.ClassWise
import com.vs.schoolmessenger.School.AbsenteesReport.Model.SectionWise
import com.vs.schoolmessenger.School.AbsenteesReport.Model.Student
import com.vs.schoolmessenger.Utils.AppColors
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.AbsenteesReportBinding
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/** Absenteeism report: pick a day in the calendar, then a class section, to see who was absent. */
class AbsenteesReport : BaseActivity<AbsenteesReportBinding>() {

    /** One get-absentees-students-by-date request: the day as the API sent it, and the picked section. */
    private data class SectionRequest(val absentOn: String, val classId: String, val sectionId: String)

    private var appViewModel: App? = null
    private var accessToken = ""

    private val records = mutableMapOf<LocalDate, AbsenteeData>()
    private val monthMessages = mutableMapOf<YearMonth, String>() // loaded months; the API message when one has no data
    private val monthsToLoad = ArrayDeque<YearMonth>()
    private var loadingMonth: YearMonth? = null
    private var isDefaultDayPicked = false

    private var shownSection: SectionRequest? = null
    private var loadingSection: SectionRequest? = null

    private val dayFormat by lazy { DateTimeFormatter.ofPattern("EEE MMM dd, yyyy", Locale.getDefault()) }

    override fun getViewBinding(): AbsenteesReportBinding = AbsenteesReportBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name.orEmpty()

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel?.init()
        appViewModel?.getabsenteescountbydate?.observe(this) { onMonthLoaded(it) }
        appViewModel?.getabsenteesstudentbydate?.observe(this) { onStudentsLoaded(it) }

        binding.calendarView.setup(FIRST_DAY, onDayPicked = ::onDayPicked, onMonthsShown = ::loadMonths)
        showDay()
    }

    // ---- Months ----

    private fun loadMonths(months: Set<YearMonth>) {
        monthsToLoad += months.filter {
            it <= YearMonth.now() && it !in monthMessages && it != loadingMonth && it !in monthsToLoad
        }
        loadNextMonth()
    }

    /** One month at a time: the answer does not say which month it belongs to. */
    private fun loadNextMonth() {
        if (loadingMonth != null) return
        val month = monthsToLoad.removeFirstOrNull()
        loadingMonth = month
        if (month == null) {
            Constant.hideLoading(this)
            return
        }
        Constant.showLoading(this)
        appViewModel?.getabsenteescountbydate(accessToken, month.monthValue, month.year, this)
    }

    private fun onMonthLoaded(response: AbsenteesResponse?) {
        val month = loadingMonth
        loadingMonth = null
        if (month != null && response != null) monthMessages[month] = if (response.status) "" else response.message.orEmpty()
        if (response?.status == true) {
            response.data.orEmpty().forEach { day -> dateOf(day)?.let { records[it] = day } }
        }
        binding.calendarView.setRecordDays(records.keys.toSet())

        val selectedMonth = YearMonth.from(binding.calendarView.selectedDate)
        when {
            month == selectedMonth && !isDefaultDayPicked && response != null -> pickDefaultDay()
            month == selectedMonth -> showDay()
            response == null -> showToast(getString(R.string.Something_went_wrong_Please_try_again))
            binding.lnrEmpty.isVisible -> showDay() // this month may have a day to go to
        }
        loadNextMonth()
    }

    private fun dateOf(day: AbsenteeData): LocalDate? {
        if (sectionsOf(day).isEmpty()) return null
        return try {
            LocalDate.parse(day.absent_date_only.orEmpty().trim(), API_DATE)
        } catch (_: DateTimeParseException) {
            null // a day without a readable date can't be placed in the calendar
        }
    }

    /** Today when it has absentees, else the first day of this month that has. */
    private fun pickDefaultDay() {
        isDefaultDayPicked = true
        val today = binding.calendarView.selectedDate
        val firstRecord = records.keys.filter { YearMonth.from(it) == YearMonth.from(today) }.minOrNull()
        if (today in records || firstRecord == null) showDay() else binding.calendarView.select(firstRecord)
    }

    // ---- Day ----

    private fun onDayPicked(date: LocalDate) {
        isDefaultDayPicked = true
        loadMonths(setOf(YearMonth.from(date))) // again when it failed before
        showDay()
    }

    private fun sectionsOf(day: AbsenteeData?): List<Pair<ClassWise, SectionWise>> =
        day?.class_wise.orEmpty().flatMap { classWise -> classWise.section_wise.orEmpty().map { classWise to it } }

    private fun showDay() {
        val date = binding.calendarView.selectedDate
        val record = records[date]
        binding.lblSelectedDate.text = date.format(dayFormat)
        binding.lblTotalAbsent.isVisible = record != null
        binding.lnrDayReport.isVisible = record != null
        binding.lnrEmpty.isVisible = false
        shownSection = null
        if (record != null) showRecord(record) else showNoRecord(date)
    }

    private fun showRecord(record: AbsenteeData) {
        val total = record.total_absentees.orEmpty()
        val text = getString(R.string.sc_ab_total_absent, total)
        binding.lblTotalAbsent.text = SpannableString(text).apply {
            val start = text.lastIndexOf(total)
            setSpan(
                ForegroundColorSpan(AppColors.get(R.color.sc_danger)), start, start + total.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        val sections = sectionsOf(record)
        binding.rcySections.adapter = AbsenteesReportDetailAdapter(sections) { classWise, section ->
            showSection(record, classWise, section)
        }
        sections.firstOrNull()?.let { (classWise, section) -> showSection(record, classWise, section) }
    }

    private fun showNoRecord(date: LocalDate) {
        val month = YearMonth.from(date)
        if (month == loadingMonth || month in monthsToLoad) return
        val message = monthMessages[month]
        val nearest = records.keys.minByOrNull { abs(ChronoUnit.DAYS.between(it, date)) }
        binding.lblEmptyHint.isVisible = records.keys.any { YearMonth.from(it) == month }
        if (message != null) {
            showEmpty(message.ifBlank { getString(R.string.sc_ab_no_records) }, nearest)
            return
        }
        showEmpty(getString(R.string.Something_went_wrong_Please_try_again), nearest = null) {
            loadMonths(setOf(month))
            showDay()
        }
    }

    /** The button goes to the [nearest] day with absentees, or runs [onRetry] after a failed request. */
    private fun showEmpty(title: String, nearest: LocalDate?, onRetry: (() -> Unit)? = null) {
        binding.lnrEmpty.isVisible = true
        binding.lblEmptyTitle.text = title
        binding.lnrEmptyAction.isVisible = nearest != null || onRetry != null
        binding.imgEmptyAction.isVisible = nearest != null
        binding.lblEmptyAction.text =
            if (nearest != null) getString(R.string.sc_ab_go_to, nearest.format(dayFormat))
            else getString(R.string.sc_try_again)
        binding.lnrEmptyAction.setOnClickListener {
            if (nearest != null) binding.calendarView.select(nearest) else onRetry?.invoke()
        }
    }

    // ---- Section and its students ----

    private fun showSection(record: AbsenteeData, classWise: ClassWise, section: SectionWise) {
        val name = listOf(classWise.class_name, section.section_name).filterNot { it.isNullOrBlank() }.joinToString(" - ")
        val absent = section.absentCount
        val total = section.studentCount
        binding.lblClassSection.text = name
        binding.lblAbsentees.text = "${getString(R.string.Absentees)} : $absent"
        binding.lnrTotalStudents.isVisible = total != null
        binding.lblTotalStudents.text = "${getString(R.string.total_students)} : ${total ?: ""}"
        binding.seatsView.setSeats(total ?: 0, absent)
        binding.seatsView.contentDescription = getString(R.string.sc_ab_seats_cd, name, absent, total ?: 0)

        shownSection = SectionRequest(
            record.absent_date_only.orEmpty(), classWise.class_id.orEmpty(), section.section_id.orEmpty()
        )
        showStudents(emptyList(), isLoading = true)
        loadStudents()
    }

    /** One request at a time; a section picked meanwhile is loaded when the running request ends. */
    private fun loadStudents() {
        val request = shownSection ?: return
        if (loadingSection != null) return
        loadingSection = request
        appViewModel?.getabsenteesstudentbydate(
            accessToken, request.absentOn, request.classId, request.sectionId, this
        )
    }

    private fun onStudentsLoaded(response: AbsenteeStudentsResponse?) {
        val answered = loadingSection
        loadingSection = null
        if (response != null) addRewardPoints()
        if (answered != shownSection) {
            loadStudents()
            return
        }
        val students = if (response?.status == true) response.data.orEmpty() else emptyList()
        showStudents(students, isLoading = false)
        binding.lblStudentsMessage.isVisible = students.isEmpty()
        binding.lblStudentsMessage.text = when {
            response == null -> getString(R.string.Something_went_wrong_Please_try_again)
            response.message.isNullOrBlank() || response.status -> getString(R.string.no_student_found)
            else -> response.message
        }
    }

    private fun showStudents(students: List<Student>, isLoading: Boolean) {
        binding.lblStudentsMessage.visibility = View.GONE
        binding.rcyStudents.adapter = AbsenteesStudentListDetailAdapter(students, null, this, isLoading)
        binding.seatsView.setInitials(students.map { Constant.getFirstLetters(it.student_name.orEmpty()) })
    }

    private fun addRewardPoints() {
        val points = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@AbsenteesReport))
            addProperty(APIKeyNames.activity, Constant.add_points_abesntees_report)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", points, this)
    }

    private fun showToast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private companion object {
        /** The report starts here (same limit as before the redesign). */
        val FIRST_DAY: LocalDate = LocalDate.of(2020, 1, 1)
        val API_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH)
    }
}
