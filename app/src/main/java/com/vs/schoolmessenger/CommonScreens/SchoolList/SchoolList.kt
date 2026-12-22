package com.vs.schoolmessenger.CommonScreens.SchoolList

import android.os.Build
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import com.vs.schoolmessenger.Utils.MessagesSteps

import com.vs.schoolmessenger.Utils.applyScLightHeader

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.RadioButton
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.databinding.ItemNoticeConfirmSchoolBinding
import com.vs.schoolmessenger.databinding.SheetNoticeConfirmBinding
import com.vs.schoolmessenger.databinding.SheetNoticeSentBinding
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.AWS.AwsUploadingPreSigned
import com.vs.schoolmessenger.AWS.UploadCallback
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.UserDetails
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.RecipientActivity
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.Parent.BusTracking.BusList
import com.vs.schoolmessenger.Parent.Coupon.CouponView.CouponDashboardActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.ApiCallRequest
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.AbsenteesMarking.AttendanceMark
import com.vs.schoolmessenger.School.AbsenteesReport.AbsenteesReport
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.ApproveStaffLeaveRequest
import com.vs.schoolmessenger.School.Assignment.AssignmentCreate
import com.vs.schoolmessenger.School.AttendanceReportFromStaff.AttendanceReportFromStaff
import com.vs.schoolmessenger.School.ClassTest.Standard.StandardActivity
import com.vs.schoolmessenger.School.DailyCollection.DailyCollection
import com.vs.schoolmessenger.School.DailyCollection.FeeDiscount.FeeDiscount
import com.vs.schoolmessenger.School.Event.CreateEvent
import com.vs.schoolmessenger.School.ExamMarkUpload.ClassList.ClassList
import com.vs.schoolmessenger.School.ExamReview.Activity.ExamStandardActivity
import com.vs.schoolmessenger.School.FeePendingReport.FeePendingReport
import com.vs.schoolmessenger.School.Homework.HomeWorkCreate
import com.vs.schoolmessenger.School.Hostel.HostelList
import com.vs.schoolmessenger.School.Hostel.SchoolHostelDashboard
import com.vs.schoolmessenger.School.InteractionWithStudent.InteractionWithStudent
import com.vs.schoolmessenger.School.LSRW.LsrwMain
import com.vs.schoolmessenger.School.LeaveRequests.LeaveRequests
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummary.LessonPlan
import com.vs.schoolmessenger.School.Library.LibraryActivity
import com.vs.schoolmessenger.School.MarkYourAttendance.MarkYourAttendance
import com.vs.schoolmessenger.School.MessageFromManagement.MessageFromManagement
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeBoardDetails
import com.vs.schoolmessenger.School.PTM.Activity.PTM
import com.vs.schoolmessenger.School.QuizExam.ExamQuiz
import com.vs.schoolmessenger.School.SchoolRaiseConcern.SchoolRaiseConcernActivity
import com.vs.schoolmessenger.School.SchoolStrength.SchoolStrength
import com.vs.schoolmessenger.School.StaffLeaveRequest.StaffLeaveRequest
import com.vs.schoolmessenger.School.StaffWiseAttendanceReport.StaffWiseAttendanceReport
import com.vs.schoolmessenger.School.StudentReport.StudentReport
import com.vs.schoolmessenger.Utils.AwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.Constant.M_ABSENTEES_REPORT
import com.vs.schoolmessenger.Utils.Constant.M_ASSIGNMENT
import com.vs.schoolmessenger.Utils.Constant.M_ATTACHMENTS
import com.vs.schoolmessenger.Utils.Constant.M_ATTENDANCE_MARKING
import com.vs.schoolmessenger.Utils.Constant.M_COMMUNICATION
import com.vs.schoolmessenger.Utils.Constant.M_COUPON_PACKET
import com.vs.schoolmessenger.Utils.Constant.M_DAILY_COLLECTION
import com.vs.schoolmessenger.Utils.Constant.M_FEE_PENDING_REPORT
import com.vs.schoolmessenger.Utils.Constant.M_HOMEWORK
import com.vs.schoolmessenger.Utils.Constant.M_INTERACTION_WITH_STUDENT
import com.vs.schoolmessenger.Utils.Constant.M_LEAVE_REQUEST
import com.vs.schoolmessenger.Utils.Constant.M_LESSON_PLAN
import com.vs.schoolmessenger.Utils.Constant.M_LSRW
import com.vs.schoolmessenger.Utils.Constant.M_MARK_YOUR_ATTENDANCE
import com.vs.schoolmessenger.Utils.Constant.M_MESSAGES_FROM_MANAGEMENT
import com.vs.schoolmessenger.Utils.Constant.M_NOTICEBOARD
import com.vs.schoolmessenger.Utils.Constant.M_ONLINE_MEETING
import com.vs.schoolmessenger.Utils.Constant.M_PTM
import com.vs.schoolmessenger.Utils.Constant.M_QUIZ_EXAM
import com.vs.schoolmessenger.Utils.Constant.M_SCHEDULE_EXAM_TEST
import com.vs.schoolmessenger.Utils.Constant.M_SCHOOL_CLASS_EVENTS
import com.vs.schoolmessenger.Utils.Constant.M_SCHOOL_STRENGTH
import com.vs.schoolmessenger.Utils.Constant.M_STAFF_WISE_ATTENDANCE_REPORT
import com.vs.schoolmessenger.Utils.Constant.M_STUDENT_REPORT
import com.vs.schoolmessenger.Utils.Constant.M_UPLOAD_MARKS
import com.vs.schoolmessenger.Utils.Constant.SELECTED_MENU_ID
import com.vs.schoolmessenger.Utils.Constant.isAcademicYearList
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ProgressDialogHelper
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.SchoolListActivityBinding
import com.vs.schoolmessenger.util.VimeoVideoUpload
import java.io.File

class SchoolList : BaseActivity<SchoolListActivityBinding>(), SchoolListClickListener,
    View.OnClickListener, VimeoVideoUpload.UploadCompletionListener {

    override fun getViewBinding(): SchoolListActivityBinding {
        return SchoolListActivityBinding.inflate(layoutInflater)
    }

    private val selectedSchoolIds = mutableListOf<String>()
    var isMultipleSchool = false

    // Single-school menus show the "Choose a school" sheet over the dashboard instead of the full page.
    private var isSheetPicker = false
    private lateinit var mAdapter: SchoolListAdapter
    private var appViewModel: App? = null
    private var isAccessToken: String? = null
    private var isUserDetails: UserDetails? = null
    private var isStaffData: StaffDetails? = null
    var isAwsUploadingPreSigned: AwsUploadingPreSigned? = null
    var isAcademicYear: List<AcademicYear>? = null
    var isAcademicYearId = -1
    var isTargetType: Int? = null
    var isIframe = ""
    var isFileSize = ""
    val isVideoSelectedArrayList = mutableListOf<FileItem>()
    var isTotalSelectedItem = 0


    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)
        binding.lblSelectReceipients.isSelected = true
        if (Constant.SELECTED_MENU_ID == Constant.M_COMMUNICATION) {
            // Redesign, Messages only: step 2 of 3 and the message being sent
            MessagesSteps.show(binding.layoutSteps, 2)
            binding.layoutSteps.root.visibility = View.VISIBLE
            MessagesSteps.bindPassCard(this, binding.layoutPassCard)
        }
        binding.toolbarLayout.imgBack.setOnClickListener(this)
        binding.lblSendToMultipleSchool.setOnClickListener(this)
        binding.lblSelectReceipients.setOnClickListener(this)
        binding.rytSend.setOnClickListener(this)
        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.school_selection)
        binding.toolbarLayout.lblSchoolName.text = getString(R.string.choose_your_preferred_school)
        binding.toolbarLayout.lblSchoolName.visibility = View.VISIBLE


        isStaffData = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffData!!.access_token

        isAwsUploadingPreSigned = AwsUploadingPreSigned()
        Constant.hideLoading(this)
        isUserDetails = SharedPreference.getUserDetails(this)

        if (SELECTED_MENU_ID == M_COMMUNICATION || SELECTED_MENU_ID == M_ATTACHMENTS || SELECTED_MENU_ID == M_SCHEDULE_EXAM_TEST || SELECTED_MENU_ID == M_ONLINE_MEETING) {
            isMultipleSchool = false
            if (Constant.isEmergencyVoiceNoticeBoard!!) {
                binding.lnrTab.visibility = View.GONE
            } else {
                binding.lnrTab.visibility = View.VISIBLE
            }
        } else if (SELECTED_MENU_ID == Constant.M_LIVE_BUS_TRACKING || SELECTED_MENU_ID == M_MARK_YOUR_ATTENDANCE || SELECTED_MENU_ID == M_LEAVE_REQUEST || SELECTED_MENU_ID == M_STAFF_WISE_ATTENDANCE_REPORT || SELECTED_MENU_ID == M_STUDENT_REPORT || SELECTED_MENU_ID == M_LESSON_PLAN || SELECTED_MENU_ID == M_SCHOOL_STRENGTH || SELECTED_MENU_ID == M_ABSENTEES_REPORT || SELECTED_MENU_ID == M_DAILY_COLLECTION || SELECTED_MENU_ID == M_INTERACTION_WITH_STUDENT || SELECTED_MENU_ID == M_LSRW || SELECTED_MENU_ID == M_FEE_PENDING_REPORT || SELECTED_MENU_ID == M_ATTENDANCE_MARKING || SELECTED_MENU_ID == M_HOMEWORK || SELECTED_MENU_ID == M_SCHOOL_CLASS_EVENTS || SELECTED_MENU_ID == M_ASSIGNMENT || SELECTED_MENU_ID == M_PTM || SELECTED_MENU_ID == M_QUIZ_EXAM || SELECTED_MENU_ID == M_MESSAGES_FROM_MANAGEMENT || SELECTED_MENU_ID == M_UPLOAD_MARKS || SELECTED_MENU_ID == M_COUPON_PACKET|| SELECTED_MENU_ID == Constant.M_APPROVE_STAFF_LEAVE_REQUEST|| SELECTED_MENU_ID == Constant.M_STAFF_LEAVE_REQUEST|| SELECTED_MENU_ID == Constant.M_HOSTEL || SELECTED_MENU_ID == Constant.M_CLASSTEST || SELECTED_MENU_ID == Constant.M_RAISECONCERN|| SELECTED_MENU_ID == Constant.M_LIBRARY|| SELECTED_MENU_ID == Constant.M_PRINCIPAL_DISCOUNT) {
            isMultipleSchool = false
            binding.lnrTab.visibility = View.GONE
            isSheetPicker = true

        } else if (SELECTED_MENU_ID == M_NOTICEBOARD) {
            isMultipleSchool = true
            binding.lnrTab.visibility = View.GONE
            binding.rytSend.visibility = View.VISIBLE
            binding.sendOnlyLayout.visibility = View.VISIBLE

        } else {
            isMultipleSchool = true
            binding.lnrTab.visibility = View.GONE
        }

        appViewModel!!.isGetAcademicList?.observe(this) { response ->
            response?.data?.let { academicList ->
                val data = academicList.sortedByDescending { it.current_academic_year }
                if (isAcademicYearList == data) return@observe
                isAcademicYearList = data
                val activeYear = data.find { it.current_academic_year == true }
                activeYear?.id?.let { Constant.isCurrentAcademicYearId = it }
                // Screen opened without a year list (e.g. restored after the app process was killed):
                // fill the dropdown now that get-academic-year-list answered
                if (isAcademicYearId == -1) {
                    isLoadAcademicYear(data)
                    isAcademicYearId = data.firstOrNull()?.id ?: -1
                }
            }
        }

        appViewModel!!.isVoiceSend?.observe(this) { response ->
            Constant.hideLoading(this@SchoolList)
            if (response != null && response.status) {
                Constant.showTopAlertPopup(response.message, this)
            } else {
                Constant.errorAlert(
                    this,
                    this.getString(R.string.Oops),
                    response!!.message
                )
            }
        }
        appViewModel!!.isAttachmentSend?.observe(this) { response ->
            Constant.hideLoading(this@SchoolList)
            if (response != null && response.status) {
                Constant.showTopAlertPopup(response.message, this)
            } else {
                Constant.errorAlert(
                    this,
                    this.getString(R.string.Oops),
                    response!!.message
                )
            }
        }

        appViewModel!!.isSendText?.observe(this) { response ->
            Constant.hideLoading(this@SchoolList)
            if (response != null && response.status) {
                Constant.showTopAlertPopup(response.message, this)
            } else {
                Constant.errorAlert(
                    this,
                    this.getString(R.string.Oops),
                    response!!.message
                )
            }
        }

        appViewModel!!.sendnotice?.observe(this) { response ->
            Constant.hideLoading(this@SchoolList)
            if (response != null && response.status) {
                // Module 5: "Success!" sheet with the API's message (OK does what the old popup did)
                showNoticeSentSheet(response.message)
            } else {
                Constant.errorAlert(
                    this,
                    this.getString(R.string.Oops),
                    response!!.message
                )
            }
        }

        // Constant.isAcademicYearList is loaded by the dashboard; it is null when Android restores this
        // screen after the app process was killed, so fetch it here instead of crashing
        val hasYears = !isAcademicYearList.isNullOrEmpty()
        isLoadAcademicYear(isAcademicYearList)
        isAcademicYearId = isAcademicYearList?.firstOrNull()?.id ?: -1
        if (!hasYears) isGetAcademicYear()

        binding.radioGroupSendTo.setOnCheckedChangeListener { group, checkedId ->
            for (i in 0 until group.childCount) {
                val radioButton = group.getChildAt(i) as? RadioButton
                radioButton?.background = null
            }

            val selectedRadioButton = group.findViewById<RadioButton>(checkedId)
            selectedRadioButton?.setBackgroundResource(R.drawable.radio_selected_bg)

        }

        binding.radioGroupSendTo.check(R.id.radioAll)
        binding.radioAll.setBackgroundResource(R.drawable.radio_selected_bg)
        isLoadData()
        if (isNoticeBoard) setupNoticeSchools()
        if (isSheetPicker) showSchoolSheet()
    }

    /**
     * "Choose a school" sheet (design: every single-school menu). The schools are the logged-in user's
     * staff_details (validate-user response in SharedPreference), the same list the full page shows.
     * The window is see-through (AppTheme.SchoolPicker), so the dashboard stays visible behind the scrim.
     */
    private fun showSchoolSheet() {
        binding.lnrSchoolPage.visibility = View.GONE
        binding.main.setBackgroundColor(Color.TRANSPARENT)
        // The toolbar helper paints the window with the school gradient; clear it so the dashboard shows through.
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        // Status bar view + navigation bar strip (matchNavBarToStatusBar mirrors it) take the scrim colour.
        binding.statusBarBackground.setBackgroundColor(ContextCompat.getColor(this, R.color.sc_ss_scrim))
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        binding.vwSheetScrim.visibility = View.VISIBLE
        binding.lnrSchoolSheet.visibility = View.VISIBLE
        binding.vwSheetScrim.setOnClickListener { closeSchoolSheet() }
        binding.imgSheetClose.setOnClickListener { closeSchoolSheet() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = closeSchoolSheet()
        })
        binding.lnrSchoolSheet.post {
            binding.lnrSchoolSheet.translationY = binding.lnrSchoolSheet.height.toFloat()
            binding.lnrSchoolSheet.animate().translationY(0f).setDuration(320)
                .setInterpolator(DecelerateInterpolator(2f)).start()
        }
    }

    private var isSheetClosing = false

    // This window is see-through (AppTheme.SchoolPicker); Android 8.0 throws if such a window asks for an
    // orientation (BaseActivity locks portrait), so skip it there only. The dashboard below is portrait anyway.
    override fun setRequestedOrientation(requestedOrientation: Int) {
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.O) return
        super.setRequestedOrientation(requestedOrientation)
    }

    private fun closeSchoolSheet() {
        if (isSheetClosing) return
        isSheetClosing = true
        binding.vwSheetScrim.animate().alpha(0f).setDuration(200).start()
        binding.lnrSchoolSheet.animate().translationY(binding.lnrSchoolSheet.height.toFloat())
            .setDuration(220).setInterpolator(AccelerateInterpolator()).withEndAction {
                finish()
                @Suppress("DEPRECATION") overridePendingTransition(0, 0)
            }.start()
    }



    private fun isLoadData() {
        val list = if (isSheetPicker) binding.rcySheetSchools else binding.recycleSchools
        list.layoutManager = LinearLayoutManager(this)
        mAdapter = SchoolListAdapter(
            isMultipleSchool,
            selectedSchoolIds,
            isUserDetails!!.staff_details,
            this,
            this,
            Constant.isShimmerViewDisable,
            noticeRow = isNoticeBoard,
            onSelectionChanged = { renderNoticeSelection() },
            sheetRow = isSheetPicker
        )
        list.adapter = mAdapter

    }

    override fun onPause() {
        super.onPause()
        Constant.stopDelay()
    }

    private fun isLoadAcademicYear(isAcademicYear: List<AcademicYear>?) {
        val adapter = AcademicYearAdapter(this, isAcademicYear)
        binding.isSpinner.adapter = adapter

        binding.isSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>, view: View?, position: Int, id: Long
            ) {
                adapter.selectedPosition = position
                adapter.notifyDataSetChanged()
                isAcademicYear!![position]
                Log.d(
                    "DropdownMenu",
                    "Clicked Academic Year: ID = ${isAcademicYear[position].id}, Year = ${isAcademicYear[position].year}, Current = ${isAcademicYear[position].current_academic_year}"
                )
                isAcademicYearId = isAcademicYear[position].id
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }


    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imgBack -> {
                onBackPressed()
            }

            R.id.lblSelectReceipients -> {
                if (isMultipleSchool) {
                    selectedSchoolIds.clear()
                    binding.rytSend.visibility = View.GONE
                    binding.linearlayout.visibility = View.GONE
                    isMultipleSchool = false
                    isChangeBackRound(binding.lblSelectReceipients)
                }
            }

            R.id.lblSendToMultipleSchool -> {
                if (!isMultipleSchool) {
                    binding.rytSend.visibility = View.VISIBLE
                    binding.linearlayout.visibility = View.VISIBLE
                    isMultipleSchool = true
                    isChangeBackRound(binding.lblSendToMultipleSchool)
                }
            }

            R.id.rytSend -> {
                for (i in selectedSchoolIds.indices) {
                    Log.d("SelectedSchoolId", selectedSchoolIds[i].toString())
                }
                if (selectedSchoolIds.isNotEmpty()) {
                    if (SELECTED_MENU_ID == M_COMMUNICATION) {
                        showConfirmationAlert(
                            resources.getString(R.string.selected_target_1) + selectedSchoolIds.size.toString() + " ",
                            resources.getString(R.string.are_you_sure_you_want_to_sent)
                        )
                    } else if (SELECTED_MENU_ID == M_ATTACHMENTS) {
                        showConfirmationAlert(
                            resources.getString(R.string.selected_target_1) + selectedSchoolIds.size.toString() + " ",
                            resources.getString(R.string.are_you_sure_you_want_to_sent)
                        )
                    } else if (SELECTED_MENU_ID == M_NOTICEBOARD) {
                        val selectedRadioId = binding.radioGroupSendTo.checkedRadioButtonId

                        if (selectedRadioId == -1) {
                            Toast.makeText(
                                this,
                                getString(R.string.please_select_a_recipient_all_staff_student),
                                Toast.LENGTH_SHORT
                            ).show()
                            return
                        }

                        showConfirmationAlert(
                            resources.getString(R.string.selected_target_1) + selectedSchoolIds.size.toString() + " ",
                            getString(R.string.are_you_sure_you_want_to_sent)
                        )
                    }
                } else {
                    Constant.showValidationAlertPopup(
                        getString(
                            R.string.alert
                        ), resources.getString(R.string.Please_select_least), this
                    )
                }
            }
        }
    }

    private fun isChangeBackRound(
        lblSelectedTab: TextView
    ) {
        isLoadData()
        // Redesign: segments are drawn from their selected state
        binding.lblSendToMultipleSchool.isSelected = lblSelectedTab == binding.lblSendToMultipleSchool
        binding.lblSelectReceipients.isSelected = lblSelectedTab == binding.lblSelectReceipients
    }

    private fun isGetAcademicYear() {
        appViewModel!!.isGetAcademicYear(
            isAccessToken!!, this
        )
    }

    override fun onItemClick(data: StaffDetails) {
        isAccessToken = data.access_token
        isGetAcademicYear()
        Log.d("SELECTED_SCHOOL_MENU", SELECTED_MENU_ID.toString())
        SharedPreference.putStaffDetails(this, data)

        if (SELECTED_MENU_ID == M_COMMUNICATION || SELECTED_MENU_ID == M_ATTACHMENTS || SELECTED_MENU_ID == M_ONLINE_MEETING || SELECTED_MENU_ID == M_SCHEDULE_EXAM_TEST) {
            val intent = Intent(this, RecipientActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            startActivity(intent)
        } else {
            when (SELECTED_MENU_ID) {
                M_ATTENDANCE_MARKING -> {
                    val intent = Intent(this, AttendanceMark::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_HOMEWORK -> {
                    val intent = Intent(this, HomeWorkCreate::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_SCHOOL_CLASS_EVENTS -> {
                    val intent = Intent(this, CreateEvent::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_ABSENTEES_REPORT -> {
                    val intent = Intent(this, AbsenteesReport::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_SCHOOL_STRENGTH -> {
                    val intent = Intent(this, SchoolStrength::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_MESSAGES_FROM_MANAGEMENT -> {
                    val intent = Intent(this, MessageFromManagement::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_DAILY_COLLECTION -> {
                    val intent = Intent(this, DailyCollection::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_INTERACTION_WITH_STUDENT -> {
                    val intent = Intent(this, InteractionWithStudent::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_LSRW -> {
                    val intent = Intent(this, LsrwMain::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_STUDENT_REPORT -> {
                    val intent = Intent(this, StudentReport::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_LESSON_PLAN -> {
                    val intent = Intent(this, LessonPlan::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_FEE_PENDING_REPORT -> {
                    val intent = Intent(this, FeePendingReport::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_MARK_YOUR_ATTENDANCE -> {
                    val intent = Intent(this, MarkYourAttendance::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_STAFF_WISE_ATTENDANCE_REPORT -> {
                    val intent = Intent(this, AttendanceReportFromStaff::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_PTM -> {
                    val intent = Intent(this, PTM::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_ASSIGNMENT -> {
                    val intent = Intent(this, AssignmentCreate::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_QUIZ_EXAM -> {
                    val intent = Intent(this, ExamQuiz::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_LEAVE_REQUEST -> {
                    val intent = Intent(this, LeaveRequests::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                M_UPLOAD_MARKS -> {
                    val intent = Intent(this, ClassList::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                Constant.M_COUPON_PACKET -> {
                    val intent = Intent(this, CouponDashboardActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                Constant.M_APPROVE_STAFF_LEAVE_REQUEST-> {
                    val intent = Intent(this, ApproveStaffLeaveRequest::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }
                Constant.M_STAFF_LEAVE_REQUEST-> {
                    val intent = Intent(this, StaffLeaveRequest::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }
                Constant.M_HOSTEL-> {
                    val intent = Intent(this, HostelList::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }
                Constant.M_LIVE_BUS_TRACKING-> {
                    val intent = Intent(this, BusList::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }
                Constant.M_CLASSTEST-> {
                    val intent = Intent(this, StandardActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                Constant.M_RAISECONCERN-> {
                    val intent = Intent(this, SchoolRaiseConcernActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }
                Constant.M_LIBRARY-> {
                    val intent = Intent(this, LibraryActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }

                Constant.M_PRINCIPAL_DISCOUNT-> {
                    val intent = Intent(this, FeeDiscount::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                }


            }
        }
    }

    fun isUploadFilesInServer(isFileType: String?) {
        ProgressDialogHelper.show(this)
//        ProgressDialogHelper.updateProgress(0)  // Start at 0% for accurate incremental updates
        Log.d(" Constant.selectedFilesVoice", Constant.selectedFiles.size.toString())
        if (SELECTED_MENU_ID == M_ATTACHMENTS || SELECTED_MENU_ID == M_SCHOOL_CLASS_EVENTS || SELECTED_MENU_ID == M_ASSIGNMENT || SELECTED_MENU_ID == M_NOTICEBOARD) {
            Constant.selectedFiles.removeAt(0) // Remove '+' placeholder
        }

        isTotalSelectedItem = Constant.selectedFiles.size
        isVideoSelectedArrayList.clear()
        Constant.isAwsUploadedFiles.clear()
        val iterator = Constant.selectedFiles.iterator()
        while (iterator.hasNext()) {
            val file = iterator.next()
            if (file.type == FileType.VIDEO) {
                isVideoSelectedArrayList.add(file)
                iterator.remove()
            }
        }

        val numNonVideoFiles = Constant.selectedFiles.size
        val numVideos = isVideoSelectedArrayList.size

        val videoSteps = 10
        var totalTasks = (numNonVideoFiles * 2) + (numVideos * videoSteps)

        if (totalTasks == 0 && numVideos > 0) {
            totalTasks = videoSteps
        }
        var completedTasks = 0

        fun updateProgress() {
            if (totalTasks > 0) {
                val progress = (completedTasks * 100) / totalTasks
                ProgressDialogHelper.updateProgress(progress)
            } else {
                ProgressDialogHelper.dismiss()
            }
        }

        when {
            Constant.selectedFiles.isNotEmpty() -> isFileUploadInAws(
                isFileType,
                totalTasks,
                { completedTasks++; updateProgress() })

            isVideoSelectedArrayList.isNotEmpty() -> videoUploading(
                totalTasks,
                { completedTasks++; updateProgress() })

            else -> {
                ProgressDialogHelper.dismiss()
                when (SELECTED_MENU_ID) {
                    M_COMMUNICATION -> voiceSendApi()
                    M_ATTACHMENTS -> attachmentSendApi()
                    M_NOTICEBOARD -> noticeboardsendapi()
                }
            }
        }
    }

    private fun isFileUploadInAws(
        isFileType: String?,
        totalTasks: Int,
        onTaskComplete: () -> Unit
    ) {
        Log.d(" Constant.selectedFilesVoice11", Constant.selectedFiles.size.toString())

        Constant.isAwsUploadedFiles.clear()
        val iterator = Constant.selectedFiles.iterator()
        while (iterator.hasNext()) {
            val fileItem = iterator.next()
            if (fileItem.path.contains("amazonaws.")) {
                Constant.isAwsUploadedFiles.add(
                    AwsUploadedFiles(
                        isFileUrl = fileItem.path, isFileType = fileItem.type.name
                    )
                )
                iterator.remove()
            }
        }
        Log.d(" Constant.selectedFilesVoice333", Constant.selectedFiles.size.toString())
        Log.d(" Constant.selectedFilesVoice5555", Constant.isAwsUploadedFiles.size.toString())


        val isCountryId = SharedPreference.getCountryId(this)
        if (Constant.selectedFiles.isEmpty()) {
            if (isVideoSelectedArrayList.isEmpty()) {
                ProgressDialogHelper.dismiss()
                when (SELECTED_MENU_ID) {
                    M_COMMUNICATION -> voiceSendApi()
                    M_ATTACHMENTS -> attachmentSendApi()
                    M_NOTICEBOARD -> noticeboardsendapi()
                }
            } else {
                videoUploading(totalTasks, onTaskComplete)
            }
            return
        }

        val outputDir =
            File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CompressedOutput")
        outputDir.mkdirs()
        val newSelectedFiles = mutableListOf<FileItem>()
        Constant.compressImageFilesOnly(
            context = this,
            files = Constant.selectedFiles,
            outputDir = outputDir.absolutePath,
            format = Bitmap.CompressFormat.JPEG,
            quality = 80,
            maxWidth = 1280,
            maxHeight = 1280,
            onEachProcessed = { original, outputPath, success ->
                if (success && outputPath != null) {
                    val compressedFile = File(outputPath)
                    val originalSizeKB = try {
                        if (original.path.startsWith("content://")) {
                            contentResolver.openFileDescriptor(
                                Uri.parse(original.path), "r"
                            )?.statSize ?: 0
                        } else {
                            File(original.path).length()
                        }
                    } catch (e: Exception) {
                        0L
                    }

                    Log.d(
                        "Compressor",
                        "Compressed: $outputPath (${compressedFile.length() / 1024}KB), Original: ${originalSizeKB / 1024}KB"
                    )

                    newSelectedFiles.add(FileItem(path = outputPath, type = original.type))
                } else {
                    Log.e("Compressor", "Failed: ${original.path}")
                }
                onTaskComplete()  // Increment for each compression task
            },
            onComplete = {
                Constant.selectedFiles.clear()
                Constant.selectedFiles.addAll(newSelectedFiles)
                val isAwsUploadingFile = ArrayList<String>()

                val isSelectedFileCount = Constant.selectedFiles.size
                for (i in Constant.selectedFiles.indices) {
                    isAwsUploadingPreSigned?.getPreSignedUrl(
                        Constant.selectedFiles[i].path,
                        isStaffData!!.school_id,
                        isFileType!!,
                        this,
                        isCountryId!!,
                        false,
                        object : UploadCallback {

                            override fun onUploadSuccess(
                                response: String?, isFileUploaded: String?
                            ) {
                                isAwsUploadingFile.add(isFileUploaded!!)
                                Constant.isAwsUploadedFiles.add(
                                    AwsUploadedFiles(
                                        isFileUrl = isFileUploaded,
                                        isFileType = Constant.selectedFiles[i].type.name
                                    )
                                )
                                onTaskComplete()  // Increment for each upload task

                                if (isTotalSelectedItem == Constant.isAwsUploadedFiles.size) {
                                    ProgressDialogHelper.dismiss()
                                    when (SELECTED_MENU_ID) {
                                        M_ATTACHMENTS -> attachmentSendApi()
                                        M_COMMUNICATION -> voiceSendApi()
                                        M_NOTICEBOARD -> noticeboardsendapi()
                                    }
                                } else {
                                    if (isAwsUploadingFile.size == isSelectedFileCount) {
                                        videoUploading(totalTasks, onTaskComplete)
                                    }
                                }
                            }

                            override fun onUploadError(error: String?) {
                                Log.d("Type of file",isFileType.toString())
                                Log.d("isUploadIssue", error.toString())
                                if(isFileType == Constant.AUDIO_TYPE) {
                                    runOnUiThread {
                                        ProgressDialogHelper.dismiss()
                                        AlertDialog.Builder(this@SchoolList)
                                            .setTitle(getString(R.string.Oops))
                                            .setMessage("Files Upload failed. Please check your connection and try again.")
                                            .setCancelable(false)
                                            .setPositiveButton("Okay") { dialog, _ ->
                                                dialog.dismiss()
                                                val intent = Intent(this@SchoolList,
                                                    SchoolDashboard::class.java)
                                                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                                                startActivity(intent)
                                                finish()
                                            }
                                            .show()
                                    }
                                } else {
                                    onTaskComplete()
                                } // Still increment on error to avoid hanging, but you can handle errors differently if needed
                            }
                        })
                }

                Log.d("Compressor", "All files compressed and uploaded.")
            })
    }

    private fun videoUploading(
        totalTasks: Int,
        onTaskComplete: () -> Unit
    ) {
        val iterator = isVideoSelectedArrayList.iterator()
        while (iterator.hasNext()) {
            val fileItem = iterator.next()
            if (fileItem.path.contains("player.vimeo.com")) {
                Constant.isAwsUploadedFiles.add(
                    AwsUploadedFiles(
                        isFileUrl = fileItem.path,
                        isFileType = fileItem.type.name
                    )
                )
                iterator.remove()
            }
        }

        if (isVideoSelectedArrayList.isNotEmpty()) {
            for (video in isVideoSelectedArrayList) {
                Thread {
                    for (x in 1..10) {
                        Thread.sleep(400)
                        runOnUiThread { onTaskComplete() }
                    }
                }.start()
                VimeoVideoUpload.uploadVideo(
                    this, "quiz", "quiz", video.path, this
                )
            }

        } else {
            ProgressDialogHelper.dismiss()
            when (SELECTED_MENU_ID) {
                M_ATTACHMENTS -> attachmentSendApi()
                M_NOTICEBOARD -> noticeboardsendapi()
            }
        }
    }

    override fun onUploadComplete(
        success: Boolean, iframe: String?, link: String?
    ) {
        runOnUiThread {
            Log.d("link", link.toString())
            Constant.isAwsUploadedFiles.add(
                AwsUploadedFiles(
                    isFileUrl = link.toString(), isFileType = Constant.VIDEO
                )
            )

            if (Constant.isAwsUploadedFiles.size == isTotalSelectedItem) {
                ProgressDialogHelper.dismiss()
                when (SELECTED_MENU_ID) {
                    M_ATTACHMENTS -> attachmentSendApi()
                    M_NOTICEBOARD -> noticeboardsendapi()
                }
            }
        }
    }

    override fun onFailure(errorMessage: String?) {
        runOnUiThread {
            Log.e("VimeoUploadError", errorMessage ?: "Unknown error")
            ProgressDialogHelper.dismiss()
            AlertDialog.Builder(this@SchoolList)
                .setTitle(getString(R.string.Oops))
                .setMessage("Video Upload failed. Please check your connection and try again.")
                .setCancelable(false)
                .setPositiveButton("Okay") { dialog, _ ->
                    dialog.dismiss()
                    val intent = Intent(this@SchoolList,
                        SchoolDashboard::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                    finish()
                }
                .show()
        }
    }

    fun voiceSendApi() {
        runOnUiThread {
            Constant.showLoading(this)
        }

        Handler(Looper.getMainLooper()).postDelayed({

            val isVoiceData = Constant.isVoiceSendingData ?: return@postDelayed

            val jsonObject = ApiCallRequest.isVoiceSend(
                isAcademicYearId = isAcademicYearId,
                isCommunicationType = isVoiceData.isCommunicationType,
                selectedDates = isVoiceData.selectedDates,
                isStartTimeText = isVoiceData.isStartTimeText,
                isEndTimeText = isVoiceData.isEndTimeText,
                title = isVoiceData.title,
                isEmergency = isVoiceData.isEmergency,
                isScheduleCall = isVoiceData.isScheduleCall,
                schoolId = selectedSchoolIds,
                targetType = Constant.isSchool,
                circularType = Constant.school,
                fileName = isVoiceData.isFileName,
                allow10pmCall = isVoiceData.isAllowAfter10Pm
            )

            appViewModel!!.isVoiceSend(isAccessToken!!, jsonObject, this)

        }, 100)
    }

    fun attachmentSendApi() {
        runOnUiThread {
            Constant.showLoading(this)
        }

        Handler(Looper.getMainLooper()).postDelayed({
            val jsonObject = ApiCallRequest.isSendAttachment(
                isAcademicYearId = isAcademicYearId,
                selectedIds = selectedSchoolIds,
                title = Constant.isCommonTitle,
                description = Constant.isCommonDescription,
                targetType = Constant.isSchool,
                iframe = isIframe,
                fileSize = isFileSize,
            )
            appViewModel!!.sendAttachment(isAccessToken!!, jsonObject, this)

        }, 100)
    }


    // ---------------------------------------------------------------- Module 5: Notice board school step

    private val isNoticeBoard get() = SELECTED_MENU_ID == M_NOTICEBOARD

    private val noticeTargets
        get() = listOf(
            Triple(binding.frmTargetAll, binding.viewTargetAllCheck, R.id.radioAll),
            Triple(binding.frmTargetStaff, binding.viewTargetStaffCheck, R.id.radioStaff),
            Triple(binding.frmTargetStudent, binding.viewTargetStudentCheck, R.id.radioStudent)
        )

    /** Step 2 of 2: the notice summary, Select target tiles (they set radioGroupSendTo, which
     *  noticeboardsendapi() reads), notice school rows and the "Selected N schools / Send" footer. */
    private fun setupNoticeSchools() {
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.sc_nb_school_selection)
        binding.toolbarLayout.lblSchoolName.text = getString(R.string.sc_nb_choose_school)
        NoticeBoardUi.showStep(binding.layoutNoticeSteps, 2)
        binding.layoutNoticeSteps.root.visibility = View.VISIBLE
        binding.lnrSchoolContent.updatePadding(top = 0)

        // The notice typed on the compose step (CreateNoticeBoard → NoticeBoardDetails, dates "dd-MM-yyyy")
        val notice = intent.getSerializableExtra(Constant.notice_data) as? NoticeBoardDetails
        binding.lnrNoticeSummary.isVisible = notice != null
        if (notice != null) {
            binding.lblNoticeSummaryTitle.text = notice.title
            val from = NoticeBoardUi.parseApiDate(notice.txtStartDate)
            val to = NoticeBoardUi.parseApiDate(notice.txtEndDate)
            binding.lblNoticeSummaryPeriod.text = if (from != null && to != null) {
                getString(R.string.sc_nb_period_range, NoticeBoardUi.displayDate(from), NoticeBoardUi.displayDate(to))
            } else ""
        }
        binding.imgNoticeSummaryEdit.setOnClickListener { finish() }

        binding.sendOnlyLayout.visibility = View.GONE
        binding.lnrNoticeTargets.visibility = View.VISIBLE
        binding.lblNoticeSchools.visibility = View.VISIBLE
        binding.recycleSchools.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = resources.getDimensionPixelSize(R.dimen.three)
        }
        noticeTargets.forEach { (tile, _, radioId) ->
            tile.setOnClickListener {
                binding.radioGroupSendTo.check(radioId)
                renderNoticeTargets()
            }
        }
        renderNoticeTargets()

        // Footer: "Selected / N schools" + a Send button that is disabled until a school is ticked
        binding.lnrNoticeSelected.visibility = View.VISIBLE
        binding.rytSend.updatePadding(bottom = resources.getDimensionPixelSize(R.dimen.twenty_four))
        binding.rytSend.setOnClickListener(null)
        binding.rytSend.isClickable = false
        binding.lnrSendCta.apply {
            isDuplicateParentStateEnabled = false
            updateLayoutParams<RelativeLayout.LayoutParams> { width = ViewGroup.LayoutParams.WRAP_CONTENT }
            val pad = resources.getDimensionPixelSize(R.dimen.twenty_two)
            setPadding(pad, 0, pad, 0)
            setBackgroundResource(R.drawable.sc_nb_cta)
            setOnClickListener { onClick(binding.rytSend) }
        }
        val content = ContextCompat.getColorStateList(this, R.color.sc_nb_cta_content)
        binding.lblSend.setTextColor(content)
        binding.imgSendIcon.imageTintList = content
        renderNoticeSelection()
    }

    private fun renderNoticeTargets() {
        val checked = binding.radioGroupSendTo.checkedRadioButtonId
        noticeTargets.forEach { (tile, check, radioId) ->
            tile.isSelected = checked == radioId
            check.isVisible = checked == radioId
        }
    }

    private fun renderNoticeSelection() {
        if (!isNoticeBoard) return
        val count = selectedSchoolIds.size
        binding.lblNoticeSelectedCount.text = if (count == 0) getString(R.string.sc_nb_no_school)
        else resources.getQuantityString(R.plurals.sc_nb_n_schools, count, count)
        listOf(binding.lnrSendCta, binding.lblSend, binding.imgSendIcon).forEach { it.isEnabled = count > 0 }
    }

    /** Ticked schools come from the signed-in user's schools (UserDetails.staff_details). */
    private fun showNoticeConfirmSheet() {
        val sheet = BottomSheetDialog(this)
        val sheetBinding = SheetNoticeConfirmBinding.inflate(layoutInflater)
        sheetBinding.lblNoticeConfirmCount.text = String.format(java.util.Locale.getDefault(), "%d", selectedSchoolIds.size)
        isUserDetails?.staff_details.orEmpty()
            .filter { selectedSchoolIds.contains(it.school_id.toIntOrNull()?.toString() ?: it.school_id) }
            .forEach { school ->
                val row = ItemNoticeConfirmSchoolBinding.inflate(layoutInflater, sheetBinding.lnrConfirmSchools, true)
                row.lblConfirmSchoolName.text = school.school_name
                if (school.school_logo.isNotBlank()) {
                    Glide.with(this).load(school.school_logo).error(R.drawable.school_sample).into(row.imgConfirmSchoolLogo)
                }
            }
        sheetBinding.btnNoticeCancel.setOnClickListener { sheet.dismiss() }
        sheetBinding.lnrNoticeYesSend.setOnClickListener {
            sheet.dismiss()
            // Same as the old confirm popup: upload files first when any were picked ("+" placeholder is item 0)
            if (Constant.selectedFiles.size != 1) isUploadFilesInServer("file") else noticeboardsendapi()
        }
        showSheet(sheet, sheetBinding.root)
    }

    private fun showNoticeSentSheet(message: String) {
        val sheet = BottomSheetDialog(this)
        val sheetBinding = SheetNoticeSentBinding.inflate(layoutInflater)
        sheetBinding.lblNoticeSentMessage.text = message
        sheet.setCancelable(false)
        sheetBinding.btnNoticeSentOk.setOnClickListener {
            // As Constant.showTopAlertPopup's OK: reset the picked files and go back to the dashboard
            Constant.isAwsUploadedFiles.clear()
            Constant.selectedFiles.clear()
            Constant.isCommunicationType = 1
            sheet.dismiss()
            startActivity(Intent(this, SchoolDashboard::class.java).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        }
        showSheet(sheet, sheetBinding.root)
    }

    private fun showSheet(sheet: BottomSheetDialog, content: View) {
        sheet.setContentView(content)
        sheet.setOnShowListener {
            sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(Color.TRANSPARENT)
        }
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.behavior.skipCollapsed = true
        sheet.show()
    }

    fun noticeboardsendapi() {
        runOnUiThread {
            Constant.showLoading(this)
        }

        Handler(Looper.getMainLooper()).postDelayed({
            val selectedRadioId = binding.radioGroupSendTo.checkedRadioButtonId
            var intendedFor = ""

            if (selectedRadioId != -1) {
                findViewById<RadioButton>(selectedRadioId)
                intendedFor = when (selectedRadioId) {
                    R.id.radioAll -> Constant.all__
                    R.id.radioStaff -> Constant.staff
                    R.id.radioStudent -> Constant.student
                    else -> ""
                }
            }

            val noticeDetails =
                intent.getSerializableExtra(Constant.notice_data) as? NoticeBoardDetails
            if (noticeDetails != null) {
                val jsonObject = ApiCallRequest.isSendNotice(
                    title = noticeDetails.title,
                    description = noticeDetails.description,
                    startDate = noticeDetails.txtStartDate,
                    endDate = noticeDetails.txtEndDate,
                    target_code = selectedSchoolIds,
                    intended_for = intendedFor,
                    iframe = isIframe,
                    fileSize = isFileSize,
                )
                Log.d("Object", jsonObject.toString())
                appViewModel!!.sendnotice(isAccessToken!!, jsonObject, this)

            }
        }, 100)

    }

    fun showConfirmationAlert(isSelectTarget: String, isMessage: String) {
        if (isNoticeBoard) {
            showNoticeConfirmSheet()
            return
        }
        val isTextData = Constant.isTextSendingData

        val dialogView = LayoutInflater.from(this).inflate(R.layout.alert_popup, null)
        val builder = AlertDialog.Builder(this)
        builder.setView(dialogView)
        val alertDialog = builder.create()
        alertDialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT)) // Transparent background
        alertDialog.show()
        val okButton = dialogView.findViewById<TextView>(R.id.btnOk)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnCancel)
        val alertMessage = dialogView.findViewById<TextView>(R.id.alertMessage)
        val lblSelectTarget = dialogView.findViewById<TextView>(R.id.lblSelectTarget)

        alertMessage.text = isMessage
        lblSelectTarget.text = isSelectTarget
        if (isSelectTarget.equals("")) {
            lblSelectTarget.visibility = View.GONE
        }
        if (SELECTED_MENU_ID == M_COMMUNICATION) {
            // Redesign: Messages review ticket (sent to the ticked schools)
            MessagesSteps.fillReviewTicket(
                this, dialogView, getString(R.string.send_to_multiple_school),
                (binding.isSpinner.selectedItem as? AcademicYear)?.year?.let { getString(R.string.sc_msg_year_line, it) }
            )
        }
        okButton.setOnClickListener {
            alertDialog.dismiss()
            when (SELECTED_MENU_ID) {
                M_COMMUNICATION -> {
                    Log.d("Constant.isCommunicationType", Constant.isCommunicationType.toString())
                    if (Constant.isCommunicationType == 3) {
                        val jsonObject = ApiCallRequest.isSendText(
                            isAcademicYearId = isAcademicYearId,
                            schoolId = selectedSchoolIds,
                            message = isTextData!!.isTitle,
                            description = isTextData.isContent,
                            targetType = Constant.isSchool
                        )
                        appViewModel?.isSendText(isAccessToken!!, jsonObject, this)
                    } else {
                        isUploadFilesInServer("audio")
                    }
                }

                M_ATTACHMENTS, M_NOTICEBOARD -> {
                    if (Constant.selectedFiles.size != 1) {
                        isUploadFilesInServer("file")
                    } else if (SELECTED_MENU_ID == M_NOTICEBOARD) {
                        noticeboardsendapi()
                    }
                }
            }
        }
        btnCancel.setOnClickListener {
            alertDialog.dismiss()
        }
    }
}