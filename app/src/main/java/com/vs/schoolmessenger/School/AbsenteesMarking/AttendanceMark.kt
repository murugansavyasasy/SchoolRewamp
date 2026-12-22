package com.vs.schoolmessenger.School.AbsenteesMarking

import android.content.Intent
import android.graphics.PorterDuff
import android.text.Editable
import android.text.Spannable
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesMarkingAdapter.AttendanceStudentReportAdapter
import com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesMarkingModel.MarkAttendanceDataSending
import com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesMarkingModel.StudentAttendanceReportData
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.Constant.isAcademicYearList
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.AttendanceMarkBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Mark student attendance (Module 7 redesign).
 * Mark attendance tab: calendar (today minus 1 year .. today) -> academic year -> Full day / Half day ->
 * "Standards" list (get-standards, one row per class-section) -> Mark opens AbsenteesStudentMark.
 * Reports tab: same calendar / year / list; a class row shows that class's report for the picked date here.
 * Nothing is passed by Intent: the picked class, date and type go through Constant.isMarkAttendanceDataSending
 * (isSaveMarkAttendanceDetails), as before.
 */
class AttendanceMark : BaseActivity<AttendanceMarkBinding>(), View.OnClickListener {

    lateinit var mAdapter: AttendanceStudentReportAdapter
    private var studentsList: List<StudentAttendanceReportData> = emptyList()
    private var appViewModel: App? = null
    private var isAccessToken: String? = null
    private var isStandardName: String? = null
    private var isSectionName: String? = null
    var isAcademicYear: List<AcademicYear>? = null
    var AllPresent = ""
    var SessionType = ""
    var AttendanceType = ""
    var fromDate = ""
    var toDate = ""
    private var isSelectedDate: LocalDate? = null

    private var isStaffDetails: StaffDetails? = null
    var isAcademicYearId = -1

    var SelectedDate: String? = null
    private var isStandardId: Int? = null
    private var SectionID: Int? = null

    /** true = Reports tab */
    private var callApi = false

    private lateinit var classAdapter: AttendanceClassAdapter
    private var yearPopup: PopupWindow? = null

    // Selected date label, e.g. "Tue, Dec 15 2026" (device locale)
    private val dateLabelFormatter = DateTimeFormatter.ofPattern("EEE, MMM d yyyy", Locale.getDefault())

