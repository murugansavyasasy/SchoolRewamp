package com.vs.schoolmessenger.School.AbsenteesMarking

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.InsetDrawable
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesFinalListAdapter.AbsenteesFinalListAdapter
import com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesMarkingAdapter.AbsenteesMarkAdapter
import com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesMarkingModel.GetAttendanceDetails.GetAttendanceStudentListData
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.AbsenteesStudentMarkingBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Mark student attendance roster (design frames Attendance-Roster / RosterMarked / Confirm / ConfirmOD / Success).
 * Class, section, date, academic year and Full/Half day come from AttendanceMark via
 * Constant.isMarkAttendanceDataSending; students come from get-student-list. Submitting keeps the existing body.
 */
class AbsenteesStudentMark : BaseActivity<AbsenteesStudentMarkingBinding>(),
    AbsenteesSelectionListener,
    View.OnClickListener {

    lateinit var mAdapter: AbsenteesMarkAdapter
    private var appViewModel: App? = null
    private var studentsList: List<GetAttendanceStudentListData>? = null
    private var FilterAttendanceList: List<GetAttendanceStudentListData>? = null
    private var originalAttendanceList: List<GetAttendanceStudentListData>? = null
    private lateinit var isStandardName: String
    private lateinit var isSectionName: String
    private var AllPresent: String? = null
    private var isStaffDetails: StaffDetails? = null
    private lateinit var isAccessToken: String
    var isAcademicYearId = -1
    var isSectionId: String? = null
    var isFullDay: String? = null
    var isHalfDay: String? = null
    var isEditAttendance: Boolean? = null
    var isCurrentAttendanceType: String? = null

    // Name sort (design: one pill toggling A-Z / Z-A)
    private var sortAscending = true

    // Latest counts (summary card), reused by the success dialog
    private var presentCount = 0
    private var absentCount = 0
    private var odCount = 0

    override fun getViewBinding(): AbsenteesStudentMarkingBinding {
        return AbsenteesStudentMarkingBinding.inflate(layoutInflater)
    }

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)
        // applyScLightHeader restyles the first imgSearch / cbSelect it finds; keep this screen's design styling
        binding.toolbarLayout.imgSearch.imageTintList =
            ContextCompat.getColorStateList(this, R.color.sc_ink)
        binding.cbSelect.setButtonDrawable(R.drawable.sc_atr_checkbox_all)
        keepContentAboveKeyboard()

        binding.toolbarLayout.imgBack.setOnClickListener(this)
        binding.rytSend.setOnClickListener(this)
        binding.toolbarLayout.imgSearch.setOnClickListener(this)
        binding.imgCloseSearch.setOnClickListener(this)
        binding.lnrSort.setOnClickListener(this)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        isStaffDetails = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffDetails!!.access_token
        // All from AttendanceMark (Constant.isMarkAttendanceDataSending)
        isStandardName = Constant.isMarkAttendanceDataSending?.class_name.toString()
        isSectionName = Constant.isMarkAttendanceDataSending?.section_name.toString()
        isSectionId = Constant.isMarkAttendanceDataSending?.section_id
        isAcademicYearId = Constant.isMarkAttendanceDataSending?.academic_year_id!!
        binding.cbSelect.visibility = View.VISIBLE

        isHalfDay = Constant.isMarkAttendanceDataSending?.session_type
        isFullDay = Constant.isMarkAttendanceDataSending?.attendance_type

        if (isFullDay == Constant.halfDay) {
            isCurrentAttendanceType = isHalfDay
        } else {
            isCurrentAttendanceType = isFullDay
        }

        binding.cbSelect.setOnClickListener {
            mAdapter.setAllAbsent(binding.cbSelect.isChecked, isCurrentAttendanceType.toString())
            isCountAttendance()
        }

        binding.toolbarLayout.lblSchoolName.visibility = View.VISIBLE
        binding.toolbarLayout.lblParentToolBar.visibility = View.VISIBLE
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.text = isStandardName + "-" + isSectionName
        showSortState()

        appViewModel!!.isSendAbsenteeSMS?.observe(this) { response ->
            if (response != null) {
                Constant.hideLoading(this@AbsenteesStudentMark)
                Log.d("isSendAbsenteeSMS", response.message)
                if (response.status) {
                    showSuccessDialog(response.message)
                } else {
                    Constant.showRedirecttoAttendanceMark(getString(R.string.fail), response.message, this)
                }

                val mobileNumber = SharedPreference.getMobileNumber(this)
                val jsonObject = JsonObject().apply {
                    addProperty(APIKeyNames.mobile_number, mobileNumber)
                    addProperty(APIKeyNames.activity, Constant.add_points_mark_attendance)
                    addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
                    addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
                }
                Log.d("jsonObject", jsonObject.toString())
                appViewModel?.isAddRewardPoints("" ?: "", jsonObject, this)

            } else {
                Constant.hideLoading(this@AbsenteesStudentMark)
                Constant.showRedirecttoAttendanceMark(
                    getString(R.string.fail),
                    getString(R.string.something_went_wrong_please_try_again_later),
                    this
                )
            }
        }

        appViewModel!!.getAttendanceStudentList!!.observe(this) { response ->
            if (response != null) {
                if (response.status) {
                    binding.rytSearchBar.visibility = View.VISIBLE
                    binding.lnrSummary.visibility = View.VISIBLE
                    binding.recycleStudents.visibility = View.VISIBLE
                    binding.cbSelect.visibility = View.VISIBLE
                    binding.lnrFooter.visibility = View.VISIBLE
                    isEditAttendance = response.data.get(0).is_edit
                    // total_strength from get-student-list
                    binding.tvTotalStrengthCount.text =
                        response.data.get(0).total_strength
                            ?.toIntOrNull()
                            ?.let { String.format(Constant.time02d, it) }
                            ?: Constant.zero
                    // Shown in the design's name order (the sort pill starts on Name A-Z)
                    val students = sortByName(response.data.get(0).attd_details)
                    studentsList = students
                    FilterAttendanceList = students
                    originalAttendanceList = response.data.get(0).attd_details
                    loadStudentAbsenteesList(students)

                } else {
                    isEditAttendance = false
                    hideRoster()
                    ErrorMessage(response.message)
                }
            } else {
                isEditAttendance = false
                hideRoster()
                ErrorMessage(getString(R.string.no_student_found))
            }

            if (isEditAttendance!!) {
                binding.lblSend.text = getString(R.string.edit_and_save_attendance)
            } else {
                binding.lblSend.text = getString(R.string.confirm_submit_attendance)
            }
        }

        binding.txtSearchMenu.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filter(s.toString())
                binding.cbSelect.visibility =
                    if (!s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
        })

        isLoadData()
    }

    /** No students (API status false / no response): only the message stays. */
    private fun hideRoster() {
        binding.tvTotalStrengthCount.text = "-"
        binding.toolbarLayout.imgSearch.visibility = View.GONE
        binding.rlaSortSearch.visibility = View.GONE
        binding.lnrSummary.visibility = View.GONE
        binding.rytSearchBar.visibility = View.GONE
        binding.recycleStudents.visibility = View.GONE
        binding.cbSelect.visibility = View.GONE
        binding.lnrFooter.visibility = View.GONE
    }

    // ---- Search (header search button shows the field; filter by name, admission no, roll no) ----

    private fun openSearch() {
        binding.rlaSortSearch.visibility = View.VISIBLE
        binding.txtSearchMenu.requestFocus()
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(binding.txtSearchMenu, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeSearch() {
        binding.txtSearchMenu.text.clear()
        binding.rlaSortSearch.visibility = View.GONE
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.txtSearchMenu.windowToken, 0)
    }

    private fun filter(text: String) {
        if (!::mAdapter.isInitialized) return
        val searchWords = text.trim().lowercase().split("\\s+".toRegex())

        val filteredList = if (searchWords.isEmpty() || searchWords.first().isBlank()) {
            FilterAttendanceList.orEmpty()
        } else {
            FilterAttendanceList.orEmpty().filter { student ->
                val fieldsToSearch = listOf(
                    student.name?.lowercase().orEmpty(),
                    student.admission_no?.lowercase().orEmpty(),
                    student.roll_no?.lowercase().orEmpty()
                )
                searchWords.all { word ->
                    fieldsToSearch.any { field -> field.contains(word) }
                }
            }
        }

        if (filteredList.isNotEmpty()) {
            ShowData()
            mAdapter.updateData(filteredList)
        } else {
            binding.recycleStudents.visibility = View.GONE
            ErrorMessage(getString(R.string.no_student_found))
        }
    }

    // ---- Sort (Name A-Z / Z-A) ----

    private fun sortByName(list: List<GetAttendanceStudentListData>): List<GetAttendanceStudentListData> =
        if (sortAscending) list.sortedBy { it.name?.lowercase() }
        else list.sortedByDescending { it.name?.lowercase() }

    private fun toggleSort() {
        sortAscending = !sortAscending
        showSortState()
        val current = FilterAttendanceList ?: return
        val sorted = sortByName(current)
        FilterAttendanceList = sorted
        studentsList = sorted
        if (::mAdapter.isInitialized) {
            val query = binding.txtSearchMenu.text?.toString().orEmpty()
            if (query.isBlank()) mAdapter.updateData(sorted) else filter(query)
        }
    }

    private fun showSortState() {
        val label = getString(if (sortAscending) R.string.nameasc else R.string.namedsc)
        binding.lblSort.text = label
        binding.imgSort.setImageResource(
            if (sortAscending) R.drawable.ic_sc_at_sort_az else R.drawable.ic_sc_at_sort_za
        )
        binding.lnrSort.contentDescription = getString(R.string.sc_atr_sort_cd, label)
    }

    fun ShowData() {
        binding.recycleStudents.visibility = View.VISIBLE
        binding.lytNoDataFound.visibility = View.GONE
    }

    fun ErrorMessage(ErrorMessage: String) {
        binding.lytNoDataFound.visibility = View.VISIBLE
        binding.noDataFound.text = ErrorMessage
    }

    fun isLoadData() {
        mAdapter = AbsenteesMarkAdapter(null, "", this, Constant.isShimmerViewShow, this)
        binding.recycleStudents.layoutManager = LinearLayoutManager(this)
        binding.recycleStudents.adapter = mAdapter
        binding.recycleStudents.isNestedScrollingEnabled = false
        appViewModel!!.getAttendanceStudentList(
            isAccessToken,
            Constant.isMarkAttendanceDataSending?.class_id.toString(),
            isSectionId!!.toString(),
            Constant.isMarkAttendanceDataSending?.attendance_date!!,
            Constant.isMarkAttendanceDataSending?.academic_year_id.toString(),
            isFullDay.toString(),
            this
        )
    }

    fun loadStudentAbsenteesList(studentsList: List<GetAttendanceStudentListData>) {
        if (studentsList.isNotEmpty()) {
            ShowData()
            binding.rytSearchBar.visibility = View.VISIBLE
            isCountAttendance()
            binding.toolbarLayout.imgSearch.visibility = View.VISIBLE
            mAdapter =
                AbsenteesMarkAdapter(
                    studentsList.toMutableList(),
                    isCurrentAttendanceType!!,
                    this,
                    Constant.isShimmerViewDisable,
                    this
                )
            binding.recycleStudents.adapter = mAdapter

            //we are checking whether all are marked as present or absent at initial time
            binding.cbSelect.isChecked = studentsList.all { student ->
                val parts = student.att_status.split("/")
                when (isCurrentAttendanceType) {
                    Constant.secondHalf -> parts.getOrNull(1)
                        ?.equals(Constant.school, ignoreCase = true) == true

                    Constant.firstHalf, Constant.fullDay -> parts.getOrNull(0)
                        ?.equals(Constant.school, ignoreCase = true) == true

                    else -> false
                }
            }

        } else {
            binding.toolbarLayout.imgSearch.visibility = View.GONE
            binding.recycleStudents.visibility = View.GONE
            binding.rytSearchBar.visibility = View.GONE
            ErrorMessage(getString(R.string.no_student_found))
        }
    }

    // ---- Confirm sheet (Absent / Late / OD tabs, Remove, Cancel / Confirm) ----

    private fun showResumeListDialog(selectedFinalList: List<GetAttendanceStudentListData>) {
        if (isFinishing || isDestroyed) return

        val dialogView = layoutInflater.inflate(R.layout.absentees_final_list, null)
        val sheet = BottomSheetDialog(this)
        sheet.setContentView(dialogView)
        sheet.setOnShowListener {
            sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(Color.TRANSPARENT)
        }
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.behavior.skipCollapsed = true

        val tabs = listOf<TextView>(
            dialogView.findViewById(R.id.tabOneName),
            dialogView.findViewById(R.id.tabTwoName),
            dialogView.findViewById(R.id.tabThreeName)
        )
        val rcFinalList = dialogView.findViewById<RecyclerView>(R.id.rcFinalList)
        val lytNoDataFound = dialogView.findViewById<LinearLayout>(R.id.lytNoDataFound)
        val frmEmptyTile = dialogView.findViewById<FrameLayout>(R.id.frmEmptyTile)
        val imgEmptyTile = dialogView.findViewById<ImageView>(R.id.imgEmptyTile)
        val imgEmptyOd = dialogView.findViewById<ImageView>(R.id.imgEmptyOd)
        val noDataFound = dialogView.findViewById<TextView>(R.id.noDataFound)

        // Tab order: Absent (A), Late (P~), OD — current half only
        val lists = listOf(
            filterByType(selectedFinalList, Constant.school).toMutableList(),
            filterByType(selectedFinalList, Constant.Late).toMutableList(),
            filterByType(selectedFinalList, Constant.OD).toMutableList()
        )
        val tabLabels = listOf(R.string.sc_atr_tab_absent, R.string.sc_atr_tab_late, R.string.sc_atr_tab_od)
        val emptyLabels =
            listOf(R.string.sc_atr_empty_absent, R.string.sc_atr_empty_late, R.string.sc_atr_empty_od)
        val tabLift = resources.getDimension(R.dimen.two)
        var activeTab = 0

        fun render() {
            tabs.forEachIndexed { i, tab ->
                tab.text = getString(tabLabels[i], lists[i].size)
                tab.isSelected = i == activeTab
                tab.elevation = if (i == activeTab) tabLift else 0f
            }
            val isEmpty = lists[activeTab].isEmpty()
            rcFinalList.visibility = if (isEmpty) View.GONE else View.VISIBLE
            lytNoDataFound.visibility = if (isEmpty) View.VISIBLE else View.GONE
            if (isEmpty) {
                val isOd = activeTab == 2
                frmEmptyTile.visibility = if (isOd) View.GONE else View.VISIBLE
                imgEmptyOd.visibility = if (isOd) View.VISIBLE else View.GONE
                imgEmptyTile.setImageResource(
                    if (activeTab == 0) R.drawable.ic_sc_at_smiley_duo else R.drawable.ic_sc_at_clock_duo
                )
                noDataFound.setText(emptyLabels[activeTab])
            }
        }

        fun showTab(index: Int) {
            activeTab = index
            rcFinalList.adapter = AbsenteesFinalListAdapter(lists[index]) { removed ->
                // Remove: back to present for the current half; roster counts and seats follow
                mAdapter.unselectStudents(listOf(removed))
                render()
            }
            render()
        }

        rcFinalList.layoutManager = LinearLayoutManager(this)
        tabs.forEachIndexed { i, tab -> tab.setOnClickListener { if (activeTab != i) showTab(i) } }
        showTab(0)

        dialogView.findViewById<View>(R.id.lblClose).setOnClickListener { sheet.dismiss() }
        dialogView.findViewById<View>(R.id.lblMarkAsAbsent).setOnClickListener {
            sheet.dismiss()
            isMarkAttendance()
        }

        sheet.show()
    }

    fun filterByType(
        list: List<GetAttendanceStudentListData>,
        type: String // "A", "OD", or "P~"
    ): List<GetAttendanceStudentListData> {
        return list.filter { student ->
            val parts = student.att_status.split("/")
            val status = when (isCurrentAttendanceType) {
                Constant.secondHalf -> parts.getOrNull(1)?.trim()
                Constant.firstHalf, Constant.fullDay -> parts.getOrNull(0)?.trim()
                else -> parts.getOrNull(0)?.trim()
            }
            status.equals(type, ignoreCase = true)
        }
    }

    // ---- Success dialog (design frame Attendance-Success) ----

    private fun showSuccessDialog(message: String) {
        if (isFinishing || isDestroyed) return

        val view = layoutInflater.inflate(R.layout.dialog_atr_success, null)
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(view)
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        dialog.window?.apply {
            val inset = resources.getDimensionPixelSize(R.dimen.twenty_two)
            setBackgroundDrawable(InsetDrawable(ColorDrawable(Color.TRANSPARENT), inset, 0, inset, 0))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        // message from send-absentees-sms-with-session-type
        view.findViewById<TextView>(R.id.lblSuccessMessage).text = message
        view.findViewById<TextView>(R.id.lblSuccessClass).text = "$isStandardName-$isSectionName"
        view.findViewById<TextView>(R.id.lblSuccessDate).text =
            formatAttendanceDate(Constant.isMarkAttendanceDataSending?.attendance_date)
        view.findViewById<TextView>(R.id.lblSuccessPresent).text = formatCount(presentCount)
        view.findViewById<TextView>(R.id.lblSuccessAbsent).text = formatCount(absentCount)
        view.findViewById<TextView>(R.id.lblSuccessOd).text = formatCount(odCount)

        view.findViewById<View>(R.id.lblSuccessOk).setOnClickListener {
            dialog.dismiss()
            val intent = Intent(this, AttendanceMark::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            startActivity(intent)
            finish()
        }

        dialog.show()
    }

    /** attendance_date is "dd-MM-yyyy" (set by AttendanceMark); shown as "Tue, Dec 15 2026". */
    private fun formatAttendanceDate(date: String?): String {
        if (date.isNullOrBlank()) return ""
        return try {
            val parsed = LocalDate.parse(date, DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH))
            parsed.format(DateTimeFormatter.ofPattern("EEE, MMM d yyyy", Locale.getDefault()))
        } catch (e: Exception) {
            date
        }
    }

    private fun formatCount(count: Int): String =
        if (count > 0) String.format(Constant.time02d, count) else Constant.zero

    override fun onPause() {
        super.onPause()
        Constant.stopDelay()
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imgBack -> {
                onBackPressed()
            }

            R.id.imgSearch -> {
                if (binding.rlaSortSearch.visibility == View.VISIBLE) closeSearch() else openSearch()
            }

            R.id.imgCloseSearch -> closeSearch()

            R.id.lnrSort -> toggleSort()

            R.id.rytSend -> {
                if (!studentsList.isNullOrEmpty()) {
                    showResumeListDialog(studentsList!!)
                }
            }
        }
    }

    private fun isMarkAttendance() {
        val hasAbsent = studentsList!!.any { student ->
            val attStatus = student.att_status ?: ""
            when (isCurrentAttendanceType) {
                Constant.fullDay -> attStatus.contains(Constant.school, ignoreCase = true)
                Constant.firstHalf -> attStatus.split("/").firstOrNull()
                    ?.equals(Constant.school, true) == true

                Constant.secondHalf -> attStatus.split("/").getOrNull(1)
                    ?.equals(Constant.school, true) == true

                else -> false
            }
        }

        AllPresent = if (hasAbsent) Constant.fullDay else Constant.allPresent

        Log.d("isSelectedIds", studentsList.toString())
        Log.d("AllPresent", AllPresent.toString())
        if (Constant.isMarkAttendanceDataSending?.class_id != "" && Constant.isMarkAttendanceDataSending?.section_id != ""
            && Constant.isMarkAttendanceDataSending?.attendance_date != null
        ) {
            if (Constant.isMarkAttendanceDataSending?.attendance_type == Constant.fullDay && Constant.isMarkAttendanceDataSending?.session_type == "") {
                isUpdateMarkAtttendance()

            } else if (Constant.isMarkAttendanceDataSending?.attendance_type == Constant.halfDay && Constant.isMarkAttendanceDataSending?.session_type!!.isNotEmpty()) {
                isUpdateMarkAtttendance()
            }
        } else {
            Constant.errorAlert(
                this,
                getString(R.string.Oops),
                getString(R.string.something_went_wrong_please_try_again_later)
            )
        }
    }

    private fun isUpdateMarkAtttendance() {
        val jsonObject = JsonObject().apply {
            addProperty(APIKeyNames.class_id, Constant.isMarkAttendanceDataSending?.class_id)
            addProperty(APIKeyNames.section_id, Constant.isMarkAttendanceDataSending?.section_id)
            addProperty(APIKeyNames.all_present, AllPresent)
            addProperty(
                APIKeyNames.attendance_type,
                Constant.isMarkAttendanceDataSending?.attendance_type
            )
            addProperty(
                APIKeyNames.session_type,
                Constant.isMarkAttendanceDataSending?.session_type
            )
            addProperty(
                APIKeyNames.attendance_date,
                Constant.isMarkAttendanceDataSending?.attendance_date
            )
            val studentArray = JsonArray().apply {
                studentsList?.forEach { student ->

                    val parts = student.att_status.split("/")
                    val status = when (Constant.isMarkAttendanceDataSending?.session_type) {
                        "SH" -> parts.getOrNull(1) ?: "" // second half
                        else -> parts.getOrNull(0) ?: "" // first half or full day
                    }

                    val splType = when (status.uppercase()) {
                        "P" -> "PRESENT"
                        "A" -> "ABSENT"
                        "OD" -> "OD"
                        "P~" -> "LATECOMER"
                        else -> "PRESENT"
                    }

                    add(JsonObject().apply {
                        addProperty(APIKeyNames.id, student.id.toString())
                        addProperty(APIKeyNames.spl_attendance_type, splType)
                    })
                }
            }

            add("student_details", studentArray)

            Log.d("AbsenteesStudentID", studentArray.toString())
            Log.d("AttendanceList", studentsList.toString())
        }
        Constant.showLoading(this)
        appViewModel?.isUpdateSendAbsenteeSMS(isAccessToken, jsonObject, this)
    }

    override fun onSelectionChanged(selectedIds: List<GetAttendanceStudentListData>) {
        selectedIds.forEach { updated ->
            FilterAttendanceList = FilterAttendanceList?.map { original ->
                if (original.id == updated.id) updated else original
            }
        }

        studentsList = FilterAttendanceList
        isCountAttendance()
        Log.d("ActivitySelectedIDs", studentsList.toString())

        binding.cbSelect.isChecked = studentsList?.all { student ->
            val parts = student.att_status.split("/")
            when (isCurrentAttendanceType) {
                "SH" -> parts.getOrNull(1)?.equals("A", ignoreCase = true) == true
                "FH", "F" -> parts.getOrNull(0)?.equals("A", ignoreCase = true) == true
                else -> false
            }
        } == true
    }

    fun isCountAttendance() {
        val currentList = studentsList ?: return

        var present = 0
        var absent = 0
        var onDuty = 0

        for (student in currentList) {
            val parts = student.att_status?.split("/") ?: listOf("P", "P")
            val firstHalf = parts.getOrNull(0) ?: "P"
            val secondHalf = parts.getOrNull(1) ?: "P"

            // Decide which half to use based on current attendance type
            val currentStatus = when (isCurrentAttendanceType) {
                "F" -> firstHalf             // Full day → take first half's status
                "FH" -> firstHalf            // First half → take first half
                "SH" -> secondHalf           // Second half → take second half
                else -> firstHalf
            }

            // Count based on that selected status
            when (currentStatus) {
                "P" -> present++
                "A" -> absent++
                "OD" -> onDuty++
                "P~" -> present++   //here late means we adding that in present
            }
        }

        presentCount = present
        absentCount = absent
        odCount = onDuty
        binding.tvPresentCount.text = formatCount(present)
        binding.tvAbsentCount.text = formatCount(absent)
        binding.tvodCount.text = formatCount(onDuty)
        // Seats row: one per student (design: present, then on duty, then absent)
        binding.seatsView.setCounts(present, onDuty, absent)
    }
}
