package com.vs.schoolmessenger.CommonScreens.SelectRecipient

import com.vs.schoolmessenger.Utils.MessagesSteps


import com.vs.schoolmessenger.Utils.applyScLightHeader

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.TextViewCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.AWS.AwsUploadingPreSigned
import com.vs.schoolmessenger.AWS.UploadCallback
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.UserDetails
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.CommonScreens.SchoolList.AcademicYearAdapter
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.GroupList.GroupListClickListener
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.GroupList.GroupStaffAdapter
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.Section
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.SectionListAdapter
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.SectionListClickListener
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.Standard
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.StandardDropDownListAdapter
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.StandardListAdapter
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.StandardListClickListener
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SubjectLoadAdapter.SubjectLoadAdapter
import com.vs.schoolmessenger.CommonScreens.SpecificStudent.SpecificStudent
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.Parent.Assignment.Model.FilePath
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.ApiCallRequest
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Assignment.DataClass.AssignmentSendingData
import com.vs.schoolmessenger.School.Attachment.FilesPopups
import com.vs.schoolmessenger.School.Attachment.FilesTarget
import com.vs.schoolmessenger.School.Event.Model.EventDetails
import com.vs.schoolmessenger.School.Event.EventPick
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Event.EventTarget
import com.vs.schoolmessenger.School.Homework.HomeworkPick
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.HomeworkTarget
import com.vs.schoolmessenger.School.Homework.SectionDetails
import com.vs.schoolmessenger.School.LSRW.Model.LsrwnewTaskSendingData
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.QuizRequestBody
import com.vs.schoolmessenger.School.QuizExam.Model.CreateQuiz.SaveCreateExamQuizDetails
import com.vs.schoolmessenger.School.QuizExam.Model.QuizCheckLevel.GetCheckLevelData
import com.vs.schoolmessenger.School.QuizExam.QuizExamReport.QuizDataTempHolder
import com.vs.schoolmessenger.School.QuizExam.QuizTempHolder
import com.vs.schoolmessenger.Utils.AwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.Constant.M_ASSIGNMENT
import com.vs.schoolmessenger.Utils.Constant.M_ATTACHMENTS
import com.vs.schoolmessenger.Utils.Constant.M_COMMUNICATION
import com.vs.schoolmessenger.Utils.Constant.M_HOMEWORK
import com.vs.schoolmessenger.Utils.Constant.M_LSRW
import com.vs.schoolmessenger.Utils.Constant.M_SCHOOL_CLASS_EVENTS
import com.vs.schoolmessenger.Utils.Constant.SELECTED_MENU_ID
import com.vs.schoolmessenger.Utils.DimOverlayManager
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ProgressDialogHelper
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.SelectRecipientBinding
import com.vs.schoolmessenger.util.VimeoVideoUpload
import java.io.File
import kotlin.collections.filter
import kotlin.collections.isNotEmpty
import kotlin.collections.orEmpty
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard


class RecipientActivity : BaseActivity<SelectRecipientBinding>(), View.OnClickListener,
    SectionListClickListener, StandardListClickListener, GroupListClickListener,
    VimeoVideoUpload.UploadCompletionListener {

    override fun getViewBinding(): SelectRecipientBinding {
        return SelectRecipientBinding.inflate(layoutInflater)
    }

    private var quizData: QuizRequestBody? = null
    private var isSaveCreateExamQuizDetails: SaveCreateExamQuizDetails? = null
    val isGroupSelectedIds = mutableListOf<NameAndIds>()
    val isStandardSelectedIds = mutableListOf<Standard>()
    val isSectionSelectedIds = mutableListOf<Section>()
    var isDropDown = false
    private var isSectionId = mutableListOf<Int>()
    var isGetSubjectListData: List<NameAndIds>? = null
    var isGetGroupListData: List<NameAndIds>? = null
    var isGetStaffListData: List<NameAndIds>? = null
    var isAcademicYear: List<AcademicYear>? = null
    private var isSectionAdapter: SectionListAdapter? = null
    private var isStandardListAdapter: StandardListAdapter? = null
    var isGetStandard: List<Standard>? = null
    var isSection: List<Section>? = null
    var selectedLevelValue = 0
    private var isGroupStaffAdapter: GroupStaffAdapter? = null
    private var isAccessToken: String? = null
    private var isUserDetails: UserDetails? = null
    private var isStaffDetails: StaffDetails? = null
    private var selectedIds = mutableListOf<String>()
    var isSelectedType = 0
    var isAcademicYearId = -1
    private var isSubjectId: Int? = null
    var isAwsUploadingPreSigned: AwsUploadingPreSigned? = null
    var isCurrentAcademicYear = true
    var isTargetType: Int? = null
    var isCircularType: String? = null
    var isIframe = ""
    var isFileSize = ""
    var isValidAcademicYear = false
    var isSelectedAcademicYear: String? = null
    private var appViewModel: App? = null
    val handler = Handler(Looper.getMainLooper())
    private lateinit var dimOverlayManager: DimOverlayManager
    val isVideoSelectedArrayList = mutableListOf<FileItem>()
    var isTotalSelectedItem = 0
    var isStandardId = ""
    var isClickedTab = 0
    private var isAssignmentData: AssignmentSendingData? = null
    private val uploadedFiles = mutableListOf<AwsUploadedFiles>()
    private var pendingFiles: List<FilePath> = emptyList()
    private var currentIndex = 0
    private lateinit var pendingBody: QuizRequestBody
    private var currentVideoPath: String? = null
    private var totalFilesToUpload = 0
    private var isStaffSearchTab = false
    private var homework: HomeworkTarget? = null // only for Homework, it has its own page here
    private var event: EventTarget? = null // only for Events, it has its own page here
    private var files: FilesTarget? = null // only for Files, it changes the look of this page


    override fun setupViews() {
        super.setupViews()
        keepContentAboveKeyboard() // keyboard: content stays above it (edge-to-edge)
        isToolBarPrimarySchool(
            mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)
        setupMessagesChrome()
        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()


        binding.rytSend.setOnClickListener(this)
        binding.btnSpecificStudent.setOnClickListener(this)
        binding.toolbarLayout.imgBack.setOnClickListener(this)
        binding.rytAcademicYear.setOnClickListener(this)
        binding.tapEntireSchool.setOnClickListener(this)
        binding.tapStandards.setOnClickListener(this)
        binding.tabSectionsStudent.setOnClickListener(this)
        binding.tabGroups.setOnClickListener(this)
        binding.tapStaffs.setOnClickListener(this)
        Constant.hideLoading(this)

        dimOverlayManager = DimOverlayManager(this)
        isStaffDetails = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffDetails!!.access_token
        isAwsUploadingPreSigned = AwsUploadingPreSigned()
        isUserDetails = SharedPreference.getUserDetails(this)
        binding.toolbarLayout.lblParentToolBar.text = isStaffDetails!!.school_name
        setupMessagesAudience()
        isAssignmentData = intent.getParcelableExtra(Constant.assignment_data)

        if (isStaffDetails!!.school_name_regional != "") {
            binding.toolbarLayout.lblSchoolName.visibility = View.GONE
            binding.toolbarLayout.lblSchoolName.text = isStaffDetails!!.school_name_regional
        } else {
            binding.toolbarLayout.lblSchoolName.visibility = View.GONE
        }
        if (SELECTED_MENU_ID == M_HOMEWORK) setupHomework()
        if (SELECTED_MENU_ID == M_SCHOOL_CLASS_EVENTS) setupEvent()
        if (SELECTED_MENU_ID == M_ATTACHMENTS) setupFiles()
        if (isQuiz) setupQuiz()

        isGetAcademicYear()

        binding.toolbarLayout.imgSearchToolBar.setOnClickListener {
            if (binding.rytSearch1.visibility == View.VISIBLE) {
                binding.rytSearch1.visibility = View.GONE
                binding.txtSearch1.text.clear()
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(binding.txtSearch1.windowToken, 0)

            } else {
                binding.rytSearch1.visibility = View.VISIBLE
                binding.txtSearch1.text.clear()
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(binding.txtSearch1.windowToken, 0)

            }
        }

        binding.txtSearch1.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {

            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filter(s.toString())
                Log.d("Search", s.toString())


            }
        })


        appViewModel!!.isGetAcademicList?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            homework?.let {
                it.showYears(response?.data)
                return@observe
            }
            event?.let {
                it.showYears(response?.data)
                return@observe
            }
            if (response == null) files?.let { showEmptyList(message = null) }
            response?.data?.let { academicList ->
                val reorderedList = academicList.sortedByDescending { it.current_academic_year }
                if (isAcademicYear == reorderedList) return@observe
                isAcademicYear = reorderedList
                isLoadAcademicYear(isAcademicYear)
                files?.showYears(reorderedList)
                isValidAcademicYear =
                    isAcademicYear?.any { it.current_academic_year } == true
                isSelectedAcademicYear = isAcademicYear!![0].year
                isAcademicYearId = isAcademicYear!![0].id
                isCurrentAcademicYear = isAcademicYear!![0].current_academic_year
                if (isValidAcademicYear) {
                    binding.rytAcademicYear.visibility = View.GONE
                    binding.tabLayout.visibility = View.VISIBLE
                    if (isSelectedType != 0) {
                        isGetStandardSection()
                    }
                    tapVisibility()
                } else {
                    binding.rytAcademicYear.visibility = View.VISIBLE
                    binding.tabLayout.visibility = View.GONE
                }
            }
        }


        appViewModel!!.isGetGroupList?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)

            event?.let {
                it.showGroups(response)
                return@observe
            }
            if (response != null) {
                isGetGroupListData = response.data
                if (isGetGroupListData!!.isNotEmpty()) {
                    binding.toolbarLayout.imgSearchToolBar.visibility= View.VISIBLE
                    binding.recyclerView.visibility = View.VISIBLE
                    binding.txtNoData.visibility = View.GONE
                    binding.chAllSelect.visibility = View.VISIBLE
                    binding.grouplabel.visibility = View.VISIBLE
                    binding.nomessage.visibility = View.GONE
                    binding.bottomLayout.visibility = View.VISIBLE
                    binding.lblCreatedOn.visibility = View.VISIBLE
                } else {
                    binding.toolbarLayout.imgSearchToolBar.visibility= View.GONE
                    binding.txtNoData.visibility = View.VISIBLE
                    binding.chAllSelect.visibility = View.GONE
                    binding.grouplabel.visibility = View.GONE
                    binding.txtNoData.text = response.message
                    binding.nomessage.visibility = View.VISIBLE
                    binding.bottomLayout.visibility = View.GONE
                    binding.lblCreatedOn.visibility = View.GONE
                }
                isLoadGroupData(isGetGroupListData)
            } else if (files != null) {
                isGetGroupListData = null
                showEmptyList(message = null)
            }
        }

        appViewModel!!.isGetSubjectList?.observe(this) { response ->
            homework?.let {
                it.showSubjects(response)
                return@observe
            }
            //Constant.hideLoading(this@RecipientActivity)
            if (response != null) {
                if (response.status) {
                    isGetSubjectListData = response.data
                    if (isGetSubjectListData!!.isNotEmpty()) {
                        binding.rytSubjectDropDown.visibility = View.VISIBLE
                        binding.subjectlabel.visibility = View.VISIBLE
                        isLoadSubject(isGetSubjectListData)
                    }
                } else {
                    binding.rytSubjectDropDown.visibility = View.GONE
                    binding.rytLevelDropDown.visibility = View.GONE
                    binding.subjectlabel.visibility = View.GONE
                    isSubjectId = null
                    Constant.showDataValidationNoDashboardRedirectSubject(
                        resources.getString(R.string.Oops),
                        response.message,
                        this
                    )
                }
            }
        }

        appViewModel!!.isGetCheckLevel?.observe(this) { response ->
            if (response != null) {
                if (response.status) {
                    isLoadCheckLevelData(response.data)
                }
            }
        }

        appViewModel!!.isStandardSectionList?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            homework?.let {
                it.showStandards(response)
                return@observe
            }
            event?.let {
                it.showStandards(response)
                return@observe
            }

            if (response != null) {
                if (response.status) {
                    isGetStandard = response.data
                    if (isGetStandard!!.isNotEmpty()) {
                        isLoadStandard(isGetStandard)
                        binding.txtNoData.visibility = View.GONE
                        binding.recyclerView.visibility = View.VISIBLE
                        binding.chAllSelect.visibility = View.VISIBLE
                        binding.grouplabel.visibility = View.VISIBLE
                        Log.d("isSelectedType", isSelectedType.toString())
                        if (isSelectedType != 1) {
                            binding.rytStandardDropDown.visibility = View.VISIBLE
                            binding.bottomLayout.visibility = View.VISIBLE
                            isSection = isGetStandard!!.get(0).sections
                            binding.nomessage.visibility = View.GONE
                            isLoadData(isSection)
                            binding.grouplabel.text = resources.getString(R.string.Standards)
                        } else {
                            isLoadTheStandardData(isGetStandard)
                            binding.bottomLayout.visibility = View.VISIBLE
                            binding.grouplabel.text = resources.getString(R.string.Standards)
                        }

                    } else {
                        showEmptyList(response.message)
                    }
                } else {
                    showEmptyList(response.message)
                }
            } else if (files != null) {
                showEmptyList(message = null)
            }
        }

        appViewModel!!.isGetStaffList?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            if (response != null) {
                isGetStaffListData = response.data

                if (isGetStaffListData!!.isNotEmpty()) {
                    binding.toolbarLayout.imgSearchToolBar.visibility= View.VISIBLE
                    binding.txtNoData.visibility = View.GONE
                    binding.recyclerView.visibility = View.VISIBLE
                    binding.chAllSelect.visibility = View.VISIBLE
                    binding.grouplabel.visibility = View.VISIBLE
                    binding.bottomLayout.visibility = View.VISIBLE
                    binding.nomessage.visibility = View.GONE
                } else {
                    binding.toolbarLayout.imgSearchToolBar.visibility= View.GONE
                    binding.txtNoData.visibility = View.VISIBLE
                    binding.chAllSelect.visibility = View.GONE
                    binding.grouplabel.visibility = View.GONE
                    binding.bottomLayout.visibility = View.GONE
                    binding.txtNoData.text = response.message
                    binding.nomessage.visibility = View.VISIBLE
                }
                isLoadStaffData(response.data)
            } else if (files != null) {
                isGetStaffListData = null
                showEmptyList(message = null)
            }
        }

        appViewModel!!.sendevent?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            ProgressDialogHelper.dismiss()
            if (response?.status == true) EventPopups.done(this, response.message)
            else EventPopups.failed(this, response?.message, onOk = ::finish) // back to the event, to change it
        }

        appViewModel!!.isCreateQuiz?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            ProgressDialogHelper.dismiss()
            if (response?.status == true) {
                QuizDataTempHolder.quizDataBody = null
                QuizTempHolder.quizBody = null
                EventPopups.done(this, response.message)
            } else {
                EventPopups.failed(this, response?.message, onOk = ::finish) // back to the quiz, to change it
            }
        }

        appViewModel!!.isAssignmentSend?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            if (response != null) {
                Constant.showTopAlertPopup(response.message, this)
                if (response.status) {
                    val mobileNumber = SharedPreference.getMobileNumber(this)
                    val jsonObject = JsonObject().apply {
                        addProperty(APIKeyNames.mobile_number, mobileNumber)
                        addProperty(APIKeyNames.activity, Constant.add_points_send_assignment)
                        addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
                        addProperty(APIKeyNames.menu_id, SELECTED_MENU_ID)
                    }
                    appViewModel?.isAddRewardPoints(isAccessToken ?: "", jsonObject, this)
                } else {
                    Constant.errorAlert(
                        this,
                        this.getString(R.string.Oops),
                        response.message
                    )
                }
            }
        }

        appViewModel!!.islsrwSkillCreate?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            ProgressDialogHelper.dismiss()
            if (response != null) {
                if (response.status) {
                    Constant.showDataValidation(
                        resources.getString(R.string.success),
                        response.message,
                        this
                    )
                } else {
                    Constant.showDataValidation(
                        resources.getString(R.string.Oops),
                        response.message,
                        this
                    )
                }
            } else {
                Constant.showDataValidation(
                    getString(R.string.Oops),
                    getString(R.string.something_went_wrong_please_try_again_later),
                    this
                )
            }
        }


        appViewModel!!.islsrwSkillSubmit?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            ProgressDialogHelper.dismiss()
            if (response != null) {
                if (response.status) {
                    Constant.showDataValidation(
                        resources.getString(R.string.success),
                        response.message,
                        this
                    )
                } else {
                    Constant.showDataValidation(
                        resources.getString(R.string.Oops),
                        response.message,
                        this
                    )
                }
            } else {
                Constant.showDataValidation(
                    getString(R.string.Oops),
                    getString(R.string.something_went_wrong_please_try_again_later),
                    this
                )
            }
        }

        appViewModel!!.isVoiceSend?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)

            if (response != null) {
                Constant.showTopAlertPopup(response.message, this)

                if (response.status) {
                    val mobileNumber = SharedPreference.getMobileNumber(this)
                    val jsonObject = JsonObject().apply {
                        addProperty(APIKeyNames.mobile_number, mobileNumber)
                        addProperty(APIKeyNames.activity, Constant.add_points_send_voice)
                        addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
                        addProperty(APIKeyNames.menu_id, SELECTED_MENU_ID)
                    }
                    appViewModel?.isAddRewardPoints(isAccessToken ?: "", jsonObject, this)
                } else {
                    Constant.errorAlert(
                        this,
                        this.getString(R.string.Oops),
                        response.message
                    )
                }
            }
        }

        appViewModel!!.isSendText?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            if (response != null) {
                Constant.showTopAlertPopup(response.message, this)

                if (response.status) {
                    val mobileNumber = SharedPreference.getMobileNumber(this)
                    val jsonObject = JsonObject().apply {
                        addProperty(APIKeyNames.mobile_number, mobileNumber)
                        addProperty(APIKeyNames.activity, Constant.add_points_send_text)
                        addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
                        addProperty(APIKeyNames.menu_id, SELECTED_MENU_ID)
                    }
                    appViewModel?.isAddRewardPoints(isAccessToken ?: "", jsonObject, this)
                } else {
                    Constant.errorAlert(
                        this,
                        this.getString(R.string.Oops),
                        response.message
                    )
                }
            }
        }

        appViewModel!!.isSendHomeWork?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            if (response?.status == true) {
                HomeworkPopups.done(this, response.message)
                val mobileNumber = SharedPreference.getMobileNumber(this)
                val jsonObject = JsonObject().apply {
                    addProperty(APIKeyNames.mobile_number, mobileNumber)
                    addProperty(APIKeyNames.activity, Constant.add_points_send_homework)
                    addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
                    addProperty(APIKeyNames.menu_id, SELECTED_MENU_ID)
                }
                appViewModel?.isAddRewardPoints(isAccessToken ?: "", jsonObject, this)
            } else {
                PtmPopups.message(
                    this, getString(R.string.Oops),
                    response?.message ?: getString(R.string.something_went_wrong_please_try_again_later)
                )
            }
        }

        appViewModel!!.isAttachmentSend?.observe(this) { response ->
            Constant.hideLoading(this@RecipientActivity)
            if (response?.status == true) {
                FilesPopups.done(this, response.message)
                val mobileNumber = SharedPreference.getMobileNumber(this)
                val jsonObject = JsonObject().apply {
                    addProperty(APIKeyNames.mobile_number, mobileNumber)
                    addProperty(APIKeyNames.activity, Constant.add_points_send_attachment)
                    addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
                    addProperty(APIKeyNames.menu_id, SELECTED_MENU_ID)
                }
                appViewModel?.isAddRewardPoints(isAccessToken ?: "", jsonObject, this)
            } else {
                FilesPopups.failed(this, response?.message)
            }
        }


        binding.chAllSelect.setOnClickListener {
            if (isSelectedType == 1) {
                if (binding.chAllSelect.isChecked) {
                    isStandardListAdapter!!.selectAll()
                    isStandardListAdapter!!.itemList?.forEach { item ->
                        onIdCheck(item)
                    }
                } else {
                    isStandardListAdapter!!.deselectAll()
                    binding.rytSubjectDropDown.visibility = View.GONE
                    binding.rytLevelDropDown.visibility = View.GONE
                    binding.subjectlabel.visibility = View.GONE
                    isStandardListAdapter!!.itemList?.forEach { item ->
                        onIdUnchecked(item)
                    }
                }
            } else if (isSelectedType == 2) {
                Log.d("isComing", "isComing")

                if (binding.chAllSelect.isChecked) {
                    isSectionAdapter!!.selectAll()
                    isSectionAdapter!!.itemList?.forEach { item ->
                        onIdCheck(item)
                    }
                } else {
                    isSectionAdapter!!.deselectAll()
                    isSectionAdapter!!.itemList?.forEach { item ->
                        onIdUnchecked(item)
                    }
                    binding.rytSubjectDropDown.visibility = View.GONE
                    binding.rytLevelDropDown.visibility = View.GONE
                    binding.subjectlabel.visibility = View.GONE

                }
            } else if (isSelectedType == 3) {

                if (binding.chAllSelect.isChecked) {
                    isGroupStaffAdapter!!.selectAll()
                    isGroupStaffAdapter!!.itemList?.forEach { item ->
                        onIdCheck(item)
                    }
                } else {
                    isGroupStaffAdapter!!.deselectAll()
                    isGroupStaffAdapter!!.itemList?.forEach { item ->
                        onIdUnchecked(item)
                    }
                    binding.rytSubjectDropDown.visibility = View.GONE
                    binding.rytLevelDropDown.visibility = View.GONE
                    binding.subjectlabel.visibility = View.GONE

                }
            } else if (isSelectedType == 4) {

                if (binding.chAllSelect.isChecked) {
                    isGroupStaffAdapter!!.selectAll()
                    isGroupStaffAdapter!!.itemList?.forEach { item ->
                        onIdCheck(item)
                    }
                } else {
                    isGroupStaffAdapter!!.deselectAll()
                    isGroupStaffAdapter!!.itemList?.forEach { item ->
                        onIdUnchecked(item)
                    }
                    binding.rytSubjectDropDown.visibility = View.GONE
                    binding.rytLevelDropDown.visibility = View.GONE
                    binding.subjectlabel.visibility = View.GONE
                }
            }
        }
    }

    /** This tab has nothing to choose: [message] of the API, or null when the server gave no answer. */
    private fun showEmptyList(message: String?) {
        isGetStandard = null
        binding.recyclerView.visibility = View.GONE
        binding.txtNoData.visibility = View.VISIBLE
        binding.rytStandardDropDown.visibility = View.GONE
        binding.chAllSelect.visibility = View.GONE
        binding.grouplabel.visibility = View.GONE
        binding.bottomLayout.visibility = View.GONE
        binding.txtNoData.text = message ?: getString(R.string.something_went_wrong_please_try_again_later)
        binding.nomessage.visibility = View.VISIBLE
        renderMessagesAudience()
        files?.showEmpty(hasAnswer = message != null)
    }

    private fun filter(text: String) {

        val currentList = if (isStaffSearchTab) {
            isGetStaffListData.orEmpty()
        } else {
            isGetGroupListData.orEmpty()
        }

        val searchWords = text.trim().lowercase().split("\\s+".toRegex())

        val filteredList = if (searchWords.isEmpty() || searchWords.first().isBlank()) {
            currentList
        } else {
            currentList.filter { item ->

                val fieldsToSearch = listOf(
                    item.name?.lowercase().orEmpty(),
                    item.roll_no?.lowercase().orEmpty(),
                    item.admission_no?.lowercase().orEmpty(),
                    item.designation?.lowercase().orEmpty(),
                    item.created_on?.lowercase().orEmpty()
                )

                searchWords.all { word ->
                    fieldsToSearch.any { field ->
                        field.contains(word)
                    }
                }
            }
        }

        if (filteredList.isNotEmpty()) {

            isGroupStaffAdapter?.updateData(filteredList)
            if (isStaffSearchTab) {
//                Staff Seacrh
                binding.txtNoData.visibility = View.GONE
                binding.recyclerView.visibility = View.VISIBLE
                binding.chAllSelect.visibility = View.VISIBLE
                binding.grouplabel.visibility = View.VISIBLE
                binding.bottomLayout.visibility = View.VISIBLE
                binding.nomessage.visibility = View.GONE
            } else {
                // Group Search
                binding.recyclerView.visibility = View.VISIBLE
                binding.txtNoData.visibility = View.GONE
                binding.chAllSelect.visibility = View.VISIBLE
                binding.grouplabel.visibility = View.VISIBLE
                binding.nomessage.visibility = View.GONE
                binding.bottomLayout.visibility = View.VISIBLE
                binding.lblCreatedOn.visibility = View.VISIBLE
            }

        }
        else {

            if (isStaffSearchTab) {
                binding.recyclerView.visibility = View.GONE
                binding.txtNoData.visibility = View.VISIBLE
                binding.chAllSelect.visibility = View.GONE
                binding.grouplabel.visibility = View.GONE
                binding.bottomLayout.visibility = View.GONE
                binding.txtNoData.text = getString(R.string.no_data_found)
                binding.nomessage.visibility = View.VISIBLE
            } else {
                // Group Search Empty
                binding.recyclerView.visibility = View.GONE
                binding.txtNoData.visibility = View.VISIBLE
                binding.chAllSelect.visibility = View.GONE
                binding.grouplabel.visibility = View.GONE
                binding.bottomLayout.visibility = View.GONE
                binding.nomessage.visibility = View.VISIBLE
                binding.lblCreatedOn.visibility = View.GONE
                binding.txtNoData.text = getString(R.string.no_data_found)
            }
        }
        renderMessagesAudience()
    }




    private fun tapVisibility() {
        Log.d("Tap Visibility Check", "Tap Debug Check")
        if (isUserDetails!!.staff_role == Constant.isStaffRole) {
            when (SELECTED_MENU_ID) {
                Constant.M_QUIZ_EXAM -> {
                    binding.nomessage.visibility = View.GONE
                    binding.nomessageEntire.visibility = View.GONE
                    binding.tabLayout.visibility = View.GONE
                    changeTapBg(Constant.isSection)
                }

                M_ASSIGNMENT -> {

                    binding.nomessage.visibility = View.GONE
                    binding.nomessageEntire.visibility = View.GONE
                    binding.tabLayout.visibility = View.GONE
                    changeTapBg(Constant.isSection)
                }

                M_LSRW -> {
                    binding.nomessage.visibility = View.GONE
                    binding.nomessageEntire.visibility = View.GONE
                    binding.tabLayout.visibility = View.GONE
                    changeTapBg(Constant.isSection)
                }

                else -> {

                    binding.nomessage.visibility = View.GONE
                    binding.nomessageEntire.visibility = View.GONE
                    binding.tapEntireSchool.visibility = View.GONE
                    binding.tapStandards.visibility = View.GONE
                    binding.tabSectionsStudent.visibility = View.VISIBLE
                    binding.tabGroups.visibility = View.VISIBLE
                    binding.tapStaffs.visibility = View.GONE
                    changeTapBg(Constant.isSection)
                }
            }
            binding.tapStandards.visibility = View.GONE

        } else {
            Log.d("SELECTED_SCHOOL_MENU", SELECTED_MENU_ID.toString())
            when (SELECTED_MENU_ID) {
                Constant.M_QUIZ_EXAM -> {
                    binding.nomessage.visibility = View.GONE
                    binding.nomessageEntire.visibility = View.GONE
                    binding.tabLayout.visibility = View.GONE
                    changeTapBg(Constant.isSection)
                }

                M_ASSIGNMENT -> {
                    binding.nomessage.visibility = View.GONE
                    binding.nomessageEntire.visibility = View.GONE
                    binding.tabLayout.visibility = View.GONE
                    changeTapBg(Constant.isSection)
                }

                M_LSRW -> {
                    binding.nomessage.visibility = View.GONE
                    binding.nomessageEntire.visibility = View.GONE
                    binding.tabLayout.visibility = View.GONE
                    changeTapBg(Constant.isSection)

                }

                M_SCHOOL_CLASS_EVENTS -> {
                    binding.textdesc.visibility = View.VISIBLE
                    binding.bottomLayout.visibility = View.VISIBLE
                    binding.nomessageEntire.visibility = View.VISIBLE
                    binding.tapEntireSchool.visibility = View.VISIBLE
                    binding.tapStandards.visibility = View.VISIBLE
                    binding.tabSectionsStudent.visibility = View.GONE
                    binding.tabGroups.visibility = View.VISIBLE
                    binding.tapStaffs.visibility = View.GONE
                    changeTapBg(Constant.isStandard)
                    isGetAcademicYear()
                }

                else -> {
                    binding.textdesc.visibility = View.VISIBLE
                    binding.bottomLayout.visibility = View.VISIBLE
                    binding.nomessageEntire.visibility = View.VISIBLE
                    binding.tapEntireSchool.visibility = View.VISIBLE
                    binding.tapStandards.visibility = View.VISIBLE
                    binding.tabSectionsStudent.visibility = View.VISIBLE
                    binding.tabGroups.visibility = View.VISIBLE
                    binding.tapStaffs.visibility = View.VISIBLE
                    changeTapBg(Constant.isStandard)
                    isGetAcademicYear()

                }
            }
        }
    }

    private fun isLoadStaffData(data: List<NameAndIds>) {
        useStandardGrid(false)
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        isGroupStaffAdapter = GroupStaffAdapter(
            false, data, this@RecipientActivity, this, Constant.isShimmerViewDisable, messagesRow = hasSelectedFooter
        )
        binding.recyclerView.adapter = isGroupStaffAdapter
        renderMessagesAudience()
    }

    private fun isLoadGroupData(isGetGroupListData: List<NameAndIds>?) {
        useStandardGrid(false)
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        isGroupStaffAdapter = GroupStaffAdapter(
            true, isGetGroupListData, this@RecipientActivity, this, Constant.isShimmerViewDisable,
            messagesRow = hasSelectedFooter
        )
        binding.recyclerView.adapter = isGroupStaffAdapter
        renderMessagesAudience()
    }

    private fun isLoadCheckLevelData(data: List<GetCheckLevelData>?) {
        if (data.isNullOrEmpty()) return

        val levelList = data.toMutableList()
        levelList.add(0, GetCheckLevelData(0))

        val displayList = levelList.map {
            if (it.level == 0) "Select Level" else "Level ${it.level}"
        }
        val adapter = ArrayAdapter(this, R.layout.sc_spinner_item, displayList)
        adapter.setDropDownViewResource(R.layout.sc_spinner_dropdown_item)
        binding.isSpinnerLevel.adapter = adapter
        binding.isSpinnerLevel.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val selectedLevel = levelList[position]
                    Log.d("DropdownMenu", "Clicked Level: ${selectedLevel.level}")

                    selectedLevelValue = if (position != 0) {
                        selectedLevel.level
                    } else {
                        0
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        binding.isSpinnerLevel.setSelection(0)
    }

    private fun isLoadData(isSection: List<Section>?) {
        if (isSection!!.size > 0) {
            binding.recyclerView.visibility = View.VISIBLE
            binding.chAllSelect.visibility = View.VISIBLE
        } else {
            binding.recyclerView.visibility = View.GONE
            binding.chAllSelect.visibility = View.GONE
            Constant.showDataValidationNoDashboardRedirectSubject(
                resources.getString(R.string.Oops),
                this.getString(R.string.no_section_found),
                this
            )
        }
        useStandardGrid(false)
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        isSectionAdapter = SectionListAdapter(
            isSection, this@RecipientActivity, this, Constant.isShimmerViewDisable
        )
        binding.recyclerView.adapter = isSectionAdapter
        renderMessagesAudience()
    }

    private fun isLoadTheStandardData(isGetStandard: List<Standard>?) {
        useStandardGrid(isMessages)
        binding.recyclerView.layoutManager =
            if (isMessages) GridLayoutManager(this, 4) else LinearLayoutManager(this)
        isStandardListAdapter = StandardListAdapter(
            isGetStandard, this, this, Constant.isShimmerViewDisable,
            rowLayout = when {
                isMessages -> R.layout.item_msg_standard_tile
                files != null -> R.layout.item_files_standard
                else -> R.layout.group_list_item
            }
        )
        binding.recyclerView.adapter = isStandardListAdapter
        renderMessagesAudience()
    }

    private fun isLoadAcademicYear(isAcademicYear: List<AcademicYear>?) {
        val adapter = AcademicYearAdapter(this, isAcademicYear)
        binding.isSpinner.adapter = adapter

        var lastSelectedPosition = -1
        var isFirstLoad = true

        binding.isSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>, view: View?, position: Int, id: Long
            ) {
                if (!isFirstLoad && lastSelectedPosition == position) return

                lastSelectedPosition = position
                adapter.selectedPosition = position
                chooseAcademicYear(isAcademicYear!![position])
                isFirstLoad = false
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    /** Another year: nothing is chosen any more, and the list of the open tab is loaded again. */
    private fun chooseAcademicYear(year: AcademicYear) {
        isSelectedAcademicYear = year.year
        isAcademicYearId = year.id
        isCurrentAcademicYear = year.current_academic_year
        binding.nomessage.visibility = View.GONE

        isSectionSelectedIds.clear()
        isStandardSelectedIds.clear()
        isGroupSelectedIds.clear()
        binding.subjectlabel.visibility = View.GONE
        binding.rytSubjectDropDown.visibility = View.GONE
        binding.rytLevelDropDown.visibility = View.GONE
        selectedIds.clear()
        binding.btnSpecificStudent.isEnabled = false
        binding.btnSpecificStudent.background =
            ContextCompat.getDrawable(this, R.drawable.sc_btn_outline_state)
        binding.chAllSelect.isChecked = false

        when (isSelectedType) {
            1, 2 -> isGetStandardSection()
            3 -> isGetGroupList()
            4 -> isGetStaffList()
        }
    }

    private fun isLoadSubject(isSubject: List<NameAndIds>?) {
        if (isSubject.isNullOrEmpty()) return

        val subjectList = isSubject.toMutableList()
        val adapter = SubjectLoadAdapter(this, subjectList)
        binding.isSpinnerSubject.adapter = adapter

        binding.isSpinnerSubject.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    adapter.selectedPosition = position
                    adapter.notifyDataSetChanged()

                    val selectedItem = subjectList[position]
                    Log.d(
                        "DropdownMenu",
                        "Clicked Subject: ID = ${selectedItem.id}, Name = ${selectedItem.name}"
                    )
                    isSubjectId = selectedItem.id

                    if (Constant.M_QUIZ_EXAM == SELECTED_MENU_ID) {
                        binding.rytLevelDropDown.visibility = View.VISIBLE
                        isCheckLevel()
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        binding.isSpinnerSubject.setSelection(0)
    }


    private fun isLoadStandard(isStandard: List<Standard>?) {
        val adapter = StandardDropDownListAdapter(this, isStandard)
        binding.isSpinnerSection.adapter = adapter
        binding.chAllSelect.isChecked = false
        isSectionId.clear()
        isSectionSelectedIds.clear()
        binding.isSpinnerSection.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    adapter.selectedPosition = position
                    adapter.notifyDataSetChanged()
                    isStandard!![position]
                    Log.d(
                        "DropdownMenu",
                        "Clicked Standard Year: ID = ${isStandard!![position].id}, Year = ${isStandard[position].name}"
                    )

                    isStandardId = isStandard[position].id.toString()
                    isSection = isStandard[position].sections
                    binding.recyclerView.visibility = View.VISIBLE
                    binding.rytSubjectDropDown.visibility = View.GONE
                    binding.rytLevelDropDown.visibility = View.GONE
                    binding.subjectlabel.visibility = View.GONE
                    binding.chAllSelect.isChecked = false
                    isSectionId.clear()
                    isSectionSelectedIds.clear()
//                    Every time when we change the Class we need to disable the specfic student
                    binding.btnSpecificStudent.isEnabled = false
                    binding.btnSpecificStudent.background =
                        ContextCompat.getDrawable(this@RecipientActivity, R.drawable.sc_btn_outline_state)
                    binding.chAllSelect.isChecked = false
                    isLoadData(isSection)
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }


    override fun onClick(p0: View?) {
        when (p0?.id) {

            R.id.imgBack -> {
                onBackPressed()
            }

            R.id.rytAcademicYear -> {
                val sub = Constant.isMailTitle
                val body = Constant.isMailSend
                Constant.redirectToMail(this, binding.lblSupportMail.text.toString(), sub, body)
            }

            R.id.btnSpecificStudent -> {
                selectedIds = isSectionSelectedIds.map { it.id.toString() }.toMutableList()
                val intent = Intent(this@RecipientActivity, SpecificStudent::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                intent.putExtra(Constant.isAcademicYearId, isAcademicYearId)
                intent.putExtra(Constant.isCurrentAcademicYear, isCurrentAcademicYear)
                intent.putExtra(Constant.lblAcademicYear, isSelectedAcademicYear)
                intent.putStringArrayListExtra(Constant.isSelectedId, ArrayList(selectedIds))
                if (SELECTED_MENU_ID == M_ASSIGNMENT) {
                    intent.putExtra(Constant.assignment_data, isAssignmentData)
                    intent.putExtra("subject_id", isSubjectId)
                }
                startActivity(intent)
            }

            R.id.rytSend -> {
                homework?.let {
                    it.pick?.let(::confirmHomework)
                    return
                }
                event?.let {
                    it.pick?.let(::confirmEvent)
                    return
                }
                var isTypeOfName = ""

                Log.d("isSelectedType++", isSelectedType.toString())
                when (isSelectedType) {
                    0 -> {
                        isTargetType = Constant.isSchool
                        isCircularType = Constant.school
                        selectedIds.clear()
                        isTypeOfName = "School"
                        isStaffDetails!!.school_id.let {
                            selectedIds.add(it)
                        }
                    }

                    1 -> {
                        isTargetType = Constant.isStandard
                        isCircularType = Constant.standard
                        isTypeOfName = resources.getString(R.string.Standard)
                        selectedIds = isStandardSelectedIds.map { it.id.toString() }.toMutableList()
                    }

                    2 -> {
                        isTargetType = Constant.isSection
                        isCircularType = Constant.section
                        isTypeOfName = resources.getString(R.string.Section)
                        selectedIds = isSectionSelectedIds.map { it.id.toString() }.toMutableList()
                    }

                    3 -> {
                        selectedIds = isGroupSelectedIds.map { it.id.toString() }.toMutableList()
                        isTargetType = Constant.isGroup
                        isCircularType = Constant.group
                        isTypeOfName = resources.getString(R.string.Group)
                    }

                    4 -> {
                        selectedIds = isGroupSelectedIds.map { it.id.toString() }.toMutableList()
                        isTypeOfName = resources.getString(R.string.Staff)
                        isTargetType = Constant.isStaff
                        isCircularType = Constant.staff
                    }
                }

                for (id in selectedIds) {
                    Log.d("isSelectedIds", id.toString())
                }
                if (selectedIds.isNotEmpty()) {
                    var isAcademicYearNote: String? = null
                    if (!isCurrentAcademicYear) {
                        if (isTargetType != Constant.isStaff) {
                            isAcademicYearNote =
                                resources.getString(R.string.NOTE_message_addressed) + " " + isSelectedAcademicYear + " " + resources.getString(
                                    R.string.which_communication_academic
                                )
                        } else {
                            isAcademicYearNote =
                                resources.getString(R.string.are_you_sure_you_want_to_sent)
                        }
                    } else {
                        isAcademicYearNote =
                            resources.getString(R.string.are_you_sure_you_want_to_sent)
                    }

                    if (Constant.M_QUIZ_EXAM == SELECTED_MENU_ID || M_LSRW == SELECTED_MENU_ID) {
                        if (isSubjectId == null) {
                            Constant.showValidationAlertPopup(
                                getString(R.string.alert),
                                getString(R.string.select_the_subject),
                                this
                            )
                        } else {
                            if (Constant.M_QUIZ_EXAM == SELECTED_MENU_ID) {
                                if (selectedLevelValue == 0) {
                                    Constant.showValidationAlertPopup(
                                        getString(R.string.alert),
                                        getString(R.string.select_the_level),
                                        this
                                    )
                                } else {
                                    showSendConfirmationDialog(
                                        resources.getString(R.string.selected_target_1) + selectedIds.size.toString() + " " + isTypeOfName + resources.getString(
                                            R.string._s
                                        ), isAcademicYearNote
                                    )

                                }
                            } else {
                                showSendConfirmationDialog(
                                    resources.getString(R.string.selected_target_1) + selectedIds.size.toString() + " " + isTypeOfName + resources.getString(
                                        R.string._s
                                    ), isAcademicYearNote!!
                                )
                            }

                        }

                    } else {

                        showSendConfirmationDialog(
                            resources.getString(R.string.selected_target_1) + selectedIds.size.toString() + " " + isTypeOfName + resources.getString(
                                R.string._s
                            ), isAcademicYearNote
                        )
                    }

                } else {
                    Constant.showValidationAlertPopup(
                        getString(
                            R.string.alert
                        ),
                        resources.getString(R.string.Please_select_leastone) + " " + isTypeOfName + " " + resources.getString(
                            R.string.send_message
                        ),
                        this
                    )
                }
            }

            R.id.tapEntireSchool -> {
                if (isClickedTab != Constant.isSchool) {
                    binding.rytSearch1.visibility = View.GONE
                    binding.txtSearch1.text.clear()
                    binding.toolbarLayout.imgSearchToolBar.visibility= View.GONE
                    changeTapBg(Constant.isSchool)
                }
            }

            R.id.tapStandards -> {
                if (isClickedTab != Constant.isStandard) {
                    binding.rytSearch1.visibility = View.GONE
                    binding.txtSearch1.text.clear()
                    binding.toolbarLayout.imgSearchToolBar.visibility= View.GONE
                    changeTapBg(Constant.isStandard)
                }
            }

            R.id.tabSectionsStudent -> {
                if (isClickedTab != Constant.isSection) {
                    binding.rytSearch1.visibility = View.GONE
                    binding.txtSearch1.text.clear()
                    binding.toolbarLayout.imgSearchToolBar.visibility= View.GONE
                    changeTapBg(Constant.isSection)
                }
            }

            R.id.tabGroups -> {
                if (isClickedTab != Constant.isGroup) {
                    isStaffSearchTab = false
                    binding.txtSearch1.text.clear()
                    binding.rytSearch1.visibility = View.GONE
                    changeTapBg(Constant.isGroup)
                }
            }

            R.id.tapStaffs -> {
                if (isClickedTab != Constant.isStaff) {
                    isStaffSearchTab = true
                    binding.txtSearch1.text.clear()
                    binding.rytSearch1.visibility = View.GONE
                    changeTapBg(Constant.isStaff)
                }
            }
        }
    }


    /** Homework has its own page here; the calls and the sending stay the ones of this screen. */
    private fun setupHomework() {
        binding.toolbarLayout.lblSchoolName.setText(R.string.sc_hw_send_to)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        homework = HomeworkTarget(
            screen = binding,
            loadYears = ::isGetAcademicYear,
            loadStandards = { yearId ->
                isAcademicYearId = yearId
                isGetStandardSection()
            },
            loadSubjects = ::isGetSubjectList
        )
    }

    /** Takes over what was picked for the request, and asks before it is sent. */
    private fun confirmHomework(pick: HomeworkPick) {
        isTargetType = Constant.isSection
        selectedIds = pick.sections.map { it.id.toString() }.toMutableList()
        isSubjectId = pick.subject.id
        isAcademicYearId = pick.year.id
        HomeworkPopups.confirm(this, pick, sendQuestion(pick.year), ::sendAfterConfirm)
    }

    /** "Are you sure…", or the note about a past academic year. */
    private fun sendQuestion(year: AcademicYear): String =
        if (year.current_academic_year) getString(R.string.sc_msg_review_question)
        else listOf(
            getString(R.string.NOTE_message_addressed), year.year, getString(R.string.which_communication_academic)
        ).joinToString(" ")

    /** Events have their own page here too. */
    private fun setupEvent() {
        binding.toolbarLayout.lblSchoolName.setText(R.string.sc_ev_send_to)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        setupSelectedFooter()
        event = EventTarget(
            screen = binding,
            isStaff = isUserDetails?.staff_role == Constant.isStaffRole,
            loadYears = ::isGetAcademicYear,
            loadStandards = { yearId ->
                isAcademicYearId = yearId
                isGetStandardSection()
            },
            loadGroups = { yearId ->
                isAcademicYearId = yearId
                isGetGroupList()
            }
        )
    }

    private fun confirmEvent(pick: EventPick) {
        isTargetType = pick.type
        selectedIds =
            if (pick.type == Constant.isSchool) listOfNotNull(isStaffDetails?.school_id).toMutableList()
            else pick.ids.map(Int::toString).toMutableList()
        isAcademicYearId = pick.year.id
        EventPopups.confirmSend(this, pick.count, sendQuestion(pick.year), ::sendAfterConfirm)
    }

    private fun setupFiles() {
        binding.toolbarLayout.lblSchoolName.setText(R.string.sc_fl_send_to)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        files = FilesTarget(binding, loadYears = ::isGetAcademicYear, loadYear = ::chooseAcademicYear)
        setupSelectedFooter()
        renderMessagesAudience()
    }

    private fun setupQuiz() {
        binding.toolbarLayout.lblSchoolName.setText(R.string.sc_qz_send_to)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.setupSendColors()
        setupSelectedFooter()
        renderMessagesAudience()
    }

    /** Redesign, Messages only: step 2 of 3 and the message being sent, with Edit back to the compose step. */
    private fun setupMessagesChrome() {
        if (SELECTED_MENU_ID != M_COMMUNICATION) return
        MessagesSteps.show(binding.layoutSteps, 2)
        binding.layoutSteps.root.visibility = View.VISIBLE
        MessagesSteps.bindPassCard(this, binding.layoutPassCard)
        binding.lblSend.text = getString(R.string.sc_msg_step_review)
    }

    // ---- Messages step 2 "Choose audience" and step 3 "Review and send" (Messages only) ----

    private val isMessages get() = SELECTED_MENU_ID == M_COMMUNICATION

    private val isQuiz get() = SELECTED_MENU_ID == Constant.M_QUIZ_EXAM

    /** Messages, Files and Quiz show what is selected next to the send button. */
    private val hasSelectedFooter get() = isMessages || files != null || isQuiz

    /** School card, field labels, tiles and the footer summary + Review button. */
    private fun setupMessagesAudience() {
        if (!isMessages) return
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.sc_msg_choose_audience)

        // The school the message goes out from: the signed-in staff's school (SharedPreference StaffDetails)
        val staff = isStaffDetails!!
        binding.lnrMsgSchool.visibility = View.VISIBLE
        binding.lblMsgSchoolName.text = staff.school_name
        // Address, else city (either can be missing in the stored login response)
        binding.lblMsgSchoolAddress.text =
            listOf<String?>(staff.school_address, staff.city).firstOrNull { !it.isNullOrBlank() }.orEmpty().trim()
        binding.lblMsgSchoolAddress.isVisible = binding.lblMsgSchoolAddress.text.isNotBlank()
        Glide.with(this).load(staff.school_logo).placeholder(R.drawable.school_sample)
            .error(R.drawable.school_sample).into(binding.imgMsgSchoolLogo)
        // Change: staff who picked this school on the school list go back to it (same rule as
        // CommunicationSchool.openRecipientScreen)
        val role = isUserDetails?.staff_role
        val canChange = (isUserDetails?.staff_details?.size ?: 0) > 1 &&
                (role == Constant.isGroupHeadRole || role == Constant.isPrincipalRole || role == Constant.isAdminRole)
        binding.lblMsgSchoolChange.isVisible = canChange
        if (canChange) binding.lnrMsgSchoolCard.setOnClickListener { finish() }

        // Field labels 13sp secondary; recipient tiles share the row with no gaps
        listOf(binding.tvAcademicYearLabel, binding.lblSendToLabel).forEach {
            it.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            TextViewCompat.setLineHeight(it, resources.getDimensionPixelSize(R.dimen.eighteen))
            it.setTextColor(ContextCompat.getColor(this, R.color.sc_ink_secondary))
        }
        listOf(binding.tapStandards, binding.tabSectionsStudent, binding.tabGroups, binding.tapStaffs).forEach {
            it.updateLayoutParams<LinearLayout.LayoutParams> { marginStart = 0 }
        }
        // The gap under the message card stays outside the scroll area, so it never scrolls away
        binding.layoutPassCard.root.updateLayoutParams<LinearLayout.LayoutParams> {
            bottomMargin = resources.getDimensionPixelSize(R.dimen.ten)
        }
        binding.scrollRytList.getChildAt(0).updatePadding(top = 0)
        binding.recyclerView.addItemDecoration(standardGridGap)

        // Footer: "Selected" + summary, and Review (no icon)
        setupSelectedFooter()
        binding.imgSendIcon.visibility = View.GONE
        binding.bottomLayout.updatePadding(bottom = resources.getDimensionPixelSize(R.dimen.twenty_four))

        binding.layoutMsgReview.btnReviewCancel.setOnClickListener { setMessagesReview(false) }
        binding.layoutMsgReview.lnrReviewSend.setOnClickListener {
            setMessagesReview(false)
            sendAfterConfirm()
        }
        renderMessagesAudience()
    }

    private fun setupSelectedFooter() {
        binding.chAllSelect.setTextColor(ContextCompat.getColor(this, R.color.sc_ink))
        binding.chAllSelect.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        val dp22 = resources.getDimensionPixelSize(R.dimen.twenty_two)
        binding.lnrMsgSelected.visibility = View.VISIBLE
        binding.rytSend.updateLayoutParams<LinearLayout.LayoutParams> {
            width = LinearLayout.LayoutParams.WRAP_CONTENT
            weight = 0f
        }
        binding.rytSend.minimumWidth = resources.getDimensionPixelSize(R.dimen.one_fifty)
        binding.rytSend.updatePadding(left = dp22, right = dp22)
    }

    /**
     * Messages, Files and Quiz, after any change: selection summary, Select-all position and the always-visible group /
     * staff search.
     */
    private fun renderMessagesAudience() {
        if (!hasSelectedFooter) return
        val selected = messagesTargetCount()
        binding.lblMsgSelectedSummary.text = selected ?: getString(R.string.sc_msg_none_yet)
        binding.lnrMsgSelected.isVisible = !binding.btnSpecificStudent.isVisible
        if (!isMessages) binding.enableSend(selected != null)
        files?.let {
            it.show(if (isSelectedType == 1) isGetStandard.orEmpty() else emptyList(), isStandardSelectedIds)
        }

        // Select all sits on the heading row (as designed); on Section / Student it stays under
        // the standard dropdown, where it selects that standard's sections.
        val inHeading = isSelectedType != 2
        val target: ViewGroup = if (inHeading) binding.frmHeadingSelectAll else binding.rlaSelectAllRow
        if (binding.chAllSelect.parent !== target) {
            (binding.chAllSelect.parent as ViewGroup).removeView(binding.chAllSelect)
            target.addView(binding.chAllSelect, 0)
        }
        binding.frmHeadingSelectAll.isVisible = inHeading

        // Groups: the created date is under each name
        binding.lblCreatedOn.visibility = View.GONE

        // Groups and Staff: search is always open under the heading, so there is no toolbar icon.
        // The heading stays when a search finds nothing, so the field does not jump while typing.
        val isStaffTab = isSelectedType == 4
        val hasSearch = when (isSelectedType) {
            3 -> !isGetGroupListData.isNullOrEmpty()
            4 -> !isGetStaffListData.isNullOrEmpty()
            else -> false
        }
        binding.toolbarLayout.imgSearchToolBar.visibility = View.GONE
        binding.rytSearch1.isVisible = hasSearch
        if (hasSearch) {
            binding.grouplabel.visibility = View.VISIBLE
            binding.txtSearch1.hint =
                getString(if (isStaffTab) R.string.sc_msg_search_staff else R.string.sc_msg_search_groups)
        }
    }

    /** "1 group", "3 standards" … from the current selection; the entire school by name; null when none. */
    private fun messagesTargetCount(): String? {
        if (isSelectedType == 0) return getString(R.string.entire_school)
        val (count, plural) = when (isSelectedType) {
            1 -> isStandardSelectedIds.size to R.plurals.sc_msg_n_standards
            2 -> isSectionSelectedIds.size to R.plurals.sc_msg_n_sections
            3 -> isGroupSelectedIds.size to R.plurals.sc_msg_n_groups
            else -> isGroupSelectedIds.size to R.plurals.sc_msg_n_staff
        }
        return if (count == 0) null else resources.getQuantityString(plural, count, count)
    }

    /** Names of the selection, none for the entire school. */
    private fun selectedNames(): List<String> = when (isSelectedType) {
        1 -> isStandardSelectedIds.map { it.name }
        2 -> isSectionSelectedIds.map { it.name }
        3, 4 -> isGroupSelectedIds.map { it.name }
        else -> emptyList()
    }

    /** Messages step 3: full-screen review in place of the confirmation pop-up ([note] = academic-year note). */
    private fun showMessagesReview(note: String) {
        val review = binding.layoutMsgReview
        MessagesSteps.fillReviewMessage(this, review)
        // To: the school and the academic year picked on this screen
        review.lblReviewTo.text = isStaffDetails?.school_name.orEmpty()
        review.lblReviewToSub.text = (binding.isSpinner.selectedItem as? AcademicYear)?.year
            ?.let { getString(R.string.sc_msg_year_line, it) }.orEmpty()
        review.lblReviewCount.text = messagesTargetCount().orEmpty()
        review.lblReviewNames.text = selectedNames().joinToString(", ")
        review.lblReviewNames.isVisible = review.lblReviewNames.text.isNotBlank()
        review.imgReviewTarget.setImageResource(
            when (isSelectedType) {
                0 -> R.drawable.ic_sc_recip_buildings
                1 -> R.drawable.ic_sc_recip_chalkboard
                2 -> R.drawable.ic_sc_recip_student
                3 -> R.drawable.ic_sc_recip_users_three
                else -> R.drawable.ic_sc_recip_id_badge
            }
        )
        // A past academic year keeps the note the pop-up carried
        review.lblReviewNote.text = note
        review.lblReviewNote.isVisible = !isCurrentAcademicYear
        setMessagesReview(true)
    }

    private fun setMessagesReview(show: Boolean) {
        binding.layoutMsgReview.root.isVisible = show
        binding.scrollRytList.isVisible = !show
        binding.layoutPassCard.root.isVisible = !show
        binding.bottomLayout.isVisible = !show // Review was tapped in the footer, so it was showing
        MessagesSteps.show(binding.layoutSteps, if (show) 3 else 2)
        binding.layoutSteps.root.setBackgroundColor(
            if (show) ContextCompat.getColor(this, R.color.sc_page_soft) else Color.TRANSPARENT
        )
        binding.toolbarLayout.lblParentToolBar.text =
            getString(if (show) R.string.sc_msg_review_title else R.string.sc_msg_choose_audience)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Back on the review returns to the audience step
        if (isMessages && binding.layoutMsgReview.root.isVisible) {
            setMessagesReview(false)
            return
        }
        super.onBackPressed()
    }

    /** Messages standards: 4-column tile grid (10dp gaps) instead of the list card. */
    private fun useStandardGrid(grid: Boolean) {
        binding.recyclerView.setBackgroundResource(if (grid) 0 else R.drawable.sc_msg_list_card)
        val pad = if (grid) 0 else resources.getDimensionPixelSize(R.dimen.four)
        binding.recyclerView.updatePadding(top = pad, bottom = pad)
    }

    private val standardGridGap = object : RecyclerView.ItemDecoration() {
        override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
            val grid = parent.layoutManager as? GridLayoutManager ?: return
            val position = parent.getChildAdapterPosition(view)
            if (position < 0) return
            val gap = resources.getDimensionPixelSize(R.dimen.ten)
            val span = grid.spanCount
            val column = position % span
            val start = column * gap / span
            val end = gap - (column + 1) * gap / span
            if (parent.layoutDirection == View.LAYOUT_DIRECTION_RTL) outRect.set(end, 0, start, 0)
            else outRect.set(start, 0, end, 0)
            if (position >= span) outRect.top = gap
        }
    }

    private fun changeTapBg(type: Int) {

        isClickedTab = type
        // Redesign: the selected recipient-type tile is drawn from its state (no background swap)
        binding.tapEntireSchool.isSelected = type == Constant.isSchool
        binding.tapStandards.isSelected = type == Constant.isStandard
        binding.tabSectionsStudent.isSelected = type == Constant.isSection
        binding.tabGroups.isSelected = type == Constant.isGroup
        binding.tapStaffs.isSelected = type == Constant.isStaff

        when (type) {
            Constant.isSchool -> {
                isSelectedType = 0
                binding.nomessageEntire.visibility = View.VISIBLE
                binding.nomessage.visibility = View.GONE
                binding.txtNoData.visibility = View.GONE
                binding.lblCreatedOn.visibility = View.GONE
                binding.chAllSelect.isChecked = false
                binding.chAllSelect.visibility = View.GONE
                isGroupSelectedIds.clear()
                isStandardSelectedIds.clear()
                isSectionSelectedIds.clear()
                selectedIds.clear()
                binding.rytStandardDropDown.visibility = View.GONE
                binding.grouplabel.visibility = View.GONE
                binding.recyclerView.visibility = View.GONE
                binding.rytSubjectDropDown.visibility = View.GONE
                binding.subjectlabel.visibility = View.GONE
                binding.textdesc.visibility = View.VISIBLE
                binding.bottomLayout.visibility = View.VISIBLE
                binding.btnSpecificStudent.visibility = View.GONE

            }

            Constant.isStandard -> {
                isSelectedType = 1

                binding.nomessage.visibility = View.GONE
                binding.nomessageEntire.visibility = View.GONE
                binding.lblCreatedOn.visibility = View.GONE
                binding.txtNoData.visibility = View.GONE
                binding.chAllSelect.visibility = View.GONE
                binding.chAllSelect.isChecked = false
                isGroupSelectedIds.clear()
                isStandardSelectedIds.clear()
                isSectionSelectedIds.clear()
                selectedIds.clear()
                isDropDown = false
                isGetStandardSection()
                binding.rytStandardDropDown.visibility = View.GONE
                binding.grouplabel.text = resources.getString(R.string.Standards)
                binding.grouplabel.visibility = View.VISIBLE
                binding.rytSubjectDropDown.visibility = View.GONE
                binding.subjectlabel.visibility = View.GONE
                binding.textdesc.visibility = View.GONE
                binding.bottomLayout.visibility = View.GONE
                binding.btnSpecificStudent.visibility = View.GONE

            }

            Constant.isSection -> {
                isSelectedType = 2

                binding.nomessage.visibility = View.GONE
                binding.nomessageEntire.visibility = View.GONE
                binding.txtNoData.visibility = View.GONE
                binding.lblCreatedOn.visibility = View.GONE
                binding.chAllSelect.isChecked = false

                isGroupSelectedIds.clear()
                isStandardSelectedIds.clear()
                isSectionSelectedIds.clear()
                selectedIds.clear()
                isDropDown = true
                isGetStandardSection()
                binding.recyclerView.visibility = View.GONE
                binding.rytStandardDropDown.visibility = View.GONE
                binding.textdesc.visibility = View.GONE
                binding.bottomLayout.visibility = View.GONE
                binding.grouplabel.visibility = View.VISIBLE
                binding.grouplabel.text = resources.getString(R.string.Standards)

                binding.chAllSelect.visibility = View.GONE
                binding.rytSubjectDropDown.visibility = View.GONE
                binding.subjectlabel.visibility = View.GONE
                if (SELECTED_MENU_ID == M_COMMUNICATION || SELECTED_MENU_ID == M_ATTACHMENTS || SELECTED_MENU_ID == M_ASSIGNMENT) {
                    binding.btnSpecificStudent.visibility = View.VISIBLE
                } else {
                    binding.btnSpecificStudent.visibility = View.GONE
                }
                binding.btnSpecificStudent.isEnabled = false
                binding.btnSpecificStudent.background =
                    ContextCompat.getDrawable(this@RecipientActivity, R.drawable.sc_btn_outline_state)
            }

            Constant.isGroup -> {
                isSelectedType = 3

                binding.nomessage.visibility = View.GONE
                binding.nomessageEntire.visibility = View.GONE
                binding.txtNoData.visibility = View.GONE
                binding.chAllSelect.visibility = View.GONE
                binding.chAllSelect.isChecked = false
                isGroupSelectedIds.clear()
                isStandardSelectedIds.clear()
                isSectionSelectedIds.clear()
                binding.grouplabel.text = resources.getString(R.string.Groups)
                selectedIds.clear()
                binding.rytStandardDropDown.visibility = View.GONE
                binding.grouplabel.visibility = View.VISIBLE
                binding.lblCreatedOn.visibility = View.VISIBLE
                binding.btnSpecificStudent.visibility = View.GONE
                binding.recyclerView.visibility = View.GONE
                binding.rytSubjectDropDown.visibility = View.GONE
                binding.subjectlabel.visibility = View.GONE
                binding.textdesc.visibility = View.GONE
                binding.bottomLayout.visibility = View.GONE
                if (isAcademicYearId != -1) {
                    isGetGroupList()
                }
            }

            Constant.isStaff -> {
                isSelectedType = 4

                binding.nomessage.visibility = View.GONE
                binding.nomessageEntire.visibility = View.GONE
                binding.lblCreatedOn.visibility = View.GONE
                binding.recyclerView.visibility = View.GONE
                binding.txtNoData.visibility = View.GONE
                binding.chAllSelect.isChecked = false

                isGroupSelectedIds.clear()
                isStandardSelectedIds.clear()
                isSectionSelectedIds.clear()
                selectedIds.clear()
                isDropDown = false
                isGetStaffList()
                binding.rytStandardDropDown.visibility = View.GONE
                binding.grouplabel.text = resources.getString(R.string.Staff)
                binding.grouplabel.visibility = View.VISIBLE
                binding.rytSubjectDropDown.visibility = View.GONE
                binding.subjectlabel.visibility = View.GONE
                binding.chAllSelect.visibility = View.GONE
                binding.textdesc.visibility = View.GONE
                binding.bottomLayout.visibility = View.GONE
                binding.btnSpecificStudent.visibility = View.GONE
                Log.d("isDropDown", isDropDown.toString())
            }
        }
        renderMessagesAudience()
    }

    private fun isGetGroupList() {
        Constant.showLoading(this@RecipientActivity)
        appViewModel!!.isGetGroupList(isAccessToken!!, isAcademicYearId, this)
    }

    private fun isCheckLevel() {
        appViewModel!!.isGetCheckLevel(
            isAccessToken!!, isStandardId, isSubjectId!!.toString(),
            "", this
        )
    }

    private fun isGetSubjectList(isSectionId: String) {
        appViewModel!!.isGetSubjectList(
            isAccessToken!!, isAcademicYearId, isSectionId.toString(), this
        )
    }

    private fun isGetStandardSection() {
        Constant.showLoading(this@RecipientActivity)
        appViewModel!!.isGetStandardSection(isAccessToken!!.toString(), isAcademicYearId, this)
    }

    private fun isGetStaffList() {
        Constant.showLoading(this@RecipientActivity)
        appViewModel!!.isGetStaffList(
            isAccessToken!!, this
        )
    }

    private fun isGetAcademicYear() {
        Constant.showLoading(this@RecipientActivity)
        appViewModel!!.isGetAcademicYear(
            isAccessToken!!, this
        )
    }


    fun isUploadFilesInServer(isFileType: String?) {
        ProgressDialogHelper.show(this)
        ProgressDialogHelper.updateProgress(0)

        if (SELECTED_MENU_ID == M_ATTACHMENTS || SELECTED_MENU_ID == M_HOMEWORK || SELECTED_MENU_ID == M_SCHOOL_CLASS_EVENTS || SELECTED_MENU_ID == M_ASSIGNMENT || SELECTED_MENU_ID == M_LSRW) {
            if (Constant.selectedFiles.isNotEmpty()) {
                Constant.selectedFiles.removeAt(0)
            }
            Log.d("UploadDebug", "Removed first file due to menu type: $SELECTED_MENU_ID")
        }

        isTotalSelectedItem = Constant.selectedFiles.size
        Log.d("UploadDebug", "Total selected items: $isTotalSelectedItem")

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
                Log.d("UploadDebug", "No files to upload.")
            }
        }
    }

    private fun isFileUploadInAws(
        isFileType: String?,
        totalTasks: Int,
        onTaskComplete: () -> Unit
    ) {
        Log.d("ReproCheck", "isTotalSelectedItem=$isTotalSelectedItem, selectedFiles=${Constant.selectedFiles.size}, videos=${isVideoSelectedArrayList.size}")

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

        val isCountryId = SharedPreference.getCountryId(this)
        if (Constant.selectedFiles.isEmpty()) {
            if (isVideoSelectedArrayList.isEmpty()) {
                ProgressDialogHelper.dismiss()
                when (SELECTED_MENU_ID) {
                    M_HOMEWORK -> isHomeWorkSend()
                    M_COMMUNICATION -> voiceSendApi()
                    M_ASSIGNMENT -> isAssignmentSend()
                    M_LSRW -> isLsrwSkillSend()

                }
            } else {
                videoUploading(totalTasks, onTaskComplete)
            }
        } else {

            Constant.selectedFiles.size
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
                    onTaskComplete()
                },
                onComplete = {
                    Constant.selectedFiles.clear()
                    Constant.selectedFiles.addAll(newSelectedFiles)
                    val isAwsUploadingFile = ArrayList<String>()

                    val isSelectedFileCount = Constant.selectedFiles.size
                    for (i in Constant.selectedFiles.indices) {
                        isAwsUploadingPreSigned?.getPreSignedUrl(
                            Constant.selectedFiles[i].path,
                            isStaffDetails!!.school_id,
                            isFileType!!,
                            this@RecipientActivity,
                            isCountryId!!,
                            false,
                            object : UploadCallback {

                                override fun onUploadSuccess(
                                    response: String?, isFileUploaded: String?
                                ) {
                                    Log.d("Type of file",isFileType)
                                    isAwsUploadingFile.add(isFileUploaded!!)
                                    Constant.isAwsUploadedFiles.add(
                                        AwsUploadedFiles(
                                            isFileUrl = isFileUploaded,
                                            isFileType = Constant.selectedFiles.getOrNull(i)?.type?.name
                                                ?: "UNKNOWN"
                                        )
                                    )
                                    onTaskComplete()
                                    if (isTotalSelectedItem == Constant.isAwsUploadedFiles.size) {
                                        ProgressDialogHelper.dismiss()
                                        when (SELECTED_MENU_ID) {
                                            M_HOMEWORK -> isHomeWorkSend()
                                            M_COMMUNICATION -> voiceSendApi()
                                            M_ATTACHMENTS -> attachmentSendApi()
                                            M_SCHOOL_CLASS_EVENTS -> eventsendapi()
                                            M_ASSIGNMENT -> isAssignmentSend()
                                            M_LSRW -> isLsrwSkillSend()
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
                                            AlertDialog.Builder(this@RecipientActivity)
                                                .setTitle(getString(R.string.Oops))
                                                .setMessage("Files Upload failed. Please check your connection and try again.")
                                                .setCancelable(false)
                                                .setPositiveButton("Okay") { dialog, _ ->
                                                    dialog.dismiss()
                                                    val intent = Intent(this@RecipientActivity,
                                                        SchoolDashboard::class.java)
                                                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                                                    startActivity(intent)
                                                    finish()
                                                }
                                                .show()
                                        }
                                    } else {
                                        onTaskComplete()
                                    }
                                }
                            })
                    }

                    Log.d("Compressor", "All files compressed and uploaded.")
                })
        }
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
                        isFileUrl = fileItem.path, isFileType = fileItem.type.name
                    )
                )
                iterator.remove()
            }
        }

        if (isVideoSelectedArrayList.isEmpty()) {
            ProgressDialogHelper.dismiss()
            when (SELECTED_MENU_ID) {
                M_HOMEWORK -> {
                    isHomeWorkSend()
                }

                M_ATTACHMENTS -> {
                    attachmentSendApi()
                }

                M_SCHOOL_CLASS_EVENTS -> {
                    eventsendapi()
                }

                M_ASSIGNMENT -> {
                    isAssignmentSend()
                }

                M_LSRW -> {
                    isLsrwSkillSend()
                }
            }
        } else {
            for (i in isVideoSelectedArrayList.indices) {
                Thread {
                    for (x in 1..10) {
                        Thread.sleep(400)
                        runOnUiThread { onTaskComplete() }
                    }
                }.start()

                VimeoVideoUpload.uploadVideo(
                    this, "quiz", "quiz", isVideoSelectedArrayList[i].path, this
                )
            }
        }
    }


    override fun onUploadComplete(
        success: Boolean, iframe: String?, link: String?
    ) {

        if (SELECTED_MENU_ID == Constant.M_QUIZ_EXAM) {
            if (!success || link == null) {
                runOnUiThread {
                    ProgressDialogHelper.dismiss()
                    Toast.makeText(this, "Vimeo upload failed", Toast.LENGTH_SHORT).show()
                }
                return
            }

            val fileName = File(currentVideoPath!!).name

            uploadedFiles.add(
                AwsUploadedFiles(
                    isFileUrl = link, isFileType = "VIDEO", originalFileName = fileName
                )
            )
            currentIndex++
            updateProgress()
            uploadNextFile()
        } else {
            runOnUiThread {
                if (success) {
                    Log.d("link", link.toString())
                    Constant.isAwsUploadedFiles.add(
                        AwsUploadedFiles(
                            isFileUrl = link.toString(), isFileType = Constant.VIDEO
                        )
                    )

                    if (Constant.isAwsUploadedFiles.size == isTotalSelectedItem) {
                        ProgressDialogHelper.dismiss()
                        when (SELECTED_MENU_ID) {
                            M_HOMEWORK -> {
                                isHomeWorkSend()
                            }

                            M_ATTACHMENTS -> {
                                attachmentSendApi()
                            }

                            M_SCHOOL_CLASS_EVENTS -> {
                                eventsendapi()
                            }

                            M_ASSIGNMENT -> {
                                isAssignmentSend()
                            }

                            M_LSRW -> {
                                isLsrwSkillSend()
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onFailure(errorMessage: String?) {
        runOnUiThread {
            Log.e("VimeoUploadError", errorMessage ?: "Unknown error")
            ProgressDialogHelper.dismiss()
            AlertDialog.Builder(this@RecipientActivity)
                .setTitle(getString(R.string.Oops))
                .setMessage("Video Upload failed. Please check your connection and try again.")
                .setCancelable(false)
                .setPositiveButton("Okay") { dialog, _ ->
                    dialog.dismiss()
                    val intent = Intent(this@RecipientActivity,
                        SchoolDashboard::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                    finish()
                }
                .show()
        }
    }


    fun showSendConfirmationDialog(isSelectTarget: String, isMessage: String) {
        if (isMessages) {
            showMessagesReview(isMessage)
            return
        }
        // [isMessage] carries the note about a past academic year
        val question = if (isCurrentAcademicYear) getString(R.string.sc_msg_review_question) else isMessage
        if (isQuiz) {
            EventPopups.confirmSend(this, messagesTargetCount().orEmpty(), question, ::sendAfterConfirm)
            return
        }
        if (files != null) {
            FilesPopups.confirmSend(
                this, messagesTargetCount().orEmpty(), selectedNames(), question, ::sendAfterConfirm
            )
            return
        }
        val dialogView = LayoutInflater.from(this).inflate(R.layout.alert_popup, null)
        val alertDialog = AlertDialog.Builder(this).setView(dialogView).create()
        alertDialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        alertDialog.show()

        val okButton = dialogView.findViewById<TextView>(R.id.btnOk)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnCancel)
        val alertMessage = dialogView.findViewById<TextView>(R.id.alertMessage)
        val lblSelectTarget = dialogView.findViewById<TextView>(R.id.lblSelectTarget)

        alertMessage.text = isMessage
        lblSelectTarget.text = isSelectTarget
        lblSelectTarget.visibility = if (isSelectTarget.isEmpty()) View.GONE else View.VISIBLE

        okButton.setOnClickListener {
            alertDialog.dismiss()
            sendAfterConfirm()
        }
        btnCancel.setOnClickListener { alertDialog.dismiss() }
    }

    /** The send that follows "Yes" (the confirmation pop-up, or Yes, send on the Messages review). */
    private fun sendAfterConfirm() {
        when (SELECTED_MENU_ID) {
            M_HOMEWORK, M_ATTACHMENTS, M_SCHOOL_CLASS_EVENTS, M_ASSIGNMENT, M_LSRW -> {
                if (Constant.selectedFiles.size != 1) {
                    isUploadFilesInServer("file")
                } else {
                    when (SELECTED_MENU_ID) {
                        M_HOMEWORK -> isHomeWorkSend()
                        M_SCHOOL_CLASS_EVENTS -> eventsendapi()
                        M_ASSIGNMENT -> isAssignmentSend()
                        M_LSRW -> isLsrwSkillSend()
                    }
                }
            }

            M_COMMUNICATION -> {
                if (Constant.isCommunicationType == 3) {
                    Constant.isTextSendingData?.let { textData ->
                        val json = ApiCallRequest.isSendText(
                            isAcademicYearId,
                            selectedIds,
                            textData.isTitle,
                            textData.isContent,
                            isTargetType!!
                        )
                        appViewModel?.isSendText(isAccessToken!!, json, this)
                    }
                } else {
                    isUploadFilesInServer("audio")
                }
            }

            Constant.M_QUIZ_EXAM -> {
                Constant.showLoading(this)
                quizData = QuizTempHolder.quizBody
                isSaveCreateExamQuizDetails = QuizDataTempHolder.quizDataBody
                submitQuiz()
            }
        }
    }

    fun eventsendapi() {

        // 1️⃣ Show loader first
        runOnUiThread {
            Constant.showLoading(this)
        }

        // 2️⃣ Give UI one frame to render loader
        Handler(Looper.getMainLooper()).postDelayed({

            val eventDetails =
                intent.getSerializableExtra(Constant.event_data) as? EventDetails

            if (eventDetails != null) {

                val jsonObject = ApiCallRequest.isSendEvent(
                    title = eventDetails.txtTitle,
                    content = eventDetails.txtDesc,
                    venue = eventDetails.txtLocation,
                    event_date = eventDetails.txtStartDate,
                    event_time = eventDetails.txtStartTime,
                    target_type = isTargetType,
                    target_code = selectedIds,
                    iframe = isIframe,
                    fileSize = isFileSize,
                    isSelectedCategory = eventDetails.isCategory
                )

                Log.d("EventSend", jsonObject.toString())

                appViewModel!!.sendevent(
                    isAccessToken!!,
                    jsonObject,
                    this
                )

            } else {
                Constant.hideLoading(this)
                Log.e("RecepientEventList", "EventDetails not found in intent")
            }

        }, 100)
    }


    override fun onIdCheck(group: NameAndIds) {
        if (!isGroupSelectedIds.any { it.id == group.id }) {
            isGroupSelectedIds.add(group)
        }
        if (isSelectedType == 3) {
            binding.chAllSelect.isChecked = isGroupSelectedIds.size == isGetGroupListData?.size
        } else {
            binding.chAllSelect.isChecked = isGroupSelectedIds.size == isGetStaffListData?.size
        }
        renderMessagesAudience()
    }

    override fun onIdUnchecked(group: NameAndIds) {
        isGroupSelectedIds.removeAll { it.id == group.id }
        binding.chAllSelect.isChecked = false
        renderMessagesAudience()
    }

    override fun onIdCheck(isStandard: Standard) {
        if (!isStandardSelectedIds.any { it.id == isStandard.id }) {
            isStandardSelectedIds.add(isStandard)
        }
        binding.chAllSelect.isChecked = isStandardSelectedIds.size == isGetStandard?.size
        renderMessagesAudience()
    }

    override fun onIdUnchecked(isStandard: Standard) {
        isStandardSelectedIds.removeAll { it.id == isStandard.id }
        binding.chAllSelect.isChecked = false
        renderMessagesAudience()
    }

    override fun onIdCheck(data: Section) {
        if (!isSectionSelectedIds.any { it.id == data.id }) {
            isSectionSelectedIds.add(data)
        }
        renderMessagesAudience()
        val idString = isSectionSelectedIds.joinToString(",") { it.id.toString() }
        Log.d("idString", idString.toString())
        if (SELECTED_MENU_ID == M_ASSIGNMENT || SELECTED_MENU_ID == M_LSRW || SELECTED_MENU_ID == Constant.M_QUIZ_EXAM) {
            isGetSubjectList(idString)
        }
        binding.chAllSelect.isChecked = isSectionSelectedIds.size == isSection?.size
        if (isSelectedType == 2) {
            if (isSectionSelectedIds.size == 1) {
                binding.btnSpecificStudent.isEnabled = true
                binding.btnSpecificStudent.background =
                    ContextCompat.getDrawable(this, R.drawable.sc_btn_outline_state)
            } else {
                binding.btnSpecificStudent.isEnabled = false
                binding.btnSpecificStudent.background =
                    ContextCompat.getDrawable(this, R.drawable.sc_btn_outline_state)
            }
        }
    }

    override fun onIdUnchecked(data: Section) {
        isSectionSelectedIds.removeAll { it.id == data.id }
        renderMessagesAudience()
        val idString = isSectionSelectedIds.joinToString(",") { it.id.toString() }
        Log.d("idString", idString.toString())
        if (SELECTED_MENU_ID == M_ASSIGNMENT || SELECTED_MENU_ID == M_LSRW || SELECTED_MENU_ID == Constant.M_QUIZ_EXAM) {

            if (idString != "") {
                isGetSubjectList(idString)
            } else {
                binding.rytSubjectDropDown.visibility = View.GONE
                binding.subjectlabel.visibility = View.GONE
                isSubjectId = null

            }
        }
        binding.chAllSelect.isChecked = false
        if (isSelectedType == 2) {
            if (isSectionSelectedIds.size == 1) {
                binding.btnSpecificStudent.isEnabled = true
                binding.btnSpecificStudent.background =
                    ContextCompat.getDrawable(this, R.drawable.sc_btn_outline_state)
            } else {
                binding.btnSpecificStudent.isEnabled = false
                binding.btnSpecificStudent.background =
                    ContextCompat.getDrawable(this, R.drawable.sc_btn_outline_state)
            }
        }
    }

    fun attachmentSendApi() {
        runOnUiThread {
            Constant.showLoading(this)
        }
        Handler(Looper.getMainLooper()).postDelayed({

            val jsonObject = ApiCallRequest.isSendAttachment(
                isAcademicYearId = isAcademicYearId,
                selectedIds = selectedIds,
                title = Constant.isCommonTitle,
                description = Constant.isCommonDescription,
                targetType = isTargetType!!,
                iframe = isIframe,
                fileSize = isFileSize,
            )

            appViewModel!!.sendAttachment(isAccessToken!!, jsonObject, this)

        }, 100)
    }

    fun isAssignmentSend() {

        runOnUiThread {
            Constant.showLoading(this)
        }
        Handler(Looper.getMainLooper()).postDelayed({
            isAssignmentData?.let {

                val jsonObject = ApiCallRequest.isSendAssignment(
                    targetType = isTargetType!!,
                    iframe = isIframe,
                    file_size = isFileSize,
                    isAcademicYearId = isAcademicYearId,
                    selectedIds = selectedIds,
                    title = it.isTitle,
                    description = it.isDescription,
                    assignmentType = it.isAssignmentType,
                    date = it.isDate,
                    time = it.isTime,
                    subjectId = isSubjectId!!,
                )

                appViewModel!!.isSendAssignment(isAccessToken!!, jsonObject, this)

            } ?: run {
                Constant.hideLoading(this)
                Constant.showValidationAlertPopup(
                    getString(R.string.alert),
                    "Assignment details is missing.",
                    this
                )
            }

        }, 100)
    }


    fun isLsrwSkillSend() {

        runOnUiThread {
            Constant.showLoading(this)
        }
        Handler(Looper.getMainLooper()).postDelayed({
            val isLsrwnewTaskSendingData =
                intent.getParcelableExtra<LsrwnewTaskSendingData>(Constant.lsrwskill_data)

            isLsrwnewTaskSendingData?.let {

                val jsonObject = ApiCallRequest.isSendLsrwSkill(
                    targetType = isTargetType!!,
                    iframe = isIframe,
                    thumbnail = "",
                    file_size = isFileSize,
                    selectedIds = selectedIds,
                    title = it.isTitle,
                    description = it.isDescription,
                    isLsrwType = it.isLsrwType,
                    submission_date = it.submission_date,
                    subjectId = isSubjectId!!
                )

                appViewModel!!.islsrwSkillCreate(isAccessToken!!, jsonObject, this)

            } ?: run {
                Constant.hideLoading(this)
                Constant.showValidationAlertPopup(
                    getString(R.string.alert),
                    "Task details is missing.",
                    this
                )
            }

        }, 100)
    }

    fun isHomeWorkSend() {
        runOnUiThread {
            Constant.showLoading(this)
        }
        Handler(Looper.getMainLooper()).postDelayed({
            ProgressDialogHelper.dismiss()

            val sectionDetails =
                intent.getParcelableExtra<SectionDetails>(Constant.section_data)

            sectionDetails?.let {

                val jsonObject = ApiCallRequest.isSendHomeWork(
                    targetType = isTargetType!!,
                    iframe = isIframe,
                    file_size = isFileSize,
                    isAcademicYearId = isAcademicYearId,
                    selectedIds = selectedIds,
                    title = it.title,
                    description = it.description,
                    subjectId = isSubjectId!!,
                )

                appViewModel!!.isSendHomeWork(isAccessToken!!, jsonObject, this)

            } ?: run {
                Constant.hideLoading(this)
                Constant.showValidationAlertPopup(
                    getString(R.string.alert),
                    resources.getString(R.string.Section_details_missing),
                    this
                )
            }

        }, 100)
    }

    fun voiceSendApi() {
        runOnUiThread {
            Constant.showLoading(this)
        }

        Handler(Looper.getMainLooper()).postDelayed({
            val isVoiceData = Constant.isVoiceSendingData
            val jsonObject = ApiCallRequest.isVoiceSend(
                isAcademicYearId = isAcademicYearId,
                isCommunicationType = isVoiceData!!.isCommunicationType,
                selectedDates = isVoiceData.selectedDates,
                isStartTimeText = isVoiceData.isStartTimeText,
                isEndTimeText = isVoiceData.isEndTimeText,
                title = isVoiceData.title,
                isEmergency = isVoiceData.isEmergency,
                isScheduleCall = isVoiceData.isScheduleCall,
                schoolId = selectedIds,
                targetType = isTargetType!!,
                circularType = isCircularType!!,
                fileName = isVoiceData.isFileName,
                allow10pmCall = isVoiceData.isAllowAfter10Pm
            )
            appViewModel!!.isVoiceSend(isAccessToken!!, jsonObject, this)
            Log.d("VoiceDataFinal", isVoiceData.toString())

        }, 100)

    }


    // QUIZ
    fun submitQuiz() {
        runOnUiThread {
            Constant.showLoading(this)
        }
        Handler(Looper.getMainLooper()).postDelayed({

            pendingBody = quizData!!
            uploadedFiles.clear()

            val filesToUpload = collectLocalFiles(quizData!!)

            totalFilesToUpload = filesToUpload.size
            currentIndex = 0
            ProgressDialogHelper.updateProgress(0)

            if (filesToUpload.isEmpty()) {
                ProgressDialogHelper.updateProgress(100)
                callApi(quizData!!)
            } else {
                pendingFiles = filesToUpload
                uploadNextFile()
            }
        }, 100)
    }

    private fun updateProgress() {
        if (totalFilesToUpload == 0) return

        val percent =
            ((currentIndex.toFloat() / totalFilesToUpload) * 100).toInt()

        ProgressDialogHelper.updateProgress(percent.coerceAtMost(100))
    }

    private fun uploadNextFile() {
        if (currentIndex >= pendingFiles.size) {
            replaceUrlsInBody(pendingBody)
            ProgressDialogHelper.updateProgress(100)
            callApi(pendingBody)
            return
        }

        val file = pendingFiles[currentIndex]

        if (file.type == "VIDEO") {
            uploadVideo(file)
        } else {
            uploadToAws(file)
        }
    }


    private fun uploadVideo(file: FilePath) {
        currentVideoPath = file.url

        VimeoVideoUpload.uploadVideo(
            this,
            Constant.quiz,
            Constant.quiz,
            file.url,
            this
        )
    }

    private fun replaceUrlsInBody(body: QuizRequestBody) {
        body.questions.forEach { q ->
            // Question attachments
            q.file_path = q.file_path.map { file ->
                if (file.url.startsWith("http")) {
                    file
                } else {
                    val name = File(file.url).name
                    val uploaded = uploadedFiles.find { it.originalFileName == name }

                    if (uploaded != null) {
                        FilePath(uploaded.isFileUrl, uploaded.isFileType)
                    } else {
                        file
                    }
                }
            }.toMutableList()

            // Option images
            q.a_image = mapOptionImage(q.a_image)
            q.b_image = mapOptionImage(q.b_image)
            q.c_image = mapOptionImage(q.c_image)
            q.d_image = mapOptionImage(q.d_image)
        }
    }

    private fun mapOptionImage(path: String?): String? {
        if (path.isNullOrEmpty() || path.startsWith("http")) return path

        val name = File(path).name
        return uploadedFiles.find { it.originalFileName == name }?.isFileUrl ?: path
    }

    private fun callApi(body: QuizRequestBody) {
        runOnUiThread {
            Constant.showLoading(this)
        }
        Handler(Looper.getMainLooper()).postDelayed({
            ProgressDialogHelper.dismiss()

            var isQuestionId = 0
            val quizRequest: QuizRequestBody = quizData!!
            val mainJson = JsonObject()

            mainJson.addProperty("ok_flag", false)
            mainJson.addProperty("max_mark", quizRequest.max_mark)
            mainJson.addProperty("open_to_student", quizRequest.open_to_student)
            mainJson.addProperty("target_type", isTargetType)
            mainJson.addProperty("level", selectedLevelValue)
            mainJson.addProperty("subject_id", isSubjectId!!.toString())
            mainJson.addProperty("class_id", isStandardId)

            val jsonArray = JsonArray()
            selectedIds.forEach { id ->
                jsonArray.add(id)
            }
            mainJson.add("target_code", jsonArray)

            val updateQBankArray = JsonArray()
            quizRequest.update_question_bank.forEach { item ->
                val obj = JsonObject()
                obj.addProperty("ques_no", item.ques_no)
                obj.addProperty("subject_id", item.subject_id)
                obj.addProperty("chapter", item.chapter)
                obj.addProperty("question", item.question)
                obj.addProperty("a_option", item.a_option)
                obj.addProperty("b_option", item.b_option)
                obj.addProperty("c_option", item.c_option)
                obj.addProperty("d_option", item.d_option)
                obj.addProperty("a_image", item.a_image)
                obj.addProperty("b_image", item.b_image)
                obj.addProperty("c_image", item.c_image)
                obj.addProperty("d_image", item.d_image)
                obj.addProperty("answer", item.answer)
                obj.addProperty("mark", item.mark)
                updateQBankArray.add(obj)
            }
            mainJson.add("update_question_bank", updateQBankArray)

            val questionsArray = JsonArray()
            quizRequest.questions.forEach { q ->
                val qObj = JsonObject()
                isQuestionId++

                qObj.addProperty("ques_no", isQuestionId.toString())
                qObj.addProperty("chapter", q.chapter)
                qObj.addProperty("question", q.question)
                qObj.addProperty("a_option", q.a_option)
                qObj.addProperty("b_option", q.b_option)
                qObj.addProperty("c_option", q.c_option)
                qObj.addProperty("d_option", q.d_option)
                qObj.addProperty("answer", q.answer)
                qObj.addProperty("mark", q.mark)
                qObj.addProperty("iframe", q.iframe)
                qObj.addProperty("file_size", q.file_size)
                qObj.addProperty("thumbnail", q.thumbnail)
                qObj.addProperty("a_image", q.a_image ?: "")
                qObj.addProperty("b_image", q.b_image ?: "")
                qObj.addProperty("c_image", q.c_image ?: "")
                qObj.addProperty("d_image", q.d_image ?: "")

                val fileArray = JsonArray()
                q.file_path.forEach { file ->
                    val fileObj = JsonObject()
                    fileObj.addProperty("url", file.url)
                    fileObj.addProperty("type", file.type)
                    fileArray.add(fileObj)
                }
                qObj.add("q_file_path", fileArray)

                questionsArray.add(qObj)
            }

            mainJson.add("questions", questionsArray)

            mainJson.addProperty("title", isSaveCreateExamQuizDetails!!.title)
            mainJson.addProperty("description", isSaveCreateExamQuizDetails!!.description)
            mainJson.addProperty(
                "no_of_question",
                isSaveCreateExamQuizDetails!!.no_of_question.toInt()
            )
            mainJson.addProperty("level_flag", isSaveCreateExamQuizDetails!!.level_flag)

            Log.d("FINAL_JSON", mainJson.toString())

            appViewModel!!.isCreateQuiz(isAccessToken!!, mainJson, this)

        }, 100)
    }


    private fun collectLocalFiles(body: QuizRequestBody): List<FilePath> {
        val list = mutableListOf<FilePath>()

        body.questions.forEach { q ->
            // Question attachments
            q.file_path.forEach { file ->
                if (!isAlreadyUploaded(file.url)) {
                    list.add(file)
                }
            }
            // Option images
            addIfLocalFilePath(q.a_image, list)
            addIfLocalFilePath(q.b_image, list)
            addIfLocalFilePath(q.c_image, list)
            addIfLocalFilePath(q.d_image, list)
        }

        return list
    }

    private fun isAlreadyUploaded(path: String?): Boolean {
        return path.isNullOrEmpty() || path.startsWith("http")
    }

    private fun addIfLocalFilePath(
        path: String?,
        list: MutableList<FilePath>
    ) {
        if (!isAlreadyUploaded(path)) {
            list.add(FilePath(path!!, "IMAGE"))
        }
    }

    private fun uploadToAws(file: FilePath) {

        val fileName = File(file.url).name

        isAwsUploadingPreSigned?.getPreSignedUrl(
            file.url,
            isStaffDetails!!.school_id,
            Constant.quiz,
            this,
            SharedPreference.getCountryId(this)!!,
            false,
            object : UploadCallback {

                override fun onUploadSuccess(response: String?, isFileUploaded: String?) {

                    uploadedFiles.add(
                        AwsUploadedFiles(
                            isFileUrl = isFileUploaded!!,
                            isFileType = file.type,
                            originalFileName = fileName
                        )
                    )

                    currentIndex++
                    updateProgress()
                    uploadNextFile()
                }

                override fun onUploadError(error: String?) {
                    runOnUiThread {
                        ProgressDialogHelper.dismiss()
                        AlertDialog.Builder(this@RecipientActivity)
                            .setTitle(getString(R.string.Oops))
                            .setMessage("Files Upload failed in server. Please check your internet connection and try again.")
                            .setCancelable(false)
                            .setPositiveButton("Okay") { dialog, _ ->
                                dialog.dismiss()
                                val intent = Intent(this@RecipientActivity,
                                    SchoolDashboard::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                                startActivity(intent)
                                finish()
                            }
                            .show()
                    }
                }
            }
        )
    }
}