    override fun getViewBinding(): AttendanceMarkBinding {
        return AttendanceMarkBinding.inflate(layoutInflater)
    }

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)
        // Reports search field: keep it above the keyboard
        keepContentAboveKeyboard()
        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        binding.toolbarLayout.imgBack.setOnClickListener(this)
        AttendanceType = Constant.fullDay
        // Today is picked at start: sets SelectedDate ("dd-MM-yyyy", sent to the APIs) and the date label
        onDateSelected(LocalDate.now())
        binding.imgInfo.setColorFilter(
            ContextCompat.getColor(this, R.color.sc_primary_strong),
            PorterDuff.Mode.SRC_IN
        )

        binding.lblFullDay.setOnClickListener(this)
        binding.lblHalfDay.setOnClickListener(this)
        binding.lblFirstHalf.setOnClickListener(this)
        binding.lblSecondHalf.setOnClickListener(this)
        binding.rytAcademicYear.setOnClickListener(this)
        binding.imgCloseReport.setOnClickListener(this)
        showAttendanceType()

        isStaffDetails = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffDetails!!.access_token
        // Title = the menu name from the dashboard; subtitle = the chosen school (StaffDetails)
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.visibility = View.VISIBLE
        binding.toolbarLayout.lblSchoolName.text = isStaffDetails!!.school_name

        // Calendar: same range as before (one year back .. today); days after today can't be picked
        val today = LocalDate.now()
        AttendanceMarkCalendar(
            monthTitle = binding.lblCalendarMonth,
            prevButton = binding.imgPrevMonth,
            nextButton = binding.imgNextMonth,
            grid = binding.lnrCalendarGrid,
            minDate = today.minusYears(1),
            maxDate = today,
            selected = today,
            onDateSelected = ::onDateSelected
        )

        // Standards list: one row per class-section of get-standards
        classAdapter = AttendanceClassAdapter { row -> onClassPicked(row) }
        binding.rcyClasses.layoutManager = LinearLayoutManager(this)
        binding.rcyClasses.adapter = classAdapter
        binding.rcyClasses.isNestedScrollingEnabled = false

        binding.imgSearchicon.setOnClickListener {
            binding.txtSearchBox.text.clear()
            binding.rytSearchbox.visibility =
                if (binding.rytSearchbox.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            hideKeyboard()
        }

        binding.imgInfo.setOnClickListener {
            showCustomPopupMenu()
        }

        binding.lnrTabOneName.setOnClickListener { selectTab(reports = false) }
        binding.lnrTabTwoName.setOnClickListener { selectTab(reports = true) }
        selectTab(reports = false)

        binding.txtSearchBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filter(s.toString())
            }
        })

        // Academic years: Constant.isAcademicYearList (get-academic-year-list, current year first)
        isAcademicYear = isAcademicYearList
        isAcademicYear?.firstOrNull()?.let { selectAcademicYear(it, reload = false) }
        isGetStandardSection()

        appViewModel!!.isStandardSectionList?.observe(this) { response ->
            Constant.hideLoading(this@AttendanceMark)
            if (response != null && response.status) {
                val rows = AttendanceClassRow.from(response.data)
                classAdapter.submit(rows, callApi)
                if (rows.isEmpty()) showNoStandards(null) else binding.lytNoDataFound1.visibility = View.GONE
            } else {
                classAdapter.submit(emptyList(), callApi)
                showNoStandards(response?.message)
            }
            // The year changed: a report that was open belongs to the old list
            closeReport()
        }

        appViewModel!!.isGetStudentAttendanceReportData?.observe(this) { response ->
            Constant.hideLoading(this@AttendanceMark)
            if (response != null) {
                if (response.status) {
                    studentsList = response.data.get(0).attd_report

                    if (response.data.get(0).holiday_message != "") {
                        binding.marqueeText.visibility = View.VISIBLE
                        binding.marqueeText.isSelected = true
                        setMarqueeText(
                            binding.marqueeText,
                            "📢 ${response.data.get(0).holiday_message}"
                        )
                    } else {
                        binding.marqueeText.visibility = View.GONE
                    }

                    if (studentsList.isNotEmpty()) {
                        ShowData()
                        loadStudentReport(studentsList)
                        binding.imgSearchicon.visibility = View.VISIBLE
                        binding.rytInfoDetails.visibility = View.VISIBLE
                        binding.lnrAttendancePercentageRate.visibility = View.VISIBLE
                    } else {
                        if (response.message == Constant.This_day_is_marked_as_a_holiday) {
                            ErrorMessage(response.message, R.drawable.no_holiday_message)
                        } else {
                            ErrorMessage(response.message, R.drawable.no_attendance_taken)
                        }
                        binding.rcyAttendanceReport.visibility = View.GONE
                        binding.imgSearchicon.visibility = View.GONE
                        binding.rytInfoDetails.visibility = View.GONE
                        binding.lnrAttendancePercentageRate.visibility = View.GONE
                    }
                } else {
                    binding.marqueeText.visibility = View.GONE

                    if (response.message == Constant.Attendance_has_not_been_taken_yet) {
                        ErrorMessage(response.message, R.drawable.no_attendance_taken)
                    } else {
                        ErrorMessage(response.message, R.drawable.no_holiday_message)
                    }
                    binding.rcyAttendanceReport.visibility = View.GONE
                    binding.imgSearchicon.visibility = View.GONE
                    binding.rytInfoDetails.visibility = View.GONE
                    binding.lnrAttendancePercentageRate.visibility = View.GONE
                }
            } else {
                binding.rcyAttendanceReport.visibility = View.GONE
                ErrorMessage(
                    getString(R.string.something_went_wrong_please_try_again_later),
                    R.drawable.no_search_message
                )
                binding.imgSearchicon.visibility = View.GONE
                binding.rytInfoDetails.visibility = View.GONE
                binding.lnrAttendancePercentageRate.visibility = View.GONE
            }
        }
    }

    /** Mark attendance (reports = false) / Reports (reports = true) segment. */
    private fun selectTab(reports: Boolean) {
        callApi = reports
        binding.lnrTabOneName.isSelected = !reports
        binding.lnrTabTwoName.isSelected = reports
        binding.lnrTabOneName.isEnabled = reports
        binding.lnrTabTwoName.isEnabled = !reports
        hideKeyboard()
        // Full day / Half day only matters for marking
        showAttendanceType()
        classAdapter.setReportMode(reports)
        closeReport()
    }

    /** "No standards found." — the API message when one is sent, else the default text. */
    private fun showNoStandards(message: String?) {
        binding.lytNoDataFound1.visibility = View.VISIBLE
        binding.noDataFound1.text =
            if (message.isNullOrBlank()) getString(R.string.sc_atm_no_standards) else message
    }

    /** A class-section row was tapped: Mark tab opens the roster, Reports tab shows its report here. */
    private fun onClassPicked(row: AttendanceClassRow) {
        // Ids and names from get-standards (Standard / Section)
        isStandardId = row.standard.id
        isStandardName = row.standard.name
        SectionID = row.section.id
        isSectionName = row.section.name
        if (callApi) {
            binding.lblReportClassName.text = row.title
            binding.lnrStandards.visibility = View.GONE
            binding.lnrReportClass.visibility = View.VISIBLE
            binding.rytSearchbox.visibility = View.GONE
            binding.txtSearchBox.text.clear()
            loadData()
        } else {
            //We are saving the details in Data class to use in the next screen
            isSaveMarkAttendanceDetails()
            startActivity(Intent(this, AbsenteesStudentMark::class.java))
        }
    }

    /** Back from a class report to the Standards list. */
    private fun closeReport() {
        binding.lnrReportClass.visibility = View.GONE
        binding.lnrAttendanceReport.visibility = View.GONE
        binding.rytSearchbox.visibility = View.GONE
        binding.txtSearchBox.text.clear()
        binding.lnrStandards.visibility = View.VISIBLE
    }

    private fun showSelectedDate(date: LocalDate) {
        binding.AttendanceSelectedDate.text = date.format(dateLabelFormatter)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.txtSearchBox.windowToken, 0)
    }

    private fun setMarqueeText(textView: TextView, message: String) {
        textView.apply {
            text = message
            visibility = View.VISIBLE
            isSelected = true // start marquee

            //  Force marquee even if text is short
            post {
                val textWidth = paint.measureText(message)
                val viewWidth = width.toFloat()

                if (textWidth <= viewWidth) {
                    // Repeat text with spaces to make it scroll continuously
                    val repeatCount = ((viewWidth / textWidth) + 8).toInt().coerceAtLeast(3)
                    val repeatedText = (message + "     ").repeat(repeatCount)
                    text = repeatedText
                }

                // Re-enable marquee indefinitely
                isSelected = true
                marqueeRepeatLimit = -1 // -1 = infinite loop
            }
        }
    }

    private fun filter(text: String) {
        if (!::mAdapter.isInitialized) return
        val filteredList = if (text.isBlank()) {
            studentsList
        } else {
            val searchWords = text.trim().lowercase().split("\\s+".toRegex())
            studentsList.filter { student ->
                val fieldsToSearch = listOf(
                    student.student_name.lowercase(),
                    student.admission_no.lowercase(),
                )
                // Every search word must be found in one of the fields
                searchWords.all { word -> fieldsToSearch.any { field -> field.contains(word) } }
            }
        }

        if (filteredList.isNotEmpty()) {
            mAdapter.updateData(filteredList)
            ShowData()
        } else {
            binding.rcyAttendanceReport.visibility = View.GONE
            ErrorMessage(resources.getString(R.string.no_data_found), R.drawable.no_search_message)
        }
    }

    private fun isGetStandardSection() {
        Constant.showLoading(this@AttendanceMark)
        appViewModel!!.isGetStandardSection(isAccessToken!!.toString(), isAcademicYearId, this)
    }

    fun ErrorMessage(ErrorMessage: String, drawableRes: Int) {
        binding.lytNoDataFound.visibility = View.VISIBLE
        binding.noDataFound.text = ErrorMessage

        Glide.with(binding.imgStudentReportImage.context)
            .load(drawableRes)
            .placeholder(drawableRes)
            .into(binding.imgStudentReportImage)
    }

    fun ShowData() {
        binding.rcyAttendanceReport.visibility = View.VISIBLE
        binding.lytNoDataFound.visibility = View.GONE
    }

    private fun onDateSelected(selected: LocalDate) {
        SelectedDate = Constant.formatToUi2(selected.toString()) // "dd-MM-yyyy", sent to the APIs
        isSelectedDate = selected
        showSelectedDate(selected)
        // Reports tab with a class open: reload its report for the new day
        if (callApi && binding.lnrReportClass.visibility == View.VISIBLE) {
            binding.rytSearchbox.visibility = View.GONE
            binding.txtSearchBox.text.clear()
            loadData()
        }
    }

    override fun onClick(p0: View?) {
        when (p0?.id) {
            R.id.imgBack -> onBackPressed()

            R.id.lblFullDay -> {
                AttendanceType = Constant.fullDay
                SessionType = ""
                showAttendanceType()
            }

            R.id.lblHalfDay -> {
                AttendanceType = Constant.halfDay
                // Half day starts on the first half, as before
                if (SessionType.isEmpty()) SessionType = Constant.firstHalf
                showAttendanceType()
            }

            R.id.lblFirstHalf -> {
                SessionType = Constant.firstHalf
                showAttendanceType()
            }

            R.id.lblSecondHalf -> {
                SessionType = Constant.secondHalf
                showAttendanceType()
            }

            R.id.rytAcademicYear -> showAcademicYearDropdown()

            R.id.imgCloseReport -> closeReport()
        }
    }

    /** Full day / Half day (+ First half / Second half) segments; shown on the Mark attendance tab only. */
    private fun showAttendanceType() {
        val isHalf = AttendanceType == Constant.halfDay
        binding.lnrClasses1.visibility = if (callApi) View.GONE else View.VISIBLE
        binding.lnrClasses2.visibility = if (!callApi && isHalf) View.VISIBLE else View.GONE
        binding.lblFullDay.isSelected = !isHalf
        binding.lblHalfDay.isSelected = isHalf
        binding.lblFirstHalf.isSelected = SessionType == Constant.firstHalf
        binding.lblSecondHalf.isSelected = SessionType == Constant.secondHalf
    }

    /** Academic-year pill: dropdown of Constant.isAcademicYearList, the picked one has a check. */
    private fun showAcademicYearDropdown() {
        val years = isAcademicYear.orEmpty()
        if (years.isEmpty()) return
        val content = layoutInflater.inflate(R.layout.sc_atm_year_dropdown, null)
        val options = content.findViewById<LinearLayout>(R.id.lnrAtmYearOptions)
        val popup = PopupWindow(
            content,
            resources.getDimensionPixelSize(R.dimen.one_eighty_four),
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )
        years.forEach { year ->
            val row = layoutInflater.inflate(R.layout.item_atm_year_option, options, false)
            val picked = year.id == isAcademicYearId
            row.findViewById<TextView>(R.id.lblAtmYear).apply {
                text = year.year
                // design: picked year in brand, others in ink
                setTextColor(
                    ContextCompat.getColor(
                        this@AttendanceMark,
                        if (picked) R.color.sc_primary_strong else R.color.sc_ink
                    )
                )
            }
            row.findViewById<ImageView>(R.id.imgAtmYearCheck).visibility =
                if (picked) View.VISIBLE else View.INVISIBLE
            row.isSelected = picked
            row.setOnClickListener {
                popup.dismiss()
                if (year.id != isAcademicYearId) selectAcademicYear(year, reload = true)
            }
            options.addView(row)
        }
        // white card, radius 16, #DDE6F3 ring (design); the elevation draws its shadow
        popup.setBackgroundDrawable(ContextCompat.getDrawable(this, R.drawable.sc_atm_dropdown_bg))
        popup.elevation = resources.getDimension(R.dimen.twele)
        popup.setOnDismissListener { yearPopup = null }
        yearPopup = popup
        popup.showAsDropDown(binding.rytAcademicYear, 0, resources.getDimensionPixelSize(R.dimen.eight), Gravity.END)
    }

    private fun selectAcademicYear(year: AcademicYear, reload: Boolean) {
        isAcademicYearId = year.id
        binding.lblAcademicYear.text = year.year
        binding.rytAcademicYear.contentDescription = getString(R.string.sc_atm_academic_year_cd, year.year)
        if (reload) isGetStandardSection()
    }

    override fun onDestroy() {
        yearPopup?.dismiss()
        super.onDestroy()
    }

    private fun isSaveMarkAttendanceDetails() {
        val saveAttendanceData = MarkAttendanceDataSending(
            academic_year_id = isAcademicYearId,
            class_name = isStandardName!!,
            section_name = isSectionName!!,
            class_id = isStandardId.toString(),
            section_id = SectionID.toString(),
            all_present = AllPresent,
            attendance_type = AttendanceType,
            session_type = SessionType,
            attendance_date = SelectedDate!!
        )
        //We are Saving all the data in Constant as List Here
        Constant.isMarkAttendanceDataSending = saveAttendanceData
    }

    fun loadData() {
        //In API,we have From Date and To Date but we actually going to pass only One date in both From and To Date
        fromDate = SelectedDate.toString()
        toDate = SelectedDate.toString()

        mAdapter = AttendanceStudentReportAdapter(null, this, Constant.isShimmerViewShow)
        val layoutManager = LinearLayoutManager(this)
        layoutManager.isAutoMeasureEnabled = true
        binding.rcyAttendanceReport.layoutManager = layoutManager
        binding.rcyAttendanceReport.adapter = mAdapter
        binding.rcyAttendanceReport.isNestedScrollingEnabled = false
        binding.rcyAttendanceReport.overScrollMode = RecyclerView.OVER_SCROLL_NEVER

        if (SectionID != null && isStandardId != null) {
            binding.lnrAttendanceReport.visibility = View.VISIBLE
            appViewModel!!.getStudentAttendanceReport(
                isAccessToken!!,
                SectionID.toString(),
                fromDate,
                toDate,
                isStandardId.toString(),
                this
            )
        } else {
            binding.lnrAttendanceReport.visibility = View.GONE
        }
    }

    private fun loadStudentReport(studentReportData: List<StudentAttendanceReportData>) {

        // Calculate attendance stats
        var presentCount = 0
        var absentCount = 0
        var odCount = 0
        var lateCount = 0
        var validCount = 0

        var totalODStudents = 0

        for (student in studentReportData) {
            val statusParts = student.att_status
                ?.split("/")    // split P/A/OD/-
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it != "-" } ?: emptyList()

            // Count OD student once per student
            if (statusParts.any { it.equals("P~", true) }) {
                totalODStudents++
            }

            for (status in statusParts) {
                when {
                    status.equals("P", ignoreCase = true) -> presentCount++
                    status.equals("A", ignoreCase = true) -> absentCount++
                    status.equals("OD", ignoreCase = true) -> odCount++
                    status.equals("P~", ignoreCase = true) -> lateCount++
                }
                validCount++
            }
        }

