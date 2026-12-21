package com.vs.schoolmessenger.School.PrincipalRequest

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.provider.Settings
import android.text.Editable
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.AWS.AwsUploadingPreSigned
import com.vs.schoolmessenger.AWS.UploadCallback
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.CommonScreens.ImagePickingAdapter
import com.vs.schoolmessenger.CommonScreens.OnImageClickListener
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestItem
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestFormat
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestKeys
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestStyle
import com.vs.schoolmessenger.Utils.AwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ProgressDialogHelper
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.PrincipalRequestActionTakenBinding
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Principal Request: Action taken for a parent concern.
 *
 * Existing API, no change: admin/api/parent-concern/action-Taken (App.isActionTakenConcern)
 *   { concern_id, action: "action_taken", action_taken, action_file_path: [{ url, type }], student_id }
 *
 * Attachments work like SchoolRaiseConcern/ActionTakenActivity (same grid, bottom sheet, preview
 * and presigned AWS upload), with files uploaded one after another.
 */
class PrincipalRequestActionTaken : BaseActivity<PrincipalRequestActionTakenBinding>(), OnImageClickListener {

    override fun getViewBinding(): PrincipalRequestActionTakenBinding =
        PrincipalRequestActionTakenBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var isStaffDetails: StaffDetails? = null
    private var isAccessToken: String? = null

    // From request_details of the concern (list item passed by the previous screen)
    private var concernId: String? = null
    private var studentId: String? = null

    private var mAdapter: ImagePickingAdapter? = null
    private val uploader = AwsUploadingPreSigned()
    private val uploadedFiles = mutableListOf<AwsUploadedFiles>()

    private var pickImagesLauncher: ActivityResultLauncher<PickVisualMediaRequest>? = null
    private var pickDocumentsLauncher: ActivityResultLauncher<Array<String>>? = null
    private var takePictureLauncher: ActivityResultLauncher<Uri>? = null
    private var cameraPermissionLauncher: ActivityResultLauncher<String>? = null
    private var cameraImageFile: File? = null
    private var cameraPermissionDeniedCount = 0

    // SELECTED_MENU_ID picks the AWS bucket folder; put back the caller's value when leaving
    private var previousMenuId: Int? = null
    private var isSubmitting = false

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }

        val item = intent.getStringExtra(PrincipalRequestKeys.EXTRA_REQUEST_JSON)?.let {
            try {
                Gson().fromJson(it, PrincipalRequestItem::class.java)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
        if (item == null) {
            finish()
            return
        }
        val concern = item.parentConcern()
        concernId = concern?.id ?: item.id
        studentId = concern?.student_id

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        isStaffDetails = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffDetails?.access_token

        // Same AWS folder as the raise concern action taken (raiseconcern/<school>/<date>)
        previousMenuId = Constant.SELECTED_MENU_ID
        Constant.SELECTED_MENU_ID = Constant.M_RAISECONCERN

        bindHeader(item)
        bindSummary(item)
        bindForm()
        setupAttachments()

        appViewModel!!.isActionTakenConcern?.observe(this) { response ->
            // Only the answer to this screen's submit
            if (!isSubmitting) return@observe
            setBusy(false)
            if (response?.status == true) {
                clearAttachmentState()
                setResult(
                    Activity.RESULT_OK,
                    Intent().putExtra(PrincipalRequestKeys.EXTRA_RESULT_MESSAGE, response.message)
                )
                finish()
            } else {
                toast(response?.message?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.Something_went_wrong_Please_try_again))
            }
        }
    }

    // ---------------- header / summary ----------------

    private fun bindHeader(item: PrincipalRequestItem) {
        binding.toolbarLayout.lblParentToolBar.setText(R.string.pr_step_action_taken)
        // Subtitle: who raised the concern (no request id)
        val by = item.requested_by.orEmpty()
        binding.toolbarLayout.lblSchoolName.visibility = if (by.isBlank()) View.GONE else View.VISIBLE
        binding.toolbarLayout.lblSchoolName.text = by
    }

    private fun bindSummary(item: PrincipalRequestItem) {
        val type = PrincipalRequestStyle.type(item.request_type)
        val concern = item.parentConcern()

        binding.lytSummaryIcon.background = PrincipalRequestStyle.rounded(this, type.tint, 12f)
        binding.imgSummaryIcon.setImageResource(type.icon)
        PrincipalRequestStyle.tint(binding.imgSummaryIcon, type.ink)

        binding.lblSummaryName.text = item.requested_by.orEmpty()
        PrincipalRequestStyle.bindStatusPill(
            binding.lblSummaryStatus, binding.viewSummaryDot, item.status_key,
            item.status?.takeIf { it.isNotBlank() }
                ?: PrincipalRequestStyle.statusLabel(this, item.status_key, item.status),
            12f
        )

        // "Fee Related Query · LKG - flower"
        val sub = listOf(concern?.type_name.orEmpty(), item.sub_title.orEmpty())
            .filter { it.isNotBlank() }.distinct().joinToString(" · ")
        binding.lblSummarySub.text = sub
        binding.lblSummarySub.visibility = if (sub.isBlank()) View.GONE else View.VISIBLE

        val description = concern?.description.orEmpty().trim()
        binding.lblSummaryLine.text = description
        binding.lblSummaryLine.visibility = if (description.isEmpty()) View.GONE else View.VISIBLE

        val raised = PrincipalRequestFormat.dateTime(concern?.raised_on ?: item.requested_on)
        binding.lblSummaryRaised.text = getString(R.string.pr_raised, raised)
        binding.lblSummaryRaised.visibility = if (raised.isBlank()) View.GONE else View.VISIBLE
    }

    // ---------------- form ----------------

    private fun bindForm() {
        // "ACTION TAKEN *" with a red asterisk
        val label = SpannableStringBuilder(getString(R.string.pr_step_action_taken)).append(" ")
        val start = label.length
        label.append("*")
        label.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color.pr_reject_text)),
            start, label.length, SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        binding.lblActionLabel.text = label

        binding.edtActionTaken.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = updateSubmitState()
        })

        binding.btnCancel.setOnClickListener { onBackPressed() }
        binding.btnSubmit.setOnClickListener { onSubmitClicked() }
        updateSubmitState()
    }

    private fun description(): String = binding.edtActionTaken.text?.toString()?.trim().orEmpty()

    // Submit looks disabled until something is typed (design)
    private fun updateSubmitState() {
        if (isSubmitting) return
        binding.btnSubmit.alpha = if (description().isEmpty()) 0.45f else 1f
    }

    private fun setBusy(busy: Boolean) {
        isSubmitting = busy
        binding.btnSubmit.setText(if (busy) R.string.pr_submitting else R.string.submit)
        binding.btnSubmit.alpha = if (busy) 0.7f else 1f
        binding.btnCancel.isEnabled = !busy
        binding.edtActionTaken.isEnabled = !busy
        binding.rcyImages.isEnabled = !busy
        if (!busy) updateSubmitState()
    }

    private fun onSubmitClicked() {
        if (isSubmitting) return
        if (description().isEmpty()) {
            toast(getString(R.string.please_describe_the_action_taken))
            return
        }
        if (concernId.isNullOrBlank() || studentId.isNullOrBlank() || isAccessToken.isNullOrBlank()) {
            toast(getString(R.string.missing_concern_details_please_go_back_and_try_again))
            return
        }
        setBusy(true)
        uploadAttachments()
    }

    // ---------------- attachments (existing design) ----------------

    private fun setupAttachments() {
        pickImagesLauncher = registerForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(MAX_FILES)
        ) { uris -> addFiles(uris) { FileType.IMAGE } }

        pickDocumentsLauncher = registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) { uris -> addFiles(uris) { uri -> documentType(uri) } }

        takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            val file = cameraImageFile
            if (saved && file != null && file.exists() && file.length() > 0) {
                addFiles(listOf(Uri.fromFile(file))) { FileType.IMAGE }
            } else if (saved) {
                toast(getString(R.string.camera_image_file_not_found))
            }
        }

        cameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                openCamera()
            } else {
                cameraPermissionDeniedCount++
                if (!ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)) {
                    showCameraPermissionSettingsDialog()
                } else {
                    toast(getString(R.string.camera_permission_is_required))
                }
            }
        }

        // Grid of ImagePickingAdapter: position 0 = "add" tile, preview / delete in the adapter.
        // The adapter's preview reads Constant.selectedFiles, so the list must be that one.
        Constant.selectedFiles.clear()
        Constant.isAwsUploadedFiles.clear()
        Constant.Remaining = MAX_FILES
        renderDrawableToCacheFile(R.drawable.attachment_with_bg)?.let {
            Constant.selectedFiles.add(FileItem(it, FileType.IMAGE))
        }
        mAdapter = ImagePickingAdapter(this, Constant.selectedFiles, this)
        binding.rcyImages.layoutManager = GridLayoutManager(this, 3)
        binding.rcyImages.adapter = mAdapter
    }

    private fun attachedCount(): Int = (Constant.selectedFiles.size - 1).coerceAtLeast(0)

    private fun remaining(): Int = (MAX_FILES - attachedCount()).coerceAtLeast(0)

    private fun addFiles(uris: List<Uri>, typeOf: (Uri) -> FileType) {
        if (uris.isEmpty()) return
        val free = remaining()
        if (uris.size > free) toast(getString(R.string.pr_max_files, MAX_FILES))
        uris.take(free).forEach { uri ->
            Constant.selectedFiles.add(FileItem(uri.toString(), typeOf(uri)))
        }
        Constant.Remaining = remaining()
        mAdapter?.notifyDataSetChanged()
    }

    private fun documentType(uri: Uri): FileType {
        val mime = contentResolver.getType(uri).orEmpty()
        val name = getFileName(uri)
        return when {
            mime == "application/pdf" || name.endsWith(".pdf", true) -> FileType.PDF
            mime == "application/msword" ||
                    mime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ||
                    name.endsWith(".doc", true) || name.endsWith(".docx", true) -> FileType.DOC

            mime == "application/vnd.ms-excel" ||
                    mime == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" ||
                    name.endsWith(".xls", true) || name.endsWith(".xlsx", true) -> FileType.EXCEL

            mime == "application/vnd.ms-powerpoint" ||
                    mime == "application/vnd.openxmlformats-officedocument.presentationml.presentation" ||
                    name.endsWith(".ppt", true) || name.endsWith(".pptx", true) -> FileType.PPT

            mime == "text/plain" || name.endsWith(".txt", true) -> FileType.TXT
            mime.startsWith("image/") -> FileType.IMAGE
            else -> FileType.OTHER
        }
    }

    private fun getFileName(uri: Uri): String {
        var name: String? = null
        if (uri.scheme.equals("content", ignoreCase = true)) {
            try {
                contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index != -1) name = cursor.getString(index)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return name ?: uri.lastPathSegment?.substringAfterLast("/").orEmpty()
    }

    override fun onImageClick(position: Int) {
        if (position == 0 && !isSubmitting) showBottomDialog()
    }

    // Same bottom sheet as ActionTakenActivity: Gallery / Camera / Document
    private fun showBottomDialog() {
        if (remaining() <= 0) {
            toast(getString(R.string.pr_max_files, MAX_FILES))
            return
        }
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.filepick_bottom_sheet)

        dialog.findViewById<RelativeLayout>(R.id.rlaGallery).setOnClickListener {
            pickImagesLauncher?.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            dialog.dismiss()
        }
        dialog.findViewById<RelativeLayout>(R.id.rlaCamera).setOnClickListener {
            checkCameraPermissionAndOpenCamera()
            dialog.dismiss()
        }
        dialog.findViewById<RelativeLayout>(R.id.rlaVideo).setOnClickListener {
            pickDocumentsLauncher?.launch(Constant.mimeTypes)
            dialog.dismiss()
        }
        dialog.findViewById<RelativeLayout>(R.id.rlaVideoPick).visibility = View.GONE

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.BOTTOM)
            setWindowAnimations(R.style.PopupAnimation)
        }
        dialog.show()
    }

    private fun checkCameraPermissionAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        } else if (cameraPermissionDeniedCount >= 2 &&
            !ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)
        ) {
            showCameraPermissionSettingsDialog()
        } else {
            cameraPermissionLauncher?.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openCamera() {
        val file = try {
            val stamp = SimpleDateFormat(Constant.yyyyMMdd_HHmmss, Locale.getDefault()).format(Date())
            val dir = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: cacheDir
            File.createTempFile("${Constant.IMG_}${stamp}_", Constant.jpg, dir)
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
        if (file == null) {
            toast(getString(R.string.could_not_create_file_for_photo))
            return
        }
        cameraImageFile = file
        try {
            val uri = FileProvider.getUriForFile(this, "${applicationContext.packageName}.fileprovider", file)
            takePictureLauncher?.launch(uri)
        } catch (e: Exception) {
            e.printStackTrace()
            toast(getString(R.string.camera_not_available_on_this_device))
        }
    }

    private fun showCameraPermissionSettingsDialog() {
        AlertDialog.Builder(this).setTitle(getString(R.string.permission_required))
            .setMessage(getString(R.string.camera_permission_is_permanently_denied_please_enable_it_from_app_settings))
            .setCancelable(false)
            .setPositiveButton(getString(R.string.go_to_settings)) { _, _ ->
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                })
            }
            .setNegativeButton(getString(R.string.Cancel)) { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun renderDrawableToCacheFile(drawableResId: Int): String? {
        return try {
            val drawable = ContextCompat.getDrawable(this, drawableResId) ?: return null
            val bitmap = if (drawable is BitmapDrawable) {
                drawable.bitmap
            } else {
                val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1
                val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bmp
            }
            val file = File(cacheDir, "attachment_placeholder_${System.currentTimeMillis()}.png")
            file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ---------------- upload + submit ----------------

    private fun uploadAttachments() {
        uploadedFiles.clear()
        // Copy of the picked files (index 0 is the add tile); the grid list is not changed
        val picked = Constant.selectedFiles.drop(1).toList()
        if (picked.isEmpty()) {
            callActionTakenApi()
            return
        }

        ProgressDialogHelper.show(this)
        val totalSteps = picked.size * 2   // compress + upload per file
        var doneSteps = 0
        val step: () -> Unit = {
            doneSteps++
            ProgressDialogHelper.updateProgress((doneSteps * 100) / totalSteps)
        }

        val outputDir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CompressedOutput")
        outputDir.mkdirs()
        val ready = mutableListOf<FileItem>()
        var failed = false

        Constant.compressImageFilesOnly(
            context = this,
            files = picked,
            outputDir = outputDir.absolutePath,
            format = Bitmap.CompressFormat.JPEG,
            quality = 80,
            maxWidth = 1280,
            maxHeight = 1280,
            onEachProcessed = { original, outputPath, success ->
                // background thread
                if (success && outputPath != null) ready.add(FileItem(outputPath, original.type)) else failed = true
                runOnUiThread(step)
            },
            onComplete = {
                // main thread
                if (failed || ready.size != picked.size) uploadFailed() else uploadNext(ready, 0, step)
            }
        )
    }

    // One file at a time; any error stops and lets the user retry
    private fun uploadNext(files: List<FileItem>, index: Int, step: () -> Unit) {
        if (isFinishing || isDestroyed) return
        if (index >= files.size) {
            ProgressDialogHelper.dismiss()
            callActionTakenApi()
            return
        }
        val file = files[index]
        uploader.getPreSignedUrl(
            file.path,
            isStaffDetails?.school_id,
            Constant.IMAGE,
            this,
            SharedPreference.getCountryId(this),
            false,
            object : UploadCallback {
                override fun onUploadSuccess(response: String?, isFileUploaded: String?) {
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        if (isFileUploaded.isNullOrBlank()) {
                            uploadFailed()
                        } else {
                            uploadedFiles.add(AwsUploadedFiles(isFileUrl = isFileUploaded, isFileType = file.type.name))
                            step()
                            uploadNext(files, index + 1, step)
                        }
                    }
                }

                override fun onUploadError(error: String?) {
                    runOnUiThread { if (!isFinishing && !isDestroyed) uploadFailed() }
                }
            }
        )
    }

    private fun uploadFailed() {
        ProgressDialogHelper.dismiss()
        uploadedFiles.clear()
        setBusy(false)
        toast(getString(R.string.pr_upload_failed))
    }

    private fun callActionTakenApi() {
        val filePathArray = JsonArray()
        uploadedFiles.forEach { file ->
            filePathArray.add(JsonObject().apply {
                addProperty("url", file.isFileUrl)
                addProperty("type", file.isFileType)
            })
        }
        val body = JsonObject().apply {
            addProperty("concern_id", concernId)                      // request_details.id
            addProperty("action", PrincipalRequestKeys.CONCERN_ACTION_TAKEN)
            addProperty("action_taken", description())
            add("action_file_path", filePathArray)
            addProperty("student_id", studentId)                      // request_details.student_id
        }
        appViewModel!!.isActionTakenConcern(isAccessToken!!, body, this)
    }

    // ---------------- leave ----------------

    private fun clearAttachmentState() {
        Constant.selectedFiles.clear()
        Constant.isAwsUploadedFiles.clear()
        Constant.Remaining = MAX_FILES
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onBackPressed() {
        if (isSubmitting) return
        super.onBackPressed()
    }

    override fun onDestroy() {
        if (isSubmitting) ProgressDialogHelper.dismiss()
        if (isFinishing) {
            previousMenuId?.let {
                clearAttachmentState()
                Constant.SELECTED_MENU_ID = it
            }
        }
        super.onDestroy()
    }

    companion object {
        private const val MAX_FILES = 10
    }
}
