package com.vs.schoolmessenger.School.Event

import android.Manifest
import android.app.AlertDialog
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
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
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.AWS.AwsUploadingPreSigned
import com.vs.schoolmessenger.AWS.UploadCallback
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.RecipientActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Attachment.showPrints
import com.vs.schoolmessenger.School.Event.Model.EventCategory
import com.vs.schoolmessenger.School.Event.Model.EventDetails
import com.vs.schoolmessenger.School.Event.Model.SchoolEventItem
import com.vs.schoolmessenger.School.Homework.clearErrorsOnTyping
import com.vs.schoolmessenger.School.Homework.isFilled
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.AwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.Constant.M_ASSIGNMENT
import com.vs.schoolmessenger.Utils.Constant.M_ATTACHMENTS
import com.vs.schoolmessenger.Utils.Constant.M_HOMEWORK
import com.vs.schoolmessenger.Utils.Constant.M_NOTICEBOARD
import com.vs.schoolmessenger.Utils.Constant.M_SCHOOL_CLASS_EVENTS
import com.vs.schoolmessenger.Utils.Constant.SELECTED_MENU_ID
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ProgressDialogHelper
import com.vs.schoolmessenger.Utils.ScDatePickerDialog
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.ScTimePickerDialog
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.CreateEventBinding
import com.vs.schoolmessenger.util.VimeoVideoUpload
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

/** Events: what, where and when, with files. An old event is edited here too. */
class CreateEvent : BaseActivity<CreateEventBinding>(), VimeoVideoUpload.UploadCompletionListener {

    override fun getViewBinding(): CreateEventBinding {
        return CreateEventBinding.inflate(layoutInflater)
    }

    private var isTotalSelectedItem = 0
    private var cameraPermissionDeniedCount = 0
    private var pickImagesLauncher: ActivityResultLauncher<PickVisualMediaRequest>? = null
    private var pickVideoLauncher: ActivityResultLauncher<PickVisualMediaRequest>? = null
    companion object {
        private const val PICK_DOCUMENT_REQUEST = 1003
        private const val MAX_FILES = 10
        internal const val CAMERA_IMAGE_REQUEST = 1004
        // Voice picker / recorder (same flow as HomeWorkCreate)
        private const val PICK_AUDIO_REQUEST = 1005
        private const val RECORD_AUDIO_PERMISSION_REQUEST_CODE = 201
        private const val MAX_AUDIO_DURATION_MS = 180_000   // picked audio: 3 minutes max
        private const val API_DATE = "dd-MM-yyyy"
        private const val API_TIME = "hh:mm a"
    }

    // Voice recorder state
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFilePath: String? = null
    private var isRecording = false
    private var audioPermissionDeniedCount = 0

    private var cameraImageFilePath: String? = null
    private val CAMERA_PERMISSION_REQUEST_CODE = 200
    private var appViewModel: App? = null
    private var accessToken = ""
    private var isStaffDetails: StaffDetails? = null

    private var editedEvent: SchoolEventItem? = null
    private var categories = emptyList<EventCategory>()
    private var category: EventCategory? = null
    private var startDay = LocalDate.now()
    private var startTime = LocalTime.now()
    private var isTimePicked = false

    /** Item 0 of Constant.selectedFiles: the upload removes the first item before it sends the files. */
    private var placeholder: FileItem? = null

    /** The files of this screen, for when another screen or an upload emptied Constant.selectedFiles. */
    private var ownFiles = emptyList<FileItem>()
    private var isUploading = false
    private val isVideoSelectedArrayList = mutableListOf<FileItem>()
    private var isAwsUploadingPreSigned: AwsUploadingPreSigned? = null

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        isStaffDetails = SharedPreference.getStaffDetails(this)
        accessToken = isStaffDetails?.access_token.orEmpty()
        isAwsUploadingPreSigned = AwsUploadingPreSigned()
        startFileList()
        setupPage()

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        pickImagesLauncher =
            registerForActivityResult(
                ActivityResultContracts.PickMultipleVisualMedia(Constant.isFilesAllow)
            ) { uris ->

                if (uris.isEmpty()) return@registerForActivityResult

                if (uris.size > Constant.isFilesAllow) {
                    Toast.makeText(this, getString(R.string.max_10_files_allowed), Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(this, getString(R.string.only_2_videos_are_allowed), Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }

                handleSelectedImages(uris, Constant.VIDEO)
            }

        appViewModel!!.isEditEvent?.observe(this) { response ->
            Constant.hideLoading(this@CreateEvent)
            if (response?.status == true) EventPopups.done(this, response.message)
            else onUpdateFailed(response?.message)
        }
        appViewModel!!.isGetEventCategory?.observe(this) { response ->
            Constant.hideLoading(this@CreateEvent)
            // Gson leaves a list that the API did not send as null
            categories = (response?.takeIf { it.status }?.data as List<EventCategory>?).orEmpty()
            chooseFirstCategory()
        }
        loadCategories()
    }

    private fun setupPage() {
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = isStaffDetails?.school_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }
        binding.lblHistory.setOnClickListener { startActivity(Intent(this, EventReport::class.java)) }

        NoticeBoardUi.markRequired(binding.lblVenue)
        NoticeBoardUi.markRequired(binding.lblStartsOn)
        binding.lblMap.setOnClickListener { openMap() }
        binding.edtVenue.doAfterTextChanged { showVenueError(false) }
        binding.fields.clearErrorsOnTyping()
        val descriptionHeight = resources.getDimensionPixelSize(R.dimen.hundred_eight)
        binding.fields.edtDescription.minHeight = descriptionHeight
        binding.fields.edtDescription.minimumHeight = descriptionHeight // the layout's own one, a View keeps both
        binding.lytCategory.setOnClickListener { openCategories() }

        binding.vwStartLine.isVisible = !isLargeText
        binding.lytStart.stackOnLargeText()
        binding.lytDate.setOnClickListener { openDatePicker() }
        binding.lblTime.setOnClickListener { openTimePicker() }
        showStart()

        binding.lytFilesLabel.stackOnLargeText()
        binding.btnAdd.setOnClickListener {
            currentFocus?.clearFocus() // or the keyboard is back over the new files
            showBottomDialog()
        }
        binding.btnNext.setOnClickListener { goNext() }
    }

    /** Looks for the typed venue in a map app. */
    private fun openMap() {
        val venue = binding.edtVenue.text.trim().toString()
        if (venue.isEmpty()) {
            showVenueError(true)
            binding.edtVenue.requestFocus()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("${Constant.geo_}0,0?q=${Uri.encode(venue)}")))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.Something_went_wrong_Please_try_again, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showVenueError(isShown: Boolean) {
        binding.edtVenue.isActivated = isShown
        binding.lblVenueError.isVisible = isShown
    }

    private fun loadCategories() {
        Constant.showLoading(this)
        appViewModel?.isGetEventCategories(accessToken, this)
    }

    private fun openCategories() {
        if (categories.isEmpty()) {
            loadCategories()
            return
        }
        ScDropdown.show(binding.lytCategory, categories.map(EventCategory::name), categories.indexOf(category)) {
            showCategory(categories[it])
        }
    }

    /** The category of the edited event; a new event starts with the first one. */
    private fun chooseFirstCategory() =
        showCategory(editedEvent.let { if (it == null) categories.firstOrNull() else categories.named(it.category) })

    private fun showCategory(chosen: EventCategory?) {
        category = chosen
        binding.lblCategory.text = chosen?.name
        binding.imgCategory.showCategory(chosen)
        if (chosen != null) showCategoryError(false)
    }

    private fun showCategoryError(isShown: Boolean) {
        binding.lytCategory.isActivated = isShown
        binding.lblCategoryError.isVisible = isShown
    }

    private fun openDatePicker() = ScDatePickerDialog(this, { _, year, month, day ->
        startDay = LocalDate.of(year, month + 1, day)
        if (isTimePicked) moveOutOfPast()
        showStart()
    }, startDay.year, startDay.monthValue - 1, startDay.dayOfMonth).run {
        datePicker.minDate = System.currentTimeMillis()
        show()
    }

    private fun openTimePicker() = ScTimePickerDialog(this, { _, hour, minute ->
        startTime = LocalTime.of(hour, minute)
        isTimePicked = true
        moveOutOfPast()
        showStart()
    }, startTime.hour, startTime.minute).show()

    /** Today cannot start at a time that is over: that becomes the time of now. */
    private fun moveOutOfPast() {
        val now = LocalTime.now().truncatedTo(ChronoUnit.MINUTES)
        if (startDay != LocalDate.now() || !startTime.isBefore(now)) return
        startTime = now
        Toast.makeText(this, getString(R.string.time_cannot_be_past), Toast.LENGTH_SHORT).show()
    }