// Calculate percentages safely
        val presentPlusLateCount = presentCount + lateCount

        val presentPlusLatePercentage =
            if (validCount > 0) (presentPlusLateCount * 100f) / validCount else 0f

        val absentPercentage = if (validCount > 0) (absentCount * 100f) / validCount else 0f
        val odPercentage = if (validCount > 0) (odCount * 100f) / validCount else 0f
        val presentPlusLateFormatted = String.format("%.1f", presentPlusLatePercentage)

        val absentFormatted = String.format("%.1f", absentPercentage)
        val odFormatted = String.format("%.1f", odPercentage)
        binding.lblPresentRate.text = "$presentPlusLateFormatted%"
        binding.lblAbsentRate.text = "$absentFormatted%"
        binding.lblODRate.text = "$odFormatted%"


        // Show total OD students
        binding.lblLateRate.text =
            "\uD83D\uDC68\uD83C\uDFFB\u200D\uD83C\uDF93" + " " + totalODStudents.toString()

        mAdapter =
            AttendanceStudentReportAdapter(studentReportData, this, Constant.isShimmerViewDisable)

        binding.rcyAttendanceReport.adapter = mAdapter

    }


    private fun showCustomPopupMenu() {
        val inflater = LayoutInflater.from(this)
        val popupView = inflater.inflate(R.layout.dialog_attendance_status, null)
        val container = popupView.findViewById<LinearLayout>(R.id.containerIcons)

        val items = listOf(
            Triple("-", getString(R.string.not_taken), R.drawable.report_nottaken_icon),
            Triple("P", getString(R.string.present), R.drawable.report_present_icon),
            Triple("OD", getString(R.string.OD), R.drawable.report_od_icon),
            //            Triple("LA", getString(R.string.Late_2), R.drawable.report_latercomer_icon),
            Triple(
                "P ᴸᴬ",
                getString(R.string.present_late),
                R.drawable.report_present_icon
            ), // Late
            Triple("A", getString(R.string.absent), R.drawable.report_absent_icon),
        )

        val popupWindow = PopupWindow(
            popupView,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )

        // --- Header FN / AN block ---
        val headerTextView = TextView(this).apply {
            setPadding(18, 12, 16, 12)
            setTextColor(ContextCompat.getColor(this@AttendanceMark, android.R.color.black))

            val text = SpannableStringBuilder()

            val fnLabel = "FN : "
            val fnValue = context.getString(R.string.forenoon)
            val anLabel = " / AN : "
            val anValue = context.getString(R.string.afternoon)

            val fnLabelStart = text.length
            text.append(fnLabel)
            text.setSpan(
                AbsoluteSizeSpan(16, true),
                fnLabelStart,
                text.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            val fnValueStart = text.length
            text.append(fnValue)
            text.setSpan(
                AbsoluteSizeSpan(13, true),
                fnValueStart,
                text.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            val anLabelStart = text.length
            text.append(anLabel)
            text.setSpan(
                AbsoluteSizeSpan(16, true),
                anLabelStart,
                text.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            val anValueStart = text.length
            text.append(anValue)
            text.setSpan(
                AbsoluteSizeSpan(13, true),
                anValueStart,
                text.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            textAlignment = TextView.TEXT_ALIGNMENT_VIEW_START
            this.text = text
        }

        container.addView(headerTextView)


        for ((code, title, iconRes) in items) {
            val itemView = inflater.inflate(R.layout.item_popup_icon_text, container, false)
            val txtInside = itemView.findViewById<TextView>(R.id.txtInsideIcon)
            val txtTitle = itemView.findViewById<TextView>(R.id.txtTitle)

            txtTitle.text = title

            // Background icon
            if (iconRes != 0) {
                txtInside.setBackgroundResource(iconRes)
            } else {
                txtInside.background = null
            }

            //we are Applying P ᴸᴬ special color
            if (code == "P ᴸᴬ") {

                val text = "P ᴸᴬ"
                val spannable = SpannableString(text)

                // P = white
                spannable.setSpan(
                    ForegroundColorSpan(ContextCompat.getColor(this, android.R.color.white)),
                    0, 1,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )

                // ᴸᴬ = dark_orange
                spannable.setSpan(
                    ForegroundColorSpan(ContextCompat.getColor(this, R.color.dark_orange)),
                    2, text.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )

                txtInside.text = spannable
            } else {
                // All other status → white text
                txtInside.setTextColor(ContextCompat.getColor(this, android.R.color.white))
                txtInside.text = code
            }

            itemView.setOnClickListener {
                popupWindow.dismiss()
            }

            container.addView(itemView)
        }

        popupWindow.setBackgroundDrawable(
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_popup_round
            )
        )
        popupWindow.elevation = 10f
        popupWindow.isOutsideTouchable = true
        popupWindow.showAsDropDown(binding.imgInfo, -30, 10)
    }


}