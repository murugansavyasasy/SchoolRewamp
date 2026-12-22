package com.vs.schoolmessenger.School.NoticeBoard

import com.vs.schoolmessenger.Utils.AppColors

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.AWS.AwsUploadingPreSigned
import com.vs.schoolmessenger.AWS.UploadCallback
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.UserDetails
import com.vs.schoolmessenger.CommonScreens.ImagePickingAdapter
import com.vs.schoolmessenger.CommonScreens.OnImageClickListener
import com.vs.schoolmessenger.CommonScreens.SchoolList.SchoolList
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Repository.RestClient
import com.vs.schoolmessenger.School.Homework.HomeWorkCreate
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeBoardDetails
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeStaffData
import com.vs.schoolmessenger.Utils.AwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.Constant.M_ASSIGNMENT
import com.vs.schoolmessenger.Utils.Constant.M_ATTACHMENTS
import com.vs.schoolmessenger.Utils.Constant.M_HOMEWORK
import com.vs.schoolmessenger.Utils.Constant.M_NOTICEBOARD
import com.vs.schoolmessenger.Utils.Constant.M_SCHOOL_CLASS_EVENTS
import com.vs.schoolmessenger.Utils.Constant.SELECTED_MENU_ID
import com.vs.schoolmessenger.Utils.Constant.isAwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant.isCommunicationType
import com.vs.schoolmessenger.Utils.Constant.selectedFiles
import com.vs.schoolmessenger.Utils.DateFormatterUtil
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.OnDateSelectedListener
import com.vs.schoolmessenger.Utils.ProgressDialogHelper
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.CreateNoticeBoardBinding
import com.vs.schoolmessenger.util.VimeoVideoUpload
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard

class CreateNoticeBoard : BaseActivity<CreateNoticeBoardBinding>(), OnImageClickListener,
    OnDateSelectedListener, View.OnClickListener,
    VimeoVideoUpload.UploadCompletionListener {

    override fun getViewBinding(): CreateNoticeBoardBinding {
        return CreateNoticeBoardBinding.inflate(layoutInflater)
    }

    private var noticeboardData: NoticeStaffData? = null
    private var cameraPermissionDeniedCount = 0

    companion object {
        private const val PICK_DOCUMENT_REQUEST = 1003
        private const val MAX_FILES = 10
        // Voice picker / recorder (same flow as HomeWorkCreate)
        private const val PICK_AUDIO_REQUEST = 1005
        private const val RECORD_AUDIO_PERMISSION_REQUEST_CODE = 201
        private const val MAX_AUDIO_DURATION_MS = 180_000   // picked audio: 3 minutes max
    }

    // Voice recorder state
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFilePath: String? = null
    private var isRecording = false
    private var audioPermissionDeniedCount = 0

    private var pickImagesLauncher: ActivityResultLauncher<PickVisualMediaRequest>? = null
    private var pickVideoLauncher: ActivityResultLauncher<PickVisualMediaRequest>? = null

    private var cameraImageFilePath: String? = null
    private val CAMERA_PERMISSION_REQUEST_CODE = 200
    private var mAdapter: NoticeAttachmentAdapter? = null
    private var appViewModel: App? = null
    private var isAccessToken: String? = null
    private var isStaffDetails: StaffDetails? = null
    private var selectedDateField: Int = 0
    private var txtStartDate: String? = null
    private var txtEndDate: String? = null
    lateinit var noticeboardadapter: SchoolNoticeBoardAdapter
    private var userDetails: UserDetails? = null
    val isVideoSelectedArrayList = mutableListOf<FileItem>()
    var isAwsUploadingPreSigned: AwsUploadingPreSigned? = null
    var isTotalSelectedItem = 0
    private val CAMERA_IMAGE_REQUEST = 1001


    override fun setupViews() {
        super.setupViews()
        keepContentAboveKeyboard() // keyboard: content stays above it (edge-to-edge)
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        // Module 5 redesign: light header + step 1 of 2 (Notice / Schools)
        applyScLightHeader(binding.statusBarBackground)
        NoticeBoardUi.showStep(binding.layoutNoticeSteps, 1)
        Constant.Remaining = MAX_FILES

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        userDetails = SharedPreference.getUserDetails(this)
        isAwsUploadingPreSigned = AwsUploadingPreSigned()
        binding.toolbarLayout.imgBack.setOnClickListener(this)
        binding.toolbarLayout.imgSearchToolBar.setOnClickListener(this)
        binding.btnNext.setOnClickListener(this)
        binding.rytHistory.setOnClickListener(this)
        binding.rytStartDate.setOnClickListener(this)
        binding.rytStart.setOnClickListener(this)
        binding.rytEndDate.setOnClickListener(this)
        binding.txtStartDate.setOnClickListener(this)
        binding.txtEndDate.setOnClickListener(this)
        binding.lnrStartCalendar.setOnClickListener(this)
        binding.lnrEndCalendar.setOnClickListener(this)
        isStaffDetails = SharedPreference.getStaffDetails(this)
        // Dates are set (today → +30 days, as before) and shown by initializeDefaultDates() below
        binding.btnNext.text = getString(R.string.sc_nb_next)


        isStaffDetails = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffDetails!!.access_token
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.visibility = View.VISIBLE
        binding.toolbarLayout.lblSchoolName.text = isStaffDetails!!.school_name

        saveDrawableToCache(R.drawable.attachment_with_bg)?.let {
            selectedFiles.add(
                FileItem(
                    it, FileType.IMAGE
                )
            )
        }

        pickImagesLauncher =
            registerForActivityResult(
                ActivityResultContracts.PickMultipleVisualMedia(Constant.isFilesAllow)
            ) { uris ->

                if (uris.isEmpty()) return@registerForActivityResult

                if (uris.size > Constant.isFilesAllow) {
                    Toast.makeText(this, "Maximum 10 images allowed", Toast.LENGTH_SHORT).show()
                }

                val limitedUris = uris.take(Constant.isFilesAllow)

                handleSelectedImages(limitedUris, Constant.IMAGE)
            }

        pickVideoLauncher =
            registerForActivityResult(
                ActivityResultContracts.PickMultipleVisualMedia(Constant.isVideoAllow)
            ) { uris ->

                if (uris.isEmpty()) return@registerForActivityResult

                if (uris.size > Constant.isVideoAllow) {
                    Toast.makeText(this, "Only 2 videos allowed", Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }

                handleSelectedImages(uris, Constant.VIDEO)
            }

        setupAttachments()
        setupLivePreview()

        appViewModel!!.isEditNoticeBoard?.observe(this) { response ->
            Constant.hideLoading(this@CreateNoticeBoard)
            if (response != null) {
                Log.d("Response", response.status.toString())
                showTopAlertPopup(response.message, this)
            }
        }

        initializeDefaultDates()
    }

    private fun handleSelectedImages(uris: List<Uri>, fileType: String) {

        if (uris.isEmpty()) return

        Log.d("urisReturn", uris.size.toString())

        if (uris.size > Constant.isFileLimit) {
            Toast.makeText(
                this,
                "You can select only $Constant.isFileLimit files",
                Toast.LENGTH_SHORT
            ).show()
        }

        val finalFiles = uris.take(Constant.isFileLimit)

        if (Constant.Remaining > 0 && finalFiles.isNotEmpty()) {

            val previousCount = Constant.selectedFiles.size

            finalFiles.forEach { uri ->

                val mimeType = contentResolver.getType(uri)

                val path = when (uri.scheme) {
                    Constant.file_ -> uri.path
                    else -> getPathFromUri(uri)
                }

                if (path == null) {
                    Log.w("addPath", "Could not resolve path from URI: $uri")
                    return@forEach
                }

                val fileName = getFileName(uri).takeIf { it.isNotEmpty() }
                    ?: uri.lastPathSegment?.substringAfterLast("/")
                    ?: "temp_file_${System.currentTimeMillis()}"

                val type = when {
                    mimeType?.startsWith("image/") == true -> FileType.IMAGE
                    mimeType?.startsWith("video/") == true -> FileType.VIDEO
                    mimeType?.startsWith("audio/") == true -> FileType.AUDIO
                    fileName.endsWith(".pdf", true) -> FileType.PDF
                    fileName.endsWith(".doc", true) || fileName.endsWith(".docx", true) -> FileType.DOC
                    fileName.endsWith(".xls", true) || fileName.endsWith(".xlsx", true) -> FileType.EXCEL
                    fileName.endsWith(".ppt", true) || fileName.endsWith(".pptx", true) -> FileType.PPT
                    fileName.endsWith(".txt", true) -> FileType.TXT
                    else -> FileType.OTHER
                }

                // ✅ VIDEO RESTRICTION (Correct way)
                if (type == FileType.VIDEO) {

                    val videoCount = Constant.selectedFiles.count {
                        it.type == FileType.VIDEO
                    }

                    if (videoCount >= 2) {
                        Toast.makeText(
                            this,
                            "Only 2 videos are allowed",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@forEach
                    }
                }

                if (Constant.selectedFiles.size < Companion.MAX_FILES + 1) {

                    Constant.selectedFiles.add(FileItem(uri.toString(), type))

                    Constant.Remaining -= 1
                    if (Constant.Remaining < 0) Constant.Remaining = 0

                } else {
                    Constant.Remaining = 0
                }

                Log.d("SelectedFile", "URI: $uri, Type: $type")
            }

            mAdapter?.notifyDataSetChanged()

            val addedCount = Constant.selectedFiles.size - previousCount
            val totalCount = Constant.selectedFiles.size

            Log.d("FinalSelectedFiles", "Total: $totalCount, Added: $addedCount")
        }
        else if (Constant.Remaining <= 0) {
            Toast.makeText(
                this,
                "File limit reached",
                Toast.LENGTH_SHORT
            ).show()
        }
    }



    private fun checkCameraPermissionAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            openCameraIntent()
        } else {
            if (cameraPermissionDeniedCount >= 2 && !ActivityCompat.shouldShowRequestPermissionRationale(
                    this, Manifest.permission.CAMERA
                )
            ) {
                showCameraPermissionSettingsDialog()
            } else {
                ActivityCompat.requestPermissions(
                    this, arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_REQUEST_CODE
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("cameraImageFilePath", cameraImageFilePath)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        cameraImageFilePath = savedInstanceState.getString("cameraImageFilePath")
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCameraIntent()
            } else {
                cameraPermissionDeniedCount++
                if (!ActivityCompat.shouldShowRequestPermissionRationale(
                        this, Manifest.permission.CAMERA
                    )
                ) {
                    showCameraPermissionSettingsDialog()
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.camera_permission_is_required),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } else if (requestCode == RECORD_AUDIO_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startVoiceRecording()
            } else {
                audioPermissionDeniedCount++
                if (!ActivityCompat.shouldShowRequestPermissionRationale(
                        this, Manifest.permission.RECORD_AUDIO
                    )
                ) {
                    showAudioPermissionSettingsDialog()
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.microphone_permission_is_required),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }


    fun showTopAlertPopup(message: String, activity: Activity) {
        val inflater = LayoutInflater.from(activity)
        val view = inflater.inflate(R.layout.success_popup, null)

        val messageText = view.findViewById<TextView>(R.id.alertMessage)
        val okButton = view.findViewById<TextView>(R.id.btnOk)
        messageText.text = message

        val rootView = activity.findViewById<ViewGroup>(android.R.id.content)

        val dimView = View(activity).apply {
            setBackgroundColor(AppColors.get(R.color.light_gray_8))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
            isClickable = true
        }

        val marginInPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 20f, activity.resources.displayMetrics
        ).toInt()

        val popupLayoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER
            setMargins(marginInPx, 0, marginInPx, 0)
        }

        rootView.addView(dimView)
        rootView.addView(view, popupLayoutParams)

        val closePopup = {
            rootView.removeView(view)
            rootView.removeView(dimView)
        }

        okButton.setOnClickListener {
            isAwsUploadedFiles.clear()
            selectedFiles.clear()
            isCommunicationType = 1
            val intent = Intent(activity, NoticeBoardReport::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            activity.startActivity(intent)
            closePopup()
        }
        dimView.isFocusable = true
        dimView.isFocusableInTouchMode = true
    }

    private fun showCameraPermissionSettingsDialog() {
        AlertDialog.Builder(this).setTitle(getString(R.string.permission_required))
            .setMessage(getString(R.string.camera_permission_is_permanently_denied_please_enable_it_from_app_settings))
            .setCancelable(false).setPositiveButton(getString(R.string.go_to_settings)) { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }.setNegativeButton(getString(R.string.Cancel)) { dialog, _ ->
                dialog.dismiss()
            }.show()
    }

    private fun openAlbumSelectActivity(isFileType: String) {
        Log.d("FileComing", isFileType)
        if (isFileType == Constant.DOCUMENT) {
            openSystemDocumentPicker()
        }
        else if(isFileType == Constant.VIDEO){
            pickVideoLauncher!!.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
            )
        }
        else if(isFileType == Constant.IMAGE) {
            pickImagesLauncher!!.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }
        else if (isFileType == Constant.AUDIO) {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "audio/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(intent, PICK_AUDIO_REQUEST)
        }
    }

    private fun openSystemDocumentPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, Constant.mimeTypes)
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        startActivityForResult(intent, PICK_DOCUMENT_REQUEST)
    }

    override fun onBackPressed() {
        selectedFiles.clear()
        isAwsUploadedFiles.clear()
        Constant.Remaining = MAX_FILES

        super.onBackPressed()
    }

    override fun onPause() {
        super.onPause()
        Constant.stopDelay()
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imgBack -> {
                selectedFiles.clear()
                isAwsUploadedFiles.clear()
                onBackPressed()
            }


            R.id.txtStartDate, R.id.rytStartDate, R.id.lnrStartCalendar -> {
                selectedDateField = 1

                val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
                val defaultCal = Calendar.getInstance()

                // Use previously selected date if available
                if (!txtStartDate.isNullOrEmpty()) {
                    try {
                        defaultCal.time = sdf.parse(txtStartDate!!) ?: Date()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                Constant.DatePicker(this, false, defaultDate = defaultCal) { selectedDate ->
                    txtStartDate = DateFormatterUtil.normalizeToApiFormat(Constant.covertDateFormate(selectedDate))

                    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
                    val startDate = sdf.parse(txtStartDate!!) ?: Date()
                    val cal = Calendar.getInstance()
                    cal.time = startDate
                    cal.add(Calendar.DAY_OF_MONTH, 30)
                    val endDate = cal.time
                    txtEndDate = sdf.format(endDate)
                    renderPeriod()
                }
            }

            R.id.rytEndDate, R.id.lnrEndCalendar, R.id.txtEndDate -> {
                selectedDateField = 2

                if (txtStartDate.isNullOrEmpty()) {
                    Toast.makeText(
                        this,
                        getString(R.string.please_select_a_start_date_first), Toast.LENGTH_SHORT
                    ).show()
                    return
                }

                val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
                val startDate = sdf.parse(txtStartDate!!) ?: Date()

                val cal = Calendar.getInstance()
                cal.time = startDate
                val minDate = cal.timeInMillis
                val maxDate = Long.MAX_VALUE

                val defaultEndDate = try {
                    sdf.parse(txtEndDate ?: "") ?: Date()
                } catch (e: Exception) {
                    Date()
                }
                val defaultCal = Calendar.getInstance()
                defaultCal.time = defaultEndDate

                Constant.DatePicker(
                    context = this,
                    dateFormatType = false,
                    defaultDate = defaultCal,
                    minDate = minDate,
                    maxDate = maxDate
                ) { selectedDate ->
                    txtEndDate = DateFormatterUtil.normalizeToApiFormat(Constant.covertDateFormate(selectedDate))
                    renderPeriod()
                }
            }


            R.id.btnNext -> {
                if (binding.btnNext.text.toString() == getString(R.string.update_noticeboard)) {
                    showSendConfirmationDialog(true)
                } else {
                    isRedirectToSchoolList()
                }
            }

            R.id.rytHistory -> startActivity(Intent(this, NoticeBoardReport::class.java))
        }
    }

    private fun initializeDefaultDates() {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        val today = Calendar.getInstance().time
        txtStartDate = sdf.format(today)
        val cal = Calendar.getInstance()
        cal.time = today
        cal.add(Calendar.DAY_OF_MONTH, 30)
        val endDate = cal.time

        txtEndDate = sdf.format(endDate)
        renderPeriod()
    }


    override fun onImageClick(position: Int) {
        if (position == 0) {
            showBottomDialog()
        }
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
        val rlaVoiceRecorder = dialog.findViewById<RelativeLayout>(R.id.rlavoicerecorder)

        // Voice picker + voice recorder (hidden in the shared sheet by default), as in HomeWorkCreate
        rlaVoiceRecorder.visibility = View.VISIBLE
        rlaVoice.visibility = View.VISIBLE

        rlaGallery.setOnClickListener {
            Constant.isFileLimit = 10
            Log.d("Constant.isFileLimit", Constant.isFileLimit.toString())

            openAlbumSelectActivity(Constant.IMAGE)
            dialog.dismiss()
        }

        // Only one audio per notice (picked or recorded)
        rlaVoice.setOnClickListener {
            if (hasAudioSelected()) {
                Toast.makeText(this, getString(R.string.audio_limit), Toast.LENGTH_SHORT).show()
            } else {
                Constant.isFileLimit = 10
                openAlbumSelectActivity(Constant.AUDIO)
                dialog.dismiss()
            }
        }

        rlaVoiceRecorder.setOnClickListener {
            if (hasAudioSelected()) {
                Toast.makeText(this, getString(R.string.audio_limit), Toast.LENGTH_SHORT).show()
            } else {
                Constant.isFileLimit = 10
                checkRecordPermissionAndStartRecording()
                dialog.dismiss()
            }
        }

        rlaVideoPick.setOnClickListener {
            val selectedVideoCount = selectedFiles.count { it.type == FileType.VIDEO }
            if (selectedVideoCount >= 2) {
                Toast.makeText(
                    this,
                    getString(R.string.only_2_videos_are_allowed),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                if (selectedFiles.size == 1 || selectedVideoCount == 0) {
                    Constant.isFileLimit = 10
                } else if (selectedVideoCount == 1) {
                    Constant.isFileLimit = 10
                }
                openAlbumSelectActivity(Constant.VIDEO)
                dialog.dismiss()
            }
        }


        rlaDocument.setOnClickListener {
            Constant.isFileLimit = 10
            openAlbumSelectActivity(Constant.DOCUMENT)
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

    private fun openCameraIntent() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)

        val photoFile = try {
            createImageFile()
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }

        if (photoFile == null) {
            Toast.makeText(
                this,
                getString(R.string.could_not_create_file_for_photo),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val photoURI = FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.fileprovider",
            photoFile
        )

        cameraImageFilePath = photoFile.absolutePath

        intent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        try {
            startActivityForResult(intent, CAMERA_IMAGE_REQUEST)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Camera not available on this device",
                Toast.LENGTH_SHORT
            ).show()
            Log.e("CameraError", "Camera launch failed", e)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK) return

        if (Constant.Remaining!! == 0) {
            Toast.makeText(
                this,
                "${getString(R.string.Max)} ${MAX_FILES} ${getString(R.string.files_allowed)}",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        fun addPath(uri: Uri) {
            Log.d("isFilePickingUrl", uri.toString())

            val mimeType = contentResolver.getType(uri)
            if (mimeType?.startsWith("video/") == true || mimeType?.startsWith("audio/") == true) {
                Log.d("SkipFile", "Skipping audio/video file: $uri (MIME: $mimeType)")
                return
            }

            val fileName = getFileName(uri)
            val safeMime = mimeType ?: ""

            val type = when {

                // ✅ PDF
                safeMime == "application/pdf" ||
                        fileName.endsWith(".pdf", true) ->
                    FileType.PDF

                // ✅ WORD
                safeMime == "application/msword" ||
                        safeMime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ||
                        fileName.endsWith(".doc", true) || fileName.endsWith(".docx", true) ->
                    FileType.DOC

                // ✅ EXCEL
                safeMime == "application/vnd.ms-excel" ||
                        safeMime == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" ||
                        fileName.endsWith(".xls", true) || fileName.endsWith(".xlsx", true) ->
                    FileType.EXCEL

                // ✅ POWERPOINT
                safeMime == "application/vnd.ms-powerpoint" ||
                        safeMime == "application/vnd.openxmlformats-officedocument.presentationml.presentation" ||
                        fileName.endsWith(".ppt", true) || fileName.endsWith(".pptx", true) ->
                    FileType.PPT

                // ✅ TEXT
                safeMime == "text/plain" ||
                        fileName.endsWith(".txt", true) ->
                    FileType.TXT

                // ✅ IMAGE
                safeMime.startsWith("image/") ||
                        fileName.matches(".*\\.(jpg|jpeg|png|webp)$".toRegex(RegexOption.IGNORE_CASE)) ->
                    FileType.IMAGE

                else -> FileType.OTHER
            }
            if (selectedFiles.size < MAX_FILES + 1) {
                selectedFiles.add(FileItem(uri.toString(), type))
            } else {
                Constant.Remaining = 0
            }
            for (item in selectedFiles) {
                Log.d("SelectedFile", "Path: ${item.path}, Type: ${item.type}")
            }
        }

        when (requestCode) {
            CAMERA_IMAGE_REQUEST -> {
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
                        val uri = Uri.fromFile(file)
                        Constant.Remaining = Constant.Remaining - 1

                        addPath(uri)
                    } else {
                        Toast.makeText(
                            this,
                            getString(R.string.camera_image_file_not_found),
                            Toast.LENGTH_SHORT
                        )
                            .show()
                    }
                } ?: run {
                    Toast.makeText(
                        this,
                        getString(R.string.camera_image_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            PICK_DOCUMENT_REQUEST -> {
                val clipData = data?.clipData
                val singleUri = data?.data

                if (clipData != null) {
                    for (i in 0 until clipData.itemCount) {
                        val uri = clipData.getItemAt(i).uri
                        addPath(uri)
                    }
                    Constant.Remaining = Constant.Remaining - clipData.itemCount

                } else if (singleUri != null) {
                    addPath(singleUri)
                    Constant.Remaining = Constant.Remaining - 1

                }
            }

            PICK_AUDIO_REQUEST -> {
                val uri = data?.data ?: return
                addPickedAudio(uri)
            }
        }
        mAdapter?.notifyDataSetChanged()
    }

    // ---------------------------------------------------------------- voice picker (as HomeWorkCreate)

    private fun hasAudioSelected(): Boolean = selectedFiles.any { it.type == FileType.AUDIO }

    /** "+" placeholder is item 0, so used slots = size − 1. */
    private fun updateRemainingCount() {
        val usedSlots = selectedFiles.size - 1
        Constant.Remaining = (MAX_FILES - usedSlots).coerceAtLeast(0)
    }

    /**
     * Picked audio: WAV / M4A / MP3 only, max 3 minutes, copied into the cache as
     * Communication_<time>.<ext> and added as FileType.AUDIO. Upload/send is the existing flow
     * (create → SchoolList → recipients, edit → isUploadFilesInServer → isUpdateNoticeBoard).
     */
    private fun addPickedAudio(uri: Uri) {
        if (!isAllowedAudio(uri)) {
            Toast.makeText(this, getString(R.string.only_wav_m4a_mp3_allowed), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: SecurityException) {
            Log.w("NoticeBoardAudio", "No persistable permission for $uri", e)
        }

        val mediaPlayer = MediaPlayer()
        try {
            mediaPlayer.setDataSource(this, uri)
            mediaPlayer.prepare()
            val durationInMillis = mediaPlayer.duration
            mediaPlayer.release()
            if (durationInMillis > MAX_AUDIO_DURATION_MS) {
                showDurationLimitDialog(getString(R.string.Audio_below_3_minutes))
                return
            }

            val extension = getAudioExtension(uri)
            val timeStamp = SimpleDateFormat(Constant.yyyyMMdd_HHmmssSSS, Locale.getDefault()).format(Date())
            val outputFile = File(cacheDir, "${Constant.Communication_}${timeStamp}.$extension")
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outputFile).use { output -> input.copyTo(output) }
            }

            if (selectedFiles.size < MAX_FILES + 1) {
                selectedFiles.add(FileItem(outputFile.absolutePath, FileType.AUDIO))
                updateRemainingCount()
            } else {
                Toast.makeText(this, getString(R.string.max_10_files_allowed), Toast.LENGTH_SHORT).show()
                outputFile.delete()
            }
        } catch (e: Exception) {
            mediaPlayer.release()
            e.printStackTrace()
            Toast.makeText(this, getString(R.string.Failed_load_audio), Toast.LENGTH_SHORT).show()
        }
    }

    private fun isAllowedAudio(uri: Uri): Boolean {
        val mimeType = contentResolver.getType(uri)
        val name = getFileName(uri).lowercase()
        return mimeType == "audio/wav" || mimeType == "audio/x-wav" ||
                mimeType == "audio/mp4" || mimeType == "audio/mpeg" ||
                name.endsWith(".wav") || name.endsWith(".m4a") || name.endsWith(".mp3")
    }

    private fun getAudioExtension(uri: Uri): String {
        return when (contentResolver.getType(uri)) {
            "audio/wav", "audio/x-wav" -> "wav"
            "audio/mp4" -> "m4a"
            "audio/mpeg" -> "mp3"
            else -> {
                val name = getFileName(uri).lowercase()
                when {
                    name.endsWith(".wav") -> "wav"
                    name.endsWith(".m4a") -> "m4a"
                    name.endsWith(".mp3") -> "mp3"
                    else -> ""
                }
            }
        }
    }

    private fun showDurationLimitDialog(message: String) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.Invalid_Duration))
            .setMessage(message)
            .setPositiveButton(getString(R.string.permission_ok)) { dialog, _ -> dialog.dismiss() }
            .setCancelable(false)
            .show()
    }

    // ---------------------------------------------------------------- voice recorder (as HomeWorkCreate)

    private fun checkRecordPermissionAndStartRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startVoiceRecording()
        } else if (audioPermissionDeniedCount >= 2 &&
            !ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.RECORD_AUDIO)
        ) {
            showAudioPermissionSettingsDialog()
        } else {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.RECORD_AUDIO), RECORD_AUDIO_PERMISSION_REQUEST_CODE
            )
        }
    }

    private fun showAudioPermissionSettingsDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.permission_required))
            .setMessage(getString(R.string.microphone_permission_is_permanently_denied_please_enable_it_from_app_settings))
            .setCancelable(false)
            .setPositiveButton(getString(R.string.go_to_settings)) { _, _ ->
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                })
            }
            .setNegativeButton(getString(R.string.Cancel)) { dialog, _ -> dialog.dismiss() }
            .show()
    }

    /**
     * Records with MediaRecorder (MPEG-4 / AAC) into recordings/ and shows the shared
     * "listening… Stop" dialog. The file is named .m4a to match what is recorded, so S3 gets
     * audio/mp4 and the parent preview can play it.
     */
    private fun startVoiceRecording() {
        if (isRecording) return

        val timeStamp = SimpleDateFormat(Constant.yyyyMMdd_HHmmssSSS, Locale.getDefault()).format(Date())
        val storageDir: File = getExternalFilesDir("recordings") ?: cacheDir
        val audioFile: File = try {
            File.createTempFile("${Constant.Communication_}${timeStamp}_", ".m4a", storageDir)
        } catch (ex: IOException) {
            ex.printStackTrace()
            Toast.makeText(this, getString(R.string.could_not_create_file_for_audio), Toast.LENGTH_SHORT).show()
            return
        }
        recordingFilePath = audioFile.absolutePath

        mediaRecorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(recordingFilePath)
            try {
                prepare()
                start()
                isRecording = true
            } catch (e: Exception) {
                e.printStackTrace()
                releaseRecorder()
                Toast.makeText(
                    this@CreateNoticeBoard, getString(R.string.failed_to_start_recording), Toast.LENGTH_SHORT
                ).show()
                return
            }
        }

        val dialogView = layoutInflater.inflate(R.layout.dialog_voice_recording, null)
        val stopBtn = dialogView.findViewById<TextView>(R.id.btnStop)
        val dialog = AlertDialog.Builder(this).setView(dialogView).setCancelable(false).create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
        stopBtn.setOnClickListener {
            stopVoiceRecording()
            dialog.dismiss()
        }
    }

    private fun stopVoiceRecording() {
        if (!isRecording) return
        isRecording = false
        try {
            mediaRecorder?.stop()
        } catch (e: RuntimeException) {
            Log.w("NoticeBoardRecorder", "stop() failed", e)
        }
        mediaRecorder?.release()
        mediaRecorder = null

        recordingFilePath?.let { path ->
            val file = File(path)
            if (file.exists() && file.length() > 0) {
                if (selectedFiles.size < MAX_FILES + 1) {
                    selectedFiles.add(FileItem(path, FileType.AUDIO))
                    mAdapter?.notifyDataSetChanged()
                    updateRemainingCount()
                    Toast.makeText(this, getString(R.string.audio_recorded_and_added), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, getString(R.string.max_10_files_allowed), Toast.LENGTH_SHORT).show()
                    file.delete()
                }
            } else {
                Toast.makeText(this, getString(R.string.recording_failed_file_empty), Toast.LENGTH_SHORT).show()
                file.delete()
            }
        }
        recordingFilePath = null
    }

    private fun releaseRecorder() {
        if (isRecording) {
            stopVoiceRecording()
        } else {
            mediaRecorder?.release()
            mediaRecorder = null
        }
    }

    override fun onDestroy() {
        releaseRecorder()
        super.onDestroy()
    }

    private fun getPathFromUri(uri: Uri): File? {
        return try {
            val fileName = getFileName(uri) ?: "temp_file"
            val file = File(cacheDir, fileName)

            contentResolver.openInputStream(uri)?.use { inputStream ->
                file.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun getFileName(uri: Uri): String {
        var fileName: String? = null

        if (uri.scheme.equals("content", ignoreCase = true)) {
            val projection = arrayOf(OpenableColumns.DISPLAY_NAME)

            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (columnIndex != -1) {
                        fileName = cursor.getString(columnIndex)
                    }
                }
            }
        }

        if (fileName.isNullOrEmpty()) {
            fileName = uri.lastPathSegment
            fileName = fileName?.substringAfterLast("/")
        }

        return fileName ?: "temp_file_${System.currentTimeMillis()}"
    }
    @Throws(IOException::class)
    private fun createImageFile(): File {
        val timeStamp: String =
            SimpleDateFormat(Constant.yyyyMMdd_HHmmss, Locale.ENGLISH).format(Date())
        val storageDir: File = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: cacheDir
        return File.createTempFile(
            "${Constant.IMG_}${timeStamp}${Constant.underscore}",
            ".jpg",
            storageDir
        )
    }

    override fun onDateSelected(date: String) {
        when (selectedDateField) {
            1 -> binding.txtStartDate.text = date
            2 -> binding.txtEndDate.text = date
        }
    }

    private fun isRedirectToSchoolList() {
        val title = binding.txtTitle.text.toString().trim()
        val description = binding.txtDesc.text.toString().trim()
        val txtEndDate = DateFormatterUtil.normalizeToApiFormat(Constant.convertDateFormat(txtEndDate!!))
        val txtStartDate = DateFormatterUtil.normalizeToApiFormat(Constant.convertDateFormat(txtStartDate!!))
        // Redesign: inline errors under the fields (red line / ring + message) instead of EditText.error
        showFieldErrors(title.isEmpty(), description.isEmpty())
        if (title.isEmpty()) {
            binding.txtTitle.requestFocus()
            return
        }

        if (description.isEmpty()) {
            binding.txtDesc.requestFocus()
            return
        }

        val noticeboardDetails = NoticeBoardDetails(title, description, txtStartDate, txtEndDate)

        val intent = Intent(this, SchoolList::class.java)
        intent.putExtra(Constant.notice_data, noticeboardDetails)
        startActivity(intent)
    }


    fun showSendConfirmationDialog(isNoticeBoardUpdate: Boolean) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.alert_popup, null)
        val alertDialog = AlertDialog.Builder(this).setView(dialogView).create()
        alertDialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        alertDialog.show()

        val okButton = dialogView.findViewById<TextView>(R.id.btnOk)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnCancel)
        val alertMessage = dialogView.findViewById<TextView>(R.id.alertMessage)
        val lblSelectTarget = dialogView.findViewById<TextView>(R.id.lblSelectTarget)
        alertMessage.text = getString(R.string.are_you_sure_want_to_update_this_noticeboard)
        lblSelectTarget.visibility = View.GONE

        okButton.setOnClickListener {
            alertDialog.dismiss()
            ProgressDialogHelper.show(this)
            isUploadFilesInServer(Constant.file_)

        }
        btnCancel.setOnClickListener { alertDialog.dismiss() }
    }


    // Edit Update code
    fun isUploadFilesInServer(isFileType: String?) {

        if (SELECTED_MENU_ID == M_ATTACHMENTS || SELECTED_MENU_ID == M_HOMEWORK || SELECTED_MENU_ID == M_SCHOOL_CLASS_EVENTS || SELECTED_MENU_ID == M_ASSIGNMENT || SELECTED_MENU_ID == M_NOTICEBOARD) {
            selectedFiles.removeAt(0) // Remove '+' placeholder
        }
        isTotalSelectedItem = selectedFiles.size
        isVideoSelectedArrayList.clear()
        isAwsUploadedFiles.clear()
        val iterator = selectedFiles.iterator()
        while (iterator.hasNext()) {
            val file = iterator.next()
            if (file.type == FileType.VIDEO) {
                isVideoSelectedArrayList.add(file)
                iterator.remove()
            }
        }

        val numNonVideoFiles = selectedFiles.size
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
            selectedFiles.isNotEmpty() -> isFileUploadInAws(
                isFileType,
                totalTasks,
                { completedTasks++; updateProgress() })

            isVideoSelectedArrayList.isNotEmpty() -> videoUploading(
                totalTasks,
                { completedTasks++; updateProgress() })
        }
    }


    private fun isFileUploadInAws(
        isFileType: String?,
        totalTasks: Int,
        onTaskComplete: () -> Unit
    ) {
        isAwsUploadedFiles.clear()
        val iterator = selectedFiles.iterator()
        while (iterator.hasNext()) {
            val fileItem = iterator.next()
            if (fileItem.path.contains("amazonaws.")) {
                isAwsUploadedFiles.add(
                    AwsUploadedFiles(
                        isFileUrl = fileItem.path, isFileType = fileItem.type.name
                    )
                )
                iterator.remove()
            }
        }

        val isCountryId = SharedPreference.getCountryId(this)
        if (selectedFiles.isEmpty()) {
            if (isVideoSelectedArrayList.isEmpty()) {
                ProgressDialogHelper.dismiss()
                isUpdateNoticeBoard()
            } else {
                videoUploading(totalTasks, onTaskComplete)
            }
        } else {
            val outputDir =
                File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CompressedOutput")
            outputDir.mkdirs()
            val newSelectedFiles = mutableListOf<FileItem>()
            Constant.compressImageFilesOnly(
                context = this,
                files = selectedFiles,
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
                    selectedFiles.clear()
                    selectedFiles.addAll(newSelectedFiles)
                    val isAwsUploadingFile = ArrayList<String>()

                    val isSelectedFileCount = selectedFiles.size
                    for (i in selectedFiles.indices) {
                        isAwsUploadingPreSigned?.getPreSignedUrl(
                            selectedFiles[i].path,
                            isStaffDetails!!.school_id,
                            isFileType!!,
                            this,
                            isCountryId!!,
                            false,
                            object : UploadCallback {

                                override fun onUploadSuccess(
                                    response: String?, isFileUploaded: String?
                                ) {
                                    isAwsUploadingFile.add(isFileUploaded!!)
                                    isAwsUploadedFiles.add(
                                        AwsUploadedFiles(
                                            isFileUrl = isFileUploaded,
                                            isFileType = selectedFiles[i].type.name
                                        )
                                    )
                                    onTaskComplete()

                                    if (isTotalSelectedItem == isAwsUploadedFiles.size) {
                                        ProgressDialogHelper.dismiss()
                                        isUpdateNoticeBoard()
                                    } else {
                                        if (isAwsUploadingFile.size == isSelectedFileCount) {
                                            videoUploading(totalTasks, onTaskComplete)
                                        }
                                    }
                                }

                                override fun onUploadError(error: String?) {
                                    onTaskComplete()
                                    Log.d("isUploadIssue", error.toString())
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
                isAwsUploadedFiles.add(
                    AwsUploadedFiles(
                        isFileUrl = fileItem.path, isFileType = fileItem.type.name
                    )
                )
                iterator.remove()
            }
        }
        Log.d("isVideoSelectedArrayList", isVideoSelectedArrayList.size.toString())
        if (isVideoSelectedArrayList.isNotEmpty()) {
            for (i in isVideoSelectedArrayList.indices) {
                Thread {
                    for (x in 1..10) {
                        Thread.sleep(400)
                        runOnUiThread { onTaskComplete() }
                    }
                }.start()
                VimeoVideoUpload.uploadVideo(
                    this, Constant.quiz, Constant.quiz, isVideoSelectedArrayList[i].path, this
                )
            }
        } else {
            ProgressDialogHelper.dismiss()
            isUpdateNoticeBoard()
        }
    }

    override fun onUploadComplete(
        success: Boolean, iframe: String?, link: String?
    ) {
        runOnUiThread {
            Log.d("link", link.toString())
            isAwsUploadedFiles.add(
                AwsUploadedFiles(
                    isFileUrl = link.toString(), isFileType = Constant.VIDEO
                )
            )

            if (isAwsUploadedFiles.size == isTotalSelectedItem) {
                ProgressDialogHelper.dismiss()
                isUpdateNoticeBoard()
            }
        }
    }

    override fun onFailure(errorMessage: String?) {
        runOnUiThread {
            Log.e("VimeoUploadError", errorMessage ?: "Unknown error")
        }
    }


    fun isEditProcess(data: NoticeStaffData?) {
        isAwsUploadedFiles.clear()
        selectedFiles.clear()
        saveDrawableToCache(R.drawable.attachment_with_bg)?.let {
            selectedFiles.add(
                FileItem(
                    it, FileType.IMAGE
                )
            )
        }
        binding.toolbarLayout.imgSearchToolBar.visibility = View.GONE
        binding.noticeboardCreate.visibility = View.VISIBLE
        binding.toolbarLayout.imgSearchToolBar.visibility = View.GONE
        binding.txtTitle.setText(data!!.title)
        binding.txtDesc.setText(data.description)


        // The notice's own period (visible_from / visible_to, "dd-MM-yyyy" from the API) becomes the picked
        // period, so the card shows it and isUpdateNoticeBoard() sends it back unchanged unless edited
        NoticeBoardUi.apiToAppDate(data.visible_from)?.let { txtStartDate = it }
        NoticeBoardUi.apiToAppDate(data.visible_to)?.let { txtEndDate = it }
        renderPeriod()



        if (data.file_path.isNotEmpty()) {
            val mappedList = data.file_path.map { filePath ->
                val fileType = try {
                    FileType.valueOf(filePath.type.uppercase())
                } catch (e: IllegalArgumentException) {
                    FileType.OTHER
                }
                FileItem(path = filePath.url, type = fileType)
            }
            selectedFiles.addAll(mappedList)
        }
        setupAttachments()
        renderPreview()
    }

    fun isUpdateNoticeBoard() {

        RestClient.changeApiBaseUrl(SharedPreference.getBaseUrl(this).toString())
        val jsonObject = JsonObject()
        val filePathArray = JsonArray()
        val txtEndDate = DateFormatterUtil.normalizeToApiFormat(Constant.convertDateFormat(txtEndDate!!))
        val txtStartDate = DateFormatterUtil.normalizeToApiFormat(Constant.convertDateFormat(txtStartDate!!))
        jsonObject.addProperty(APIKeyNames.id, noticeboardData!!.id)
        jsonObject.addProperty(APIKeyNames.title, binding.txtTitle.text.toString())
        jsonObject.addProperty(APIKeyNames.description, binding.txtDesc.text.toString())
        jsonObject.addProperty(APIKeyNames.iframe, "")
        jsonObject.addProperty(APIKeyNames.visible_from, txtStartDate)
        jsonObject.addProperty(APIKeyNames.visible_to, txtEndDate)
        jsonObject.addProperty(APIKeyNames.file_size, "")
        jsonObject.addProperty(APIKeyNames.thumbnail, "")
        for (i in isAwsUploadedFiles.indices) {
            val isSelectedObject = JsonObject()
            isSelectedObject.addProperty(APIKeyNames.url, isAwsUploadedFiles[i].isFileUrl)
            isSelectedObject.addProperty(
                APIKeyNames.type, isAwsUploadedFiles[i].isFileType
            )
            filePathArray.add(isSelectedObject)
        }
        jsonObject.add(APIKeyNames.file_path, filePathArray)
        appViewModel?.isNoticeBoardUpdate(isAccessToken!!, jsonObject, this)

    }

    // ---------------------------------------------------------------- Module 5 redesign (compose)

    /** Attachment row: "Add" tile + 72dp tiles for Constant.selectedFiles (item 0 is the "+" placeholder). */
    private fun setupAttachments() {
        binding.rcyImages.visibility = View.VISIBLE
        binding.rcyImages.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        mAdapter = NoticeAttachmentAdapter(this, selectedFiles, onAdd = { showBottomDialog() }).also { adapter ->
            adapter.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
                override fun onChanged() = renderPreview()
                override fun onItemRangeInserted(positionStart: Int, itemCount: Int) = renderPreview()
                override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) = renderPreview()
            })
        }
        binding.rcyImages.adapter = mAdapter
    }

    /** The preview card follows what is typed; typing also clears that field's error. */
    private fun setupLivePreview() {
        binding.txtTitle.doAfterTextChanged {
            if (binding.lblTitleError.isVisible && !it.isNullOrBlank()) showFieldErrors(false, binding.lblDescError.isVisible)
            renderPreview()
        }
        binding.txtDesc.doAfterTextChanged {
            if (binding.lblDescError.isVisible && !it.isNullOrBlank()) showFieldErrors(binding.lblTitleError.isVisible, false)
            renderPreview()
        }
        renderPreview()
    }

    private fun showFieldErrors(titleMissing: Boolean, descMissing: Boolean) {
        binding.lblTitleError.isVisible = titleMissing
        binding.txtTitle.setBackgroundResource(
            if (titleMissing) R.drawable.sc_nb_title_error else R.drawable.sc_msg_underline_field
        )
        binding.lblDescError.isVisible = descMissing
        binding.rytDesc.setBackgroundResource(
            if (descMissing) R.drawable.sc_nb_textarea_error else R.drawable.sc_msg_textarea
        )
    }

    /** From / To cards, the "N days" track, the footer ("Active for N days", "Till …") and the preview date,
     *  all from the picked dates (txtStartDate / txtEndDate, "dd MMM yyyy"). */
    private fun renderPeriod() {
        val start = NoticeBoardUi.parseAppDate(txtStartDate)
        val end = NoticeBoardUi.parseAppDate(txtEndDate)
        binding.lblDay.text = start?.let { NoticeBoardUi.dayName(it) }.orEmpty()
        binding.txtStartDate.text = start?.let { NoticeBoardUi.displayDate(it) } ?: txtStartDate.orEmpty()
        binding.lblEndDay.text = end?.let { NoticeBoardUi.dayName(it) }.orEmpty()
        binding.txtEndDate.text = end?.let { NoticeBoardUi.displayDate(it) } ?: txtEndDate.orEmpty()
        binding.lblPreviewDate.text = start?.let { NoticeBoardUi.monthDay(it) }.orEmpty()

        val days = if (start != null && end != null) NoticeBoardUi.daysText(this, NoticeBoardUi.daysBetween(start, end)) else null
        binding.lblPeriodDays.text = days.orEmpty()
        binding.lblActiveFor.isVisible = days != null
        binding.lblActiveFor.text = days?.let { getString(R.string.sc_nb_active_for, it) }.orEmpty()
        binding.lblActiveTill.isVisible = end != null
        binding.lblActiveTill.text = end?.let { getString(R.string.sc_nb_till, NoticeBoardUi.displayDate(it)) }.orEmpty()
    }

    /** "How it will look on the notice board": title, description and the first two attachments. */
    private fun renderPreview() {
        val title = binding.txtTitle.text?.toString()?.trim().orEmpty()
        val desc = binding.txtDesc.text?.toString()?.trim().orEmpty()
        binding.lblPreviewTitle.text = title
        binding.lblPreviewTitle.isVisible = title.isNotEmpty()
        binding.viewPreviewTitleBar.isVisible = title.isEmpty()
        binding.lblPreviewDesc.text = desc
        binding.lblPreviewDesc.isVisible = desc.isNotEmpty()
        binding.lnrPreviewDescBars.isVisible = desc.isEmpty()

        val files = selectedFiles.drop(1).take(2)
        binding.lnrPreviewFiles.isVisible = files.isNotEmpty()
        listOf(binding.imgPreviewFile1, binding.imgPreviewFile2).forEachIndexed { i, img ->
            val file = files.getOrNull(i)
            img.isVisible = file != null
            if (file == null) return@forEachIndexed
            val media = file.type == FileType.IMAGE || file.type == FileType.VIDEO
            img.scaleType = if (media) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.CENTER_INSIDE
            if (media) {
                img.background = null
                img.setPadding(0, 0, 0, 0)
                com.bumptech.glide.Glide.with(img).load(NoticeBoardUi.glideModel(file.path)).centerCrop().into(img)
            } else {
                com.bumptech.glide.Glide.with(img).clear(img)
                img.setBackgroundResource(R.drawable.sc_nb_soft_r10)
                val pad = resources.getDimensionPixelSize(R.dimen.five)
                img.setPadding(pad, pad, pad, pad)
                img.setImageResource(
                    if (file.type == FileType.AUDIO) R.drawable.ic_sc_nb_file_audio_duo else R.drawable.ic_sc_nb_file_doc_duo
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (Constant.isClickEdit) {
            binding.btnNext.text = getString(R.string.update_noticeboard)
            Constant.isClickEdit = false
            noticeboardData = intent.getParcelableExtra<NoticeStaffData>(Constant.notice_data)
            isEditProcess(noticeboardData)
        }
    }
}