package com.vs.schoolmessenger.School.StudentReport

import android.Manifest
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.inputmethod.InputMethodManager
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.JsonObject
import com.vs.schoolmessenger.AWS.AwsUploadingPreSigned
import com.vs.schoolmessenger.AWS.UploadCallback
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.Section
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.Standard
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.School.StudentReport.StudentFeeDetails.StudentFeeDetails
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.StudentOneViewReport
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewOptionalParams
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.Constant.isAcademicYearList
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.StudentReportBinding
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StudentReport : BaseActivity<StudentReportBinding>(), View.OnClickListener,
    StudentReportClickListener {

    private var appViewModel: App? = null
    private var isAccessToken: String? = null
    private var isStaffDetails: StaffDetails? = null
    private lateinit var studentreportadapter: StudentReportAdapter

    // Filters. Year and standards come from the APIs; the first ones are used to start with.
    private var isAcademicYearId = -1
    private var filterByClass = false                  // false = All students, true = Class & Section
    private var standards: List<Standard> = emptyList()
    private var selectedStandard: Standard? = null
    private var selectedSection: Section? = null       // null = all sections of the standard
    private var selectedGender = GenderType.ALL
    private var selectedSort: SortType? = null

    private var originalStudentList: List<StudentReportData> = emptyList()

    var isAwsUploadingPreSigned: AwsUploadingPreSigned? = null

    private var selectedStudentForProfileUpdate: StudentReportData? = null
    private var pendingProfileImageUri: Uri? = null
    private var singleImageLauncher: ActivityResultLauncher<PickVisualMediaRequest>? = null
    private var cameraImageFilePath: String? = null
    private val CAMERA_PERMISSION_REQUEST_CODE = 200
    private val CAMERA_IMAGE_REQUEST = 1004
    private var cameraPermissionDeniedCount = 0

    override fun getViewBinding(): StudentReportBinding {
        return StudentReportBinding.inflate(layoutInflater)
    }

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)
        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        isAwsUploadingPreSigned = AwsUploadingPreSigned()
        isStaffDetails = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffDetails!!.access_token

        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.text = isStaffDetails!!.school_name
        binding.toolbarLayout.lblSchoolName.visibility = View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener(this)
        binding.toolbarLayout.imgSearchToolBar.setOnClickListener {
            if (binding.rytSearchBar.isVisible) closeSearch() else openSearch()
        }
        binding.imgDelete.setOnClickListener(this)
        binding.btnFilter.setOnClickListener(this)
        binding.btnAcademicYear.setOnClickListener(this)
        binding.btnStandard.setOnClickListener(this)
        binding.btnSection.setOnClickListener(this)
        binding.btnGender.setOnClickListener(this)
        sortChips().forEach { (chip, sort) ->
            // Tap a chip to sort by it, tap it again to go back to the order of the API
            chip.setOnClickListener {
                selectedSort = if (selectedSort == sort) null else sort
                styleSortChips()
                render()
            }
        }

        studentreportadapter = StudentReportAdapter(emptyList(), this, false)
        binding.rcyStudentReport.layoutManager = LinearLayoutManager(this)
        binding.rcyStudentReport.adapter = studentreportadapter

        observeResponses()

        binding.txtSearchMenu.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // nothing to search in while a list is loading or could not be loaded
                if (originalStudentList.isNotEmpty()) render()
            }
        })

        // Academic years: get-academic-year-list, current year first
        val firstYear = isAcademicYearList?.firstOrNull()
        if (firstYear == null) {
            showFilterLabels()
            showNoList(getString(R.string.no_data_found))
        } else {
            isAcademicYearId = firstYear.id
            showFilterLabels()
            isGetStandardSection()
        }

        singleImageLauncher = registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                onProfileImageSelected(uri)
            }
        }
    }

    private fun observeResponses() {
        appViewModel!!.isStudentReportList?.observe(this) { response ->
            Constant.hideLoading(this@StudentReport)
            if (response == null) {
                showNoList(getString(R.string.Something_went_wrong_Please_try_again))
                return@observe
            }
            if (response.status) loadStudentReport(response.data) else showNoList(response.message)

            val mobileNumber = SharedPreference.getMobileNumber(this)
            val jsonObject = JsonObject().apply {
                addProperty(APIKeyNames.mobile_number, mobileNumber)
                addProperty(APIKeyNames.activity, Constant.add_points_view_student_report)
                addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
                addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
            }
            appViewModel?.isAddRewardPoints("", jsonObject, this)
        }

        appViewModel!!.isStandardSectionList?.observe(this) { response ->
            Constant.hideLoading(this@StudentReport)
            standards = response?.data.orEmpty()
            selectedStandard = standards.firstOrNull()
            selectedSection = null
            showFilterLabels()
            when {
                standards.isNotEmpty() -> isGetStudentReport()
                response != null -> showNoList(response.message)
                else -> showNoList(getString(R.string.something_went_wrong_please_try_again_later))
            }
        }

        appViewModel!!.isupdateporiflestudent?.observe(this) { response ->
            Constant.hideLoading(this@StudentReport)
            Toast.makeText(
                this,
                response?.message ?: getString(R.string.Something_went_wrong_Please_try_again),
                Toast.LENGTH_SHORT
            ).show()
            if (response != null && response.status) isGetStudentReport()
            pendingProfileImageUri = null
            selectedStudentForProfileUpdate = null
        }
    }

    // ---------------------------------------------------------------- loading

    private fun isGetStandardSection() {
        Constant.showLoading(this@StudentReport)
        appViewModel!!.isGetStandardSection(isAccessToken!!, isAcademicYearId, this)
    }

    /**
     * get-student-report: academic_year_id from the year box; class_id and section_id from
     * get-standard-section, sent only for the Class & Section filter (section "All" = class_id only).
     */
    private fun isGetStudentReport() {
        closeSearch()
        originalStudentList = emptyList()
        showList()
        studentreportadapter.showLoading()

        val standard = selectedStandard
        val section = selectedSection
        when {
            !filterByClass || standard == null -> appViewModel!!.getStudentReportDetails(
                isAccessToken!!, isAcademicYearId, activity = this
            )

            section == null -> appViewModel!!.getStudentReportDetails(
                isAccessToken!!, isAcademicYearId, class_id = standard.id, activity = this
            )

            else -> appViewModel!!.getStudentReportDetails(
                isAccessToken!!, isAcademicYearId, class_id = standard.id, section_id = section.id, activity = this
            )
        }
    }

    private fun loadStudentReport(students: List<StudentReportData>?) {
        originalStudentList = students.orEmpty()
        if (originalStudentList.isEmpty()) {
            showNoList(getString(R.string.no_student_found))
            return
        }
        binding.tabLayout.visibility = View.VISIBLE
        binding.toolbarLayout.imgSearchToolBar.visibility = View.VISIBLE
        render()
    }

    // ---------------------------------------------------------------- list

    /** Gender → search → sort, always from the full list of the API. */
    private fun render() {
        val words = binding.txtSearchMenu.text.toString().trim().lowercase()
            .split("\\s+".toRegex()).filter { it.isNotEmpty() }
        val students = originalStudentList
            .filter { matchesGender(it) }
            .filter { student -> words.isEmpty() || matchesSearch(student, words) }
            .let { sorted(it) }

        if (students.isEmpty()) {
            showMessage(getString(R.string.no_student_found))
        } else {
            showList()
            studentreportadapter.updateData(students)
            binding.rcyStudentReport.scrollToPosition(0)
        }
    }

    private fun matchesGender(student: StudentReportData): Boolean = when (selectedGender) {
        GenderType.ALL -> true
        GenderType.MALE -> student.gender.equals("Male", true)
        GenderType.FEMALE -> student.gender.equals("Female", true)
        GenderType.OTHERS -> student.gender.equals("Others", true)
    }

    private fun matchesSearch(student: StudentReportData, words: List<String>): Boolean {
        val fields = listOf<String?>(
            student.name, student.gender, student.class_teacher, student.roll_no, student.admission_no,
            student.class_name, student.section_name, student.dob, student.father_name,
            student.email, student.primary_mobile
        ).map { it.orEmpty().lowercase() }
        return words.all { word -> fields.any { it.contains(word) } }
    }

    private fun sorted(list: List<StudentReportData>): List<StudentReportData> = when (selectedSort) {
        null -> list
        SortType.ROLL_ASC -> list.sortedWith(compareBy(Constant.naturalComparator) { it.roll_no })
        SortType.ROLL_DESC -> list.sortedWith(compareByDescending(Constant.naturalComparator) { it.roll_no })
        SortType.NO_ASC -> list.sortedWith(compareBy(Constant.naturalComparator) { it.admission_no })
        SortType.NO_DESC -> list.sortedWith(compareByDescending(Constant.naturalComparator) { it.admission_no })
        SortType.NAME_ASC -> list.sortedBy { it.name?.lowercase() }
        SortType.NAME_DESC -> list.sortedByDescending { it.name?.lowercase() }
    }

    private fun showList() {
        binding.rcyStudentReport.visibility = View.VISIBLE
        binding.lytNoDataFound.visibility = View.GONE
    }

    private fun showMessage(message: String?) {
        binding.rcyStudentReport.visibility = View.GONE
        binding.lytNoDataFound.visibility = View.VISIBLE
        binding.noDataFound.text = message
    }

    /** No students to filter, sort or search: only the filter boxes and the message stay. */
    private fun showNoList(message: String?) {
        originalStudentList = emptyList()
        closeSearch()
        binding.tabLayout.visibility = View.GONE
        binding.toolbarLayout.imgSearchToolBar.visibility = View.GONE
        showMessage(message)
    }

    // ---------------------------------------------------------------- filters

    private fun showFilterLabels() {
        binding.lblFilter.setText(if (filterByClass) R.string.class_and_section else R.string.all_student)
        binding.lblAcademicYear.text = isAcademicYearList?.firstOrNull { it.id == isAcademicYearId }?.year.orEmpty()
        binding.lblStandard.text = selectedStandard?.name.orEmpty()
        binding.lblSection.text = selectedSection?.name ?: getString(R.string.all)
        binding.lblGenderFilter.text = genderLabels()[selectedGender.ordinal]
        binding.lytStandardSection.visibility =
            if (filterByClass && standards.isNotEmpty()) View.VISIBLE else View.GONE
        styleSortChips()
    }

    // Same order as GenderType
    private fun genderLabels(): List<String> = listOf(
        getString(R.string.all), getString(R.string.male), getString(R.string.female), getString(R.string.lblOthers)
    )

    private fun pickFilter() {
        val options = listOf(getString(R.string.all_student), getString(R.string.class_and_section))
        ScDropdown.show(binding.btnFilter, options, if (filterByClass) 1 else 0) { position ->
            if (filterByClass == (position == 1)) return@show
            filterByClass = position == 1
            selectedGender = GenderType.ALL
            isGetStandardSection()
        }
    }

    private fun pickAcademicYear() {
        val years = isAcademicYearList.orEmpty()
        val chosen = years.indexOfFirst { it.id == isAcademicYearId }
        ScDropdown.show(binding.btnAcademicYear, years.map { it.year }, chosen) { position ->
            if (position == chosen) return@show
            isAcademicYearId = years[position].id
            filterByClass = false
            selectedGender = GenderType.ALL
            isGetStandardSection()
        }
    }

    private fun pickStandard() {
        ScDropdown.show(
            binding.btnStandard, standards.map { it.name.orEmpty() }, standards.indexOf(selectedStandard)
        ) { position ->
            if (standards[position] == selectedStandard) return@show
            selectedStandard = standards[position]
            selectedSection = null
            selectedGender = GenderType.ALL
            showFilterLabels()
            isGetStudentReport()
        }
    }

    private fun pickSection() {
        val sections = selectedStandard?.sections.orEmpty()
        val options = listOf(getString(R.string.all)) + sections.map { it.name }
        ScDropdown.show(binding.btnSection, options, sections.indexOf(selectedSection) + 1) { position ->
            val picked = sections.getOrNull(position - 1)
            if (picked == selectedSection) return@show
            selectedSection = picked
            selectedGender = GenderType.ALL
            showFilterLabels()
            isGetStudentReport()
        }
    }

    private fun pickGender() {
        ScDropdown.show(binding.btnGender, genderLabels(), selectedGender.ordinal) { position ->
            selectedGender = GenderType.entries[position]
            showFilterLabels()
            render()
        }
    }

    // ---------------------------------------------------------------- sort chips

    private fun sortChips(): List<Pair<TextView, SortType>> = listOf(
        binding.tapNameAsc to SortType.NAME_ASC,
        binding.tapNameDsc to SortType.NAME_DESC,
        binding.tapRollAsc to SortType.ROLL_ASC,
        binding.tapRollDsc to SortType.ROLL_DESC,
        binding.tapNoAsc to SortType.NO_ASC,
        binding.tapNoDsc to SortType.NO_DESC
    )

    private fun styleSortChips() {
        val size = resources.getDimensionPixelSize(R.dimen.fourteen)
        sortChips().forEach { (chip, sort) ->
            val on = sort == selectedSort
            val color = ContextCompat.getColor(this, if (on) R.color.white else R.color.sc_ink)
            chip.setBackgroundResource(if (on) R.drawable.bg_sr_chip_on else R.drawable.bg_sr_chip)
            chip.setTextColor(color)
            chip.isSelected = on
            val arrow = when (sort) {
                SortType.ROLL_ASC, SortType.NO_ASC -> R.drawable.ic_sr_arrow_down
                SortType.ROLL_DESC, SortType.NO_DESC -> R.drawable.ic_sr_arrow_up
                else -> return@forEach
            }
            val icon = ContextCompat.getDrawable(this, arrow)?.mutate()?.apply {
                setBounds(0, 0, size, size)
                setTint(color)
            }
            chip.compoundDrawablePadding = resources.getDimensionPixelSize(R.dimen.four)
            chip.setCompoundDrawablesRelative(null, null, icon, null)
        }
    }

    // ---------------------------------------------------------------- search

    private fun openSearch() {
        binding.rytSearchBar.visibility = View.VISIBLE
        binding.txtSearchMenu.requestFocus()
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(binding.txtSearchMenu, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeSearch() {
        binding.rytSearchBar.visibility = View.GONE
        binding.txtSearchMenu.text.clear()
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.txtSearchMenu.windowToken, 0)
    }

    // ---------------------------------------------------------------- student card

    override fun onCamerClick(data: StudentReportData) {
        selectedStudentForProfileUpdate = data
        showBottomDialog()
    }

    // "Fee Report" button
    override fun onClickStudentFee(data: StudentReportData) {
        val intent = Intent(this, StudentFeeDetails::class.java)
        intent.putExtra("student_id", data.id)
        intent.putExtra("acadamic_year_id", isAcademicYearId)
        intent.putExtra("student_name", data.name)
        intent.putExtra("student_class", data.class_name)
        intent.putExtra("student_section", data.section_name)
        startActivity(intent)
    }

    override fun onClickStudentOneViewReport(data: StudentReportData) {
        val intent = Intent(this, StudentOneViewReport::class.java)
        intent.putExtra(StudentOneViewReport.EXTRA_STUDENT_ID, data.id)
        intent.putExtra(StudentOneViewReport.EXTRA_ACADEMIC_YEAR_ID, isAcademicYearId)
        intent.putExtra(StudentOneViewReport.EXTRA_STUDENT_NAME, data.name)
        intent.putExtra(
            StudentOneViewReport.EXTRA_CLASS_SECTION,
            listOf(data.class_name, data.section_name)
                .filter { !it.isNullOrBlank() }
                .joinToString(" – ")
        )
        // is_older_details / fee_category_id from get-student-report (this student, this year),
        // sent as received by the One View APIs that take them.
        OneViewOptionalParams(
            isOlderDetails = data.is_older_details?.trim()?.takeIf { it.isNotEmpty() },
            feeCategoryId = data.fee_category_id?.trim()?.takeIf { it.isNotEmpty() }
        ).putInto(intent)
        startActivity(intent)
    }

    private fun showBottomDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.filepick_bottom_sheet)

        val rlaGallery = dialog.findViewById<RelativeLayout>(R.id.rlaGallery)
        val rlaCamera = dialog.findViewById<RelativeLayout>(R.id.rlaCamera)
        val rlaDocument = dialog.findViewById<RelativeLayout>(R.id.rlaVideo)
        val rlaVoice = dialog.findViewById<RelativeLayout>(R.id.rlaVoice)
        val rlaVideoPick = dialog.findViewById<RelativeLayout>(R.id.rlaVideoPick)

        rlaDocument.visibility = View.GONE
        rlaVoice.visibility = View.GONE
        rlaVideoPick.visibility = View.GONE

        rlaGallery.setOnClickListener {
            singleImageLauncher?.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            dialog.dismiss()
        }

        rlaCamera.setOnClickListener {
            checkCameraPermissionAndOpenCamera()
            dialog.dismiss()
        }

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.BOTTOM)
            setWindowAnimations(R.style.PopupAnimation)
        }
        dialog.show()
    }

    private fun checkCameraPermissionAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            openCameraIntent()
        } else {
            if (cameraPermissionDeniedCount >= 2 &&
                !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)
            ) {
                showCameraPermissionSettingsDialog()
            } else {
                requestPermissions(arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_REQUEST_CODE)
            }
        }
    }

    private fun showCameraPermissionSettingsDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.permission_required))
            .setMessage(getString(R.string.camera_permission_is_permanently_denied_please_enable_it_from_app_settings))
            .setCancelable(false)
            .setPositiveButton(getString(R.string.go_to_settings)) { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
            .setNegativeButton(getString(R.string.Cancel)) { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun openCameraIntent() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        val photoFile = try {
            createImageFile()
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }

        if (photoFile == null) {
            Toast.makeText(this, getString(R.string.could_not_create_file_for_photo), Toast.LENGTH_SHORT).show()
            return
        }

        val photoURI = FileProvider.getUriForFile(this, "${packageName}.fileprovider", photoFile)
        cameraImageFilePath = photoFile.absolutePath

        intent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        try {
            startActivityForResult(intent, CAMERA_IMAGE_REQUEST)
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.camera_not_available_on_this_device), Toast.LENGTH_SHORT).show()
            Log.e("CameraError", "Camera launch failed", e)
        }
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat(Constant.yyyyMMdd_HHmmss, Locale.getDefault()).format(Date())
        val storageDir: File = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: cacheDir
        return File.createTempFile("${Constant.IMG_}${timeStamp}_", Constant.jpg, storageDir)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return

        if (requestCode == CAMERA_IMAGE_REQUEST) {
            cameraImageFilePath?.let { filePath ->
                var file = File(filePath)
                if (file.exists()) {
                    if (!file.name.endsWith(".jpg", true)) {
                        val newFile = File(file.parent, file.nameWithoutExtension + ".jpg")
                        if (file.renameTo(newFile)) {
                            cameraImageFilePath = newFile.absolutePath
                            file = newFile
                        }
                    }
                    onProfileImageSelected(Uri.fromFile(file))
                } else {
                    Toast.makeText(this, getString(R.string.camera_image_file_not_found), Toast.LENGTH_SHORT).show()
                }
            } ?: Toast.makeText(this, getString(R.string.camera_image_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun onProfileImageSelected(uri: Uri) {
        pendingProfileImageUri = uri
        showUpdateProfileConfirmationDialog()
    }

    private fun showUpdateProfileConfirmationDialog() {
        PtmPopups.confirm(
            this, getString(R.string.sc_sr_update_photo), getString(R.string.sc_sr_update_photo_ask)
        ) { uploadProfileImageAndUpdate() }
    }

    private fun uploadProfileImageAndUpdate() {
        val student = selectedStudentForProfileUpdate
        val uri = pendingProfileImageUri
        if (student == null || uri == null) return

        Constant.showLoading(this)

        val outputDir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CompressedOutput")
        outputDir.mkdirs()

        val fileItem = FileItem(uri.toString(), FileType.IMAGE)
        val isCountryId = SharedPreference.getCountryId(this)

        Constant.compressImageFilesOnly(
            context = this,
            files = listOf(fileItem),
            outputDir = outputDir.absolutePath,
            format = Bitmap.CompressFormat.JPEG,
            quality = 80,
            maxWidth = 1280,
            maxHeight = 1280,
            onEachProcessed = { _, outputPath, success ->
                if (success && outputPath != null) {
                    isAwsUploadingPreSigned?.getPreSignedUrl(
                        outputPath,
                        isStaffDetails?.school_id.toString(),
                        "profile_photo",
                        this,
                        isCountryId!!,
                        true,
                        object : UploadCallback {
                            override fun onUploadSuccess(response: String?, isFileUploaded: String?) {
                                File(outputPath).delete()
                                if (!isFileUploaded.isNullOrEmpty()) {
                                    callUpdateProfileApi(student.id.toString(), isFileUploaded)
                                } else {
                                    Constant.hideLoading(this@StudentReport)
                                    Toast.makeText(
                                        this@StudentReport,
                                        getString(R.string.Something_went_wrong_Please_try_again),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }

                            override fun onUploadError(error: String?) {
                                File(outputPath).delete()
                                Constant.hideLoading(this@StudentReport)
                                Toast.makeText(
                                    this@StudentReport,
                                    error ?: getString(R.string.Something_went_wrong_Please_try_again),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                } else {
                    Constant.hideLoading(this@StudentReport)
                    Toast.makeText(
                        this@StudentReport,
                        getString(R.string.Something_went_wrong_Please_try_again),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onComplete = { }
        )
    }

    private fun callUpdateProfileApi(studentId: String, filePath: String) {
        val jsonObject = JsonObject().apply {
            addProperty("file_path", filePath)
            addProperty("student_id", studentId)
        }
        appViewModel?.isupdateporiflestudent(isAccessToken!!, jsonObject, this)
    }


    override fun onClick(p0: View?) {
        when (p0?.id) {
            R.id.imgBack -> onBackPressed()
            R.id.imgDelete -> closeSearch()
            R.id.btnFilter -> pickFilter()
            R.id.btnAcademicYear -> pickAcademicYear()
            R.id.btnStandard -> pickStandard()
            R.id.btnSection -> pickSection()
            R.id.btnGender -> pickGender()
        }
    }

    override fun onMailClick(data: StudentReportData) {
        Constant.redirectToMail(this, data.email, "", "")
    }

    override fun onPhoneClick(data: StudentReportData) {
        Constant.redirectToDialPad(this, data.primary_mobile)
    }

    override fun onMessageClick(data: StudentReportData) {
        Constant.redirectToMessageOnly(this, data.primary_mobile)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCameraIntent()
            } else {
                cameraPermissionDeniedCount++
                Toast.makeText(
                    this,
                    getString(R.string.camera_permission_is_required),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