    private fun showStart() {
        binding.lblDay.text = startDay.inWords(this, "dd")
        binding.lblMonth.text = startDay.inWords(this, "MMM yyyy")
        binding.lblWeekday.text = startDay.inWords(this, "EEEE")
        binding.lblTime.text = apiTime()
    }

    // English, as the API reads them. Upper case: some Android versions write "pm"
    private fun apiDate() = startDay.format(DateTimeFormatter.ofPattern(API_DATE, Locale.ENGLISH))
    private fun apiTime() =
        startTime.format(DateTimeFormatter.ofPattern(API_TIME, Locale.ENGLISH)).uppercase(Locale.ENGLISH)

    /** An empty list with only the placeholder in it. */
    private fun startFileList() {
        placeholder = saveDrawableToCache(R.drawable.attachment_with_bg)?.let { FileItem(it, FileType.IMAGE) }
        Constant.selectedFiles.clear()
        Constant.isAwsUploadedFiles.clear()
        placeholder?.let(Constant.selectedFiles::add)
    }

    /** Draws the chosen files, with Add after them. */
    private fun showFiles() {
        updateRemainingCount()
        val files = Constant.selectedFiles.drop(1)
        binding.lytFiles.showPrints(
            files, resources.getDimensionPixelSize(R.dimen.eighty_four),
            onOpen = { openFile(files, it) }, onRemove = ::removeFile
        )
        binding.lytFiles.addView(binding.btnAdd)
    }

    private fun openFile(files: List<FileItem>, index: Int) = NoticeBoardUi.openFile(
        this, files, files[index], inViewer = setOf(FileType.IMAGE, FileType.VIDEO, FileType.AUDIO)
    )

    private fun removeFile(index: Int) {
        Constant.selectedFiles.removeAt(index + 1) // after the placeholder
        showFiles()
    }

    private fun handleSelectedImages(uris: List<Uri>, fileType: String) {

        if (uris.isEmpty()) return

        if (uris.size > Constant.isFileLimit) {
            Toast.makeText(
                this,
                getString(R.string.max_10_files_allowed),
                Toast.LENGTH_SHORT
            ).show()
        }

        Log.d("urisReturn", uris.size.toString())

        val finalFiles = uris.take(Constant.isFileLimit)

        if (Constant.Remaining > 0 && finalFiles.isNotEmpty()) {

            val previousCount = Constant.selectedFiles.size

            // 🔴 DO NOT subtract here (important)
            // We subtract only when file actually added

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

                // ✅ VIDEO LIMIT (same simple logic)
                if (type == FileType.VIDEO) {

                    val videoCount = Constant.selectedFiles.count {
                        it.type == FileType.VIDEO
                    }

                    if (videoCount >= 2) {
                        Toast.makeText(
                            this,
                            getString(R.string.only_2_videos_are_allowed),
                            Toast.LENGTH_SHORT
                        ).show()
                        return@forEach
                    }
                }

                // ✅ SAME LOGIC AS YOUR FIRST WORKING VERSION
                if (Constant.selectedFiles.size < Companion.MAX_FILES + 1) {

                    Constant.selectedFiles.add(FileItem(uri.toString(), type))

                    // subtract only when added
                    Constant.Remaining -= 1
                    if (Constant.Remaining < 0) Constant.Remaining = 0

                } else {
                    Constant.Remaining = 0
                }

                Log.d("SelectedFile", "URI: $uri, Type: $type")
            }

            showFiles()

            val addedCount = Constant.selectedFiles.size - previousCount
            val totalCount = Constant.selectedFiles.size

            Log.d("FinalSelectedFiles", "Total: $totalCount, Added: $addedCount")
        }
        else if (Constant.Remaining <= 0) {
            Toast.makeText(
                this,
                getString(R.string.max_10_files_allowed),
                Toast.LENGTH_SHORT
            ).show()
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

    private fun checkCameraPermissionAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            openCameraIntent()
        } else {
            // Show rationale if user has denied permission before
            if (cameraPermissionDeniedCount >= 2 && !ActivityCompat.shouldShowRequestPermissionRationale(
                    this,
                    Manifest.permission.CAMERA
                )
            ) {
                showCameraPermissionSettingsDialog()
            } else {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.CAMERA),
                    CAMERA_PERMISSION_REQUEST_CODE
                )
            }
        }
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
                        this,
                        Manifest.permission.CAMERA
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
            .setNegativeButton(getString(R.string.Cancel)) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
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
        Constant.selectedFiles.clear()
        Constant.isAwsUploadedFiles.clear()
        Constant.Remaining = MAX_FILES

        super.onBackPressed()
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

        // Only one audio per event (picked or recorded)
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
            val selectedVideoCount = Constant.selectedFiles.count { it.type == FileType.VIDEO }
            if (selectedVideoCount >= 2) {
                Toast.makeText(
                    this,
                    getString(R.string.only_2_videos_are_allowed),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                if (Constant.selectedFiles.size == 1 || selectedVideoCount == 0) {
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
                getString(R.string.camera_not_available_on_this_device),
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
            if (Constant.selectedFiles.size < MAX_FILES + 1) {
                Constant.selectedFiles.add(FileItem(uri.toString(), type))
            } else {
                Constant.Remaining = 0
            }
            for (item in Constant.selectedFiles) {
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
        showFiles()
    }

    // ---------------------------------------------------------------- voice picker (as HomeWorkCreate)

    private fun hasAudioSelected(): Boolean = Constant.selectedFiles.any { it.type == FileType.AUDIO }

    /** "+" placeholder is item 0, so used slots = size − 1. */
    private fun updateRemainingCount() {
        val usedSlots = Constant.selectedFiles.size - 1
        Constant.Remaining = (MAX_FILES - usedSlots).coerceAtLeast(0)
    }

    /**
     * Picked audio: WAV / M4A / MP3 only, max 3 minutes, copied into the cache as
     * Communication_<time>.<ext> and added as FileType.AUDIO. Upload/send is the existing flow
     * (create → RecipientActivity, edit → isUploadFilesInServer → isUpdateEvent).
     */
    private fun addPickedAudio(uri: Uri) {
        if (!isAllowedAudio(uri)) {
            Toast.makeText(this, getString(R.string.only_wav_m4a_mp3_allowed), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: SecurityException) {
            Log.w("EventAudio", "No persistable permission for $uri", e)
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

            if (Constant.selectedFiles.size < MAX_FILES + 1) {
                Constant.selectedFiles.add(FileItem(outputFile.absolutePath, FileType.AUDIO))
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
                    this@CreateEvent, getString(R.string.failed_to_start_recording), Toast.LENGTH_SHORT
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
            Log.w("EventRecorder", "stop() failed", e)
        }
        mediaRecorder?.release()
        mediaRecorder = null

        recordingFilePath?.let { path ->
            val file = File(path)
            if (file.exists() && file.length() > 0) {
                if (Constant.selectedFiles.size < MAX_FILES + 1) {
                    Constant.selectedFiles.add(FileItem(path, FileType.AUDIO))
                    showFiles()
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

    private fun isUploadFilesInServer(isFileType: String?) {

        if (SELECTED_MENU_ID == M_ATTACHMENTS || SELECTED_MENU_ID == M_HOMEWORK || SELECTED_MENU_ID == M_SCHOOL_CLASS_EVENTS || SELECTED_MENU_ID == M_ASSIGNMENT || SELECTED_MENU_ID == M_NOTICEBOARD) {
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

            else -> { // the files are optional
                ProgressDialogHelper.dismiss()
                isUpdateEvent()
            }
        }
    }

    private fun isFileUploadInAws(
        isFileType: String?,
        totalTasks: Int,
        onTaskComplete: () -> Unit
    ) {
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

        val isCountryId = SharedPreference.getCountryId(this)
        if (Constant.selectedFiles.isEmpty()) {
            if (isVideoSelectedArrayList.isEmpty()) {
                ProgressDialogHelper.dismiss()
                isUpdateEvent()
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
                                    onTaskComplete()

                                    if (isTotalSelectedItem == Constant.isAwsUploadedFiles.size) {
                                        ProgressDialogHelper.dismiss()
                                        isUpdateEvent()
                                    } else {
                                        if (isAwsUploadingFile.size == isSelectedFileCount) {
                                            videoUploading(totalTasks, onTaskComplete)
                                        }
                                    }
                                }

                                override fun onUploadError(error: String?) {
                                    Log.d("isUploadIssue", error.toString())
                                    onUpdateFailed(message = null)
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
            isUpdateEvent()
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
                isUpdateEvent()
            }
        }
    }

    override fun onFailure(errorMessage: String?) {
        runOnUiThread {
            Log.e("VimeoUploadError", errorMessage ?: "Unknown error")
            onUpdateFailed(message = null)
        }
    }

    /** The event could not be changed: the files are back in the list, for another try. */
    private fun onUpdateFailed(message: String?) {
        if (!isUploading) return // one message, also when more files failed
        isUploading = false
        ProgressDialogHelper.dismiss()
        restoreFiles()
        EventPopups.failed(this, message, onOk = {})
    }

    private fun restoreFiles() {
        Constant.selectedFiles.clear()
        Constant.selectedFiles.addAll(ownFiles)
        showFiles()
    }

    private fun showEditedEvent(event: SchoolEventItem) {
        editedEvent = event
        binding.lblHistory.isVisible = false
        binding.lblNext.setText(R.string.update_event)
        binding.imgNext.isVisible = false
        binding.edtVenue.setText(event.venue)
        binding.fields.edtTitle.setText(event.title)
        binding.fields.edtDescription.setText(event.description)
        event.day?.let { startDay = it }
        timeOf(event)?.let { startTime = it }
        showStart()
        chooseFirstCategory()
        startFileList()
        Constant.selectedFiles.addAll(event.files)
    }

    private fun timeOf(event: SchoolEventItem): LocalTime? = try {
        event.time?.let {
            val format = DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(API_TIME)
            LocalTime.parse(it.trim(), format.toFormatter(Locale.ENGLISH))
        }
    } catch (_: DateTimeParseException) {
        null
    }

    private fun goNext() {
        val isFilled = binding.fields.isFilled()
        val venue = binding.edtVenue.text.trim().toString()
        showVenueError(venue.isEmpty())
        showCategoryError(category == null)
        if (venue.isEmpty()) binding.edtVenue.requestFocus() // the first field of the page
        val category = category
        if (!isFilled || venue.isEmpty() || category == null) return

        if (editedEvent != null) {
            EventPopups.confirmUpdate(this) {
                ownFiles = Constant.selectedFiles.toList()
                isUploading = true
                ProgressDialogHelper.show(this)
                isUploadFilesInServer(Constant.file_)
            }
            return
        }
        val event = EventDetails(
            txtLocation = venue,
            txtTitle = binding.fields.edtTitle.text.trim().toString(),
            txtDesc = binding.fields.edtDescription.text.trim().toString(),
            txtStartDate = apiDate(),
            txtStartTime = apiTime(),
            isCategory = category.id
        )
        startActivity(Intent(this, RecipientActivity::class.java).putExtra(Constant.event_data, event))
    }

    private fun isUpdateEvent() {
        Constant.showLoading(this)
        val filePathArray = JsonArray()
        for (file in Constant.isAwsUploadedFiles) {
            filePathArray.add(JsonObject().apply {
                addProperty(APIKeyNames.url, file.isFileUrl)
                addProperty(APIKeyNames.type, file.isFileType)
            })
        }
        val jsonObject = JsonObject().apply {
            addProperty(APIKeyNames.id, editedEvent?.id)
            addProperty(APIKeyNames.title, binding.fields.edtTitle.text.trim().toString())
            addProperty(APIKeyNames.description, binding.fields.edtDescription.text.trim().toString())
            addProperty(APIKeyNames.iframe, "")
            addProperty(APIKeyNames.file_size, "")
            addProperty(APIKeyNames.thumbnail, "")
            addProperty(APIKeyNames.event_date, apiDate())
            addProperty(APIKeyNames.event_time, apiTime())
            addProperty(APIKeyNames.category, category?.id)
            addProperty(APIKeyNames.venue, binding.edtVenue.text.trim().toString())
            add(APIKeyNames.file_path, filePathArray)
        }
        appViewModel?.isEventUpdate(accessToken, jsonObject, this)
    }

    override fun onPause() {
        super.onPause()
        if (!isUploading) ownFiles = Constant.selectedFiles.toList()
    }

    override fun onResume() {
        super.onResume()
        if (isUploading) return
        val edited = intent.getStringExtra(Constant.event_data)
        if (Constant.isClickEdit && !edited.isNullOrEmpty()) {
            Constant.isClickEdit = false
            showEditedEvent(Gson().fromJson(edited, SchoolEventItem::class.java))
        } else if (ownFiles.isNotEmpty() && Constant.selectedFiles.firstOrNull() != placeholder) {
            restoreFiles()
        }
        showFiles()
    }
}
