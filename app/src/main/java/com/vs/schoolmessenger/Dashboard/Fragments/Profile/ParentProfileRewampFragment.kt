package com.vs.schoolmessenger.Dashboard.Fragments.Profile

import com.vs.schoolmessenger.Utils.AppColors

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Activity.RESULT_OK
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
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
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.AWS.AwsUploadingPreSigned
import com.vs.schoolmessenger.AWS.UploadCallback
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.ChildDetails
import com.vs.schoolmessenger.CommonScreens.OnImageClickListener
import com.vs.schoolmessenger.Dashboard.Fragments.Model.ProfileField
import com.vs.schoolmessenger.Dashboard.Fragments.Model.ProfileItem
import com.vs.schoolmessenger.Dashboard.Fragments.Profile.Listener.DocumentClickListener
import com.vs.schoolmessenger.Parent.Assignment.MyAssignmentSubmission.MyAssignmentSubmit
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.AwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.Constant.M_ASSIGNMENT
import com.vs.schoolmessenger.Utils.Constant.M_ATTACHMENTS
import com.vs.schoolmessenger.Utils.Constant.M_HOMEWORK
import com.vs.schoolmessenger.Utils.Constant.M_LSRW
import com.vs.schoolmessenger.Utils.Constant.M_NOTICEBOARD
import com.vs.schoolmessenger.Utils.Constant.M_SCHOOL_CLASS_EVENTS
import com.vs.schoolmessenger.Utils.Constant.SELECTED_MENU_ID
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ProgressDialogHelper
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.ProfileFragmentBinding
import com.vs.schoolmessenger.util.VimeoVideoUpload
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ParentProfileRewampFragment : Fragment(), View.OnClickListener, DocumentClickListener,
    OnImageClickListener, VimeoVideoUpload.UploadCompletionListener {

    private lateinit var binding: ProfileFragmentBinding
    private lateinit var appViewModel: App
    private var isAccessToken: String? = null
    private var isChildDetails: ChildDetails? = null
    private var originalData: List<Map<String, List<ProfileField>>> = emptyList()
    private var adapter: ProfileRewampFragmentAdapter? = null
    val isVideoSelectedArrayList = mutableListOf<FileItem>()
    var isAwsUploadingPreSigned: AwsUploadingPreSigned? = null
    private var cameraPermissionDeniedCount = 0

    private var pickImagesLauncher: ActivityResultLauncher<PickVisualMediaRequest>? = null

    private lateinit var singleImageLauncher: ActivityResultLauncher<PickVisualMediaRequest>

    private var pickVideoLauncher: ActivityResultLauncher<PickVisualMediaRequest>? = null


    companion object {
        private const val PICK_DOCUMENT_REQUEST = 1003
        private const val PICK_IMAGE_REQUEST = 1001
        internal const val CAMERA_IMAGE_REQUEST = 1004
        private const val MAX_FILES = 10
    }

    private var cameraImageFilePath: String? = null
    private val CAMERA_PERMISSION_REQUEST_CODE = 200
    private var mAdapter: ProfileImagePickingAdapter? = null
    var isTotalSelectedItem = 0
    private var pendingChangedData: JsonObject? = null
    private var profilePhotoFileItem: FileItem? = null
    private var currentEditMode = ""

    private var isEditMode = false

    private var currentPhotoUrl: String? = null


    private var lastUploadedPhotoUrl: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {

        binding = ProfileFragmentBinding.inflate(layoutInflater)
        isChildDetails = SharedPreference.getChildDetails(requireContext())
        bindProfileCard()
        isAccessToken = isChildDetails?.access_token

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel.init()

        binding.btnEditProfile.visibility = View.VISIBLE
        isAwsUploadingPreSigned = AwsUploadingPreSigned()
        fetchProfileData()

        pickImagesLauncher =
            registerForActivityResult(
                ActivityResultContracts.PickMultipleVisualMedia(Constant.isFilesAllow)
            ) { uris ->

                if (uris.isEmpty()) return@registerForActivityResult

                if (uris.size > Constant.isFilesAllow) {
                    Toast.makeText(requireActivity(), "Maximum 10 images allowed", Toast.LENGTH_SHORT).show()
                }

                val limitedUris = uris.take(Constant.isFilesAllow)

                handleSelectedImages(limitedUris, Constant.IMAGE)
            }

        singleImageLauncher =
            registerForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri ->

                if (uri != null) {
                    handleSelectedImages(listOf(uri), Constant.IMAGE)
                }

            }

        pickVideoLauncher =
            registerForActivityResult(
                ActivityResultContracts.PickMultipleVisualMedia(Constant.isVideoAllow)
            ) { uris ->

                if (uris.isEmpty()) return@registerForActivityResult

                if (uris.size > Constant.isVideoAllow) {
                    Toast.makeText(requireActivity(), "Only 2 videos allowed", Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }

                handleSelectedImages(uris, Constant.VIDEO)
            }

        binding.btnupdateprofile.setOnClickListener(this)
        binding.imgEdit.setOnClickListener(this)
        binding.btnEditProfile.setOnClickListener { toggleEditMode() }
        binding.recyclerview.layoutManager = LinearLayoutManager(requireContext())

        appViewModel.isParentprofilelist?.observe(viewLifecycleOwner) { response ->
            Constant.hideLoading(requireActivity())
            if (response?.status == true && !response.data.isNullOrEmpty()) {
                val items = mutableListOf<ProfileItem>()
                originalData = response.data.map { section ->
                    section.mapValues { entry ->
                        entry.value.map { field ->
                            field.copy(originalValue = field.value)
                        }
                    }
                }

                var photoUrl: String? = null
                response.data.forEach { sectionMap ->
                    sectionMap.forEach { (sectionName, fields) ->
                        items.add(ProfileItem.Header(sectionName))
                        fields.forEach { field ->
                            items.add(ProfileItem.Field(field))

                            if (sectionName.equals(
                                    "PhotoPath", ignoreCase = true
                                ) && field.node.equals("photoPath", ignoreCase = true)
                            ) {
                                photoUrl = field.value
                            }
                        }
                    }
                }

                currentPhotoUrl = photoUrl

                adapter =
                    ProfileRewampFragmentAdapter(items, requireContext(), this, binding.rcyImages)
                binding.recyclerview.adapter = adapter
                binding.recyclerview.visibility = View.VISIBLE
                binding.lytNoDataFound.visibility = View.GONE


                adapter?.setEditMode(isEditMode)

                val defaultProfileRes = R.drawable.default_profile
                if (!photoUrl.isNullOrEmpty()) {
                    Glide.with(this).load(photoUrl).placeholder(defaultProfileRes)
                        .error(defaultProfileRes).into(binding.imgProfile)
                } else {
                    Glide.with(this).load(defaultProfileRes).into(binding.imgProfile)
                }
            } else {
                binding.recyclerview.visibility = View.GONE
                binding.lytNoDataFound.visibility = View.VISIBLE
            }
        }

        appViewModel.ispresubmission?.observe(viewLifecycleOwner) { response ->
            if (response != null) {
                if (response.status) {
                    showDataValidation(
                        resources.getString(R.string.success), response.message, requireActivity()
                    )

                    refreshOriginalDataFromAdapter()

                    if (lastUploadedPhotoUrl != null) {
                        currentPhotoUrl = lastUploadedPhotoUrl
                        lastUploadedPhotoUrl = null
                        val defaultProfileRes = R.drawable.default_profile
                        Glide.with(this).load(currentPhotoUrl).placeholder(defaultProfileRes)
                            .error(defaultProfileRes).into(binding.imgProfile)
                    }

                    exitEditMode(revertChanges = false)
                } else {
                    showDataValidation(
                        resources.getString(R.string.Oops), response.message, requireActivity()
                    )
                }
                pendingChangedData = null
            }
        }

        binding.rcyImages.layoutManager = GridLayoutManager(requireContext(), 2)
        mAdapter = ProfileImagePickingAdapter(requireContext(), Constant.selectedFiles!!, this)
        binding.rcyImages.adapter = mAdapter
        binding.rcyImages.visibility = View.GONE
        return binding.root
    }

    private fun handleSelectedImages(uris: List<Uri>, fileType: String) {

        if (uris.isEmpty()) return


        if (currentEditMode == "profile_photo") {

            uris.firstOrNull()?.let { uri ->
                profilePhotoFileItem = FileItem(uri.toString(), FileType.IMAGE)

                val defaultProfileRes = R.drawable.default_profile

                Glide.with(requireContext())
                    .load(uri)
                    .placeholder(defaultProfileRes)
                    .error(defaultProfileRes)
                    .into(binding.imgProfile)
            }

            currentEditMode = ""
            return
        }


        val remaining = MAX_FILES - Constant.selectedFiles.size

        if (remaining <= 0) {
            Toast.makeText(
                requireContext(),
                "Maximum $MAX_FILES files allowed",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val finalFiles = uris.take(remaining)

        finalFiles.forEach { uri ->

            val mimeType = requireActivity().contentResolver.getType(uri)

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

            Constant.selectedFiles.add(
                FileItem(uri.toString(), type)
            )

            Log.d("SelectedFile", "URI: $uri, Type: $type")
        }


        if (uris.size > remaining) {
            Toast.makeText(
                requireContext(),
                "Only $remaining files added (Max $MAX_FILES)",
                Toast.LENGTH_SHORT
            ).show()
        }

        mAdapter?.notifyDataSetChanged()

        Log.d("FinalSelectedFiles", "Total: ${Constant.selectedFiles.size}")
    }

    private fun fetchProfileData() {
        appViewModel.isParentprofilelist(isAccessToken!!, requireActivity())
        Constant.showLoading(requireActivity())
    }


    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.btnupdateprofile -> isUpdateProfile()
            R.id.imgEdit -> {
                currentEditMode = "profile_photo"
                showBottomDialog()
            }
        }
    }

    private fun toggleEditMode() {
        if (isEditMode) {
            exitEditMode(revertChanges = true)
        } else {
            enterEditMode()
        }
    }

    private fun enterEditMode() {
        isEditMode = true
        binding.btnEditProfile.text = getString(R.string.back_to_profile)
        binding.imgEdit.visibility = View.VISIBLE
        binding.btnupdateprofile.visibility = View.VISIBLE
        adapter?.setEditMode(true)
    }


    private fun exitEditMode(revertChanges: Boolean) {
        if (revertChanges) {
            revertFieldChanges()
            restoreOriginalPhoto()
        }

        Constant.selectedFiles.clear()
        isVideoSelectedArrayList.clear()
        Constant.isAwsUploadedFiles.clear()
        profilePhotoFileItem = null
        pendingChangedData = null
        currentEditMode = ""

        binding.rcyImages.visibility = View.GONE
        mAdapter?.notifyDataSetChanged()

        isEditMode = false
        binding.btnEditProfile.text = getString(R.string.request_for_edit)
        binding.imgEdit.visibility = View.GONE
        binding.btnupdateprofile.visibility = View.GONE

        adapter?.setEditMode(false)
    }

    private fun revertFieldChanges() {
        for (section in originalData) {
            for ((_, originalFields) in section) {
                for (original in originalFields) {
                    val current = adapter?.getUpdatedField(original.node)
                    if (current != null) {
                        current.value = original.originalValue
                    }
                }
            }
        }
    }

    private fun restoreOriginalPhoto() {
        val defaultProfileRes = R.drawable.default_profile
        if (!currentPhotoUrl.isNullOrEmpty()) {
            Glide.with(this).load(currentPhotoUrl).placeholder(defaultProfileRes)
                .error(defaultProfileRes).into(binding.imgProfile)
        } else {
            Glide.with(this).load(defaultProfileRes).into(binding.imgProfile)
        }
    }

    private fun refreshOriginalDataFromAdapter() {
        val currentFieldsByNode = adapter?.getAllFields()?.associateBy { it.node } ?: return
        originalData = originalData.map { section ->
            section.mapValues { (_, fields) ->
                fields.map { original ->
                    val current = currentFieldsByNode[original.node]
                    original.copy(originalValue = current?.value ?: original.originalValue)
                }
            }
        }
    }

    private fun isUpdateProfile() {
        val changedData = JsonObject()
        for (section in originalData) {
            for ((_, originalFields) in section) {
                for (original in originalFields) {
                    val current = adapter?.getUpdatedField(original.node)
                    if (current != null && current.value != original.originalValue) {
                        changedData.addProperty(current.node, current.value ?: "")
                    }
                }
            }
        }

        pendingChangedData = if (changedData.entrySet().isEmpty()) null else changedData
        if (pendingChangedData == null && profilePhotoFileItem == null && Constant.selectedFiles.isEmpty()) {
            showDataValidation(
                getString(R.string.Oops), getString(R.string.no_changes_detected), requireActivity()
            )
            return
        }

        if (Constant.selectedFiles.isEmpty()) {
            val textPayload = JsonObject()
            pendingChangedData?.entrySet()?.forEach { entry ->
                textPayload.addProperty(entry.key, entry.value.asString)
            }
            if (profilePhotoFileItem == null) {
                Log.d("UpdatePayload", textPayload.toString())
                appViewModel.ispresubmission(isAccessToken!!, textPayload, requireActivity())
            } else {
                uploadProfilePhoto { url ->
                    ProgressDialogHelper.dismiss()
                    if (url != null) {
                        textPayload.addProperty("photoPath", url)
                        lastUploadedPhotoUrl = url
                    } else {
                        showDataValidation(
                            getString(R.string.Oops),
                            getString(R.string.profile_photo_upload_failed),
                            requireActivity()
                        )
                        if (textPayload.entrySet().isEmpty()) return@uploadProfilePhoto
                    }
                    Log.d("UpdatePayload", textPayload.toString())
                    appViewModel.ispresubmission(isAccessToken!!, textPayload, requireActivity())
                    profilePhotoFileItem = null
                }
                ProgressDialogHelper.show(requireContext())
            }
        } else {
            ProgressDialogHelper.show(requireContext())
            isUploadFilesInServer("Documents")
        }
    }

    private fun onAllUploadsComplete() {
        val documentsArray = JsonArray()
        // Map Constant.isAwsUploadedFiles to the required document format
        Constant.isAwsUploadedFiles.forEach { file ->
            val fileName = file.originalFileName?.takeIf { it.isNotBlank() }
                ?: file.isFileUrl.substringAfterLast("/")
            val documentObject = JsonObject().apply {
                addProperty("documentName", fileName)
                addProperty("documentPath", file.isFileUrl)
                addProperty("documentDisplayName", fileName)
            }
            documentsArray.add(documentObject)
        }

        val payload = JsonObject()
        pendingChangedData?.entrySet()?.forEach { entry ->
            payload.addProperty(entry.key, entry.value.asString)
        }
        if (documentsArray.size() > 0) {
            payload.add("documents", documentsArray)
        }
        if (profilePhotoFileItem != null) {
            uploadProfilePhoto { url ->
                ProgressDialogHelper.dismiss()
                if (url != null) {
                    payload.addProperty("photoPath", url)
                    lastUploadedPhotoUrl = url
                } else {
                    showDataValidation(
                        getString(R.string.Oops),
                        getString(R.string.profile_photo_upload_failed),
                        requireActivity()
                    )
                }
                if (payload.entrySet().isEmpty()) return@uploadProfilePhoto
                Log.d("UpdatePayload", payload.toString())
                appViewModel.ispresubmission(isAccessToken!!, payload, requireActivity())
                profilePhotoFileItem = null
            }
            ProgressDialogHelper.show(requireContext())
            return
        }
        ProgressDialogHelper.dismiss()
        if (payload.entrySet().isEmpty()) {
            return
        }
        Log.d("UpdatePayload", payload.toString())
        appViewModel.ispresubmission(isAccessToken!!, payload, requireActivity())
    }

    private fun uploadProfilePhoto(onComplete: (String?) -> Unit) {
        val fileItem = profilePhotoFileItem ?: run {
            onComplete(null)
            return
        }
        val outputDir = File(
            requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CompressedOutput"
        )

        Log.d("currentEditMode", currentEditMode.toString())
        outputDir.mkdirs()
        Constant.compressImageFilesOnly(
            context = requireContext(),
            files = listOf(fileItem),
            outputDir = outputDir.absolutePath,
            format = Bitmap.CompressFormat.JPEG,
            quality = 80,
            maxWidth = 1280,
            maxHeight = 1280,
            onEachProcessed = { original, outputPath, success ->
                if (success && outputPath != null) {
                    currentEditMode = "profile_photo"
                    val isCountryId = SharedPreference.getCountryId(requireContext())
                    isAwsUploadingPreSigned?.getPreSignedUrl(
                        outputPath,
                        isChildDetails!!.school_id,
                        currentEditMode,
                        requireActivity(),
                        isCountryId!!,
                        true,
                        object : UploadCallback {
                            override fun onUploadSuccess(
                                response: String?, isFileUploaded: String?
                            ) {
                                File(outputPath).delete()
                                onComplete(isFileUploaded)
                            }

                            override fun onUploadError(error: String?) {
                                File(outputPath).delete()
                                onComplete(null)
                            }
                        })
                } else {
                    onComplete(null)
                }
            },
            onComplete = {
                // Optional for single file
            })
    }

    override fun onDocumentClicked(field: ProfileField, position: Int) {
        currentEditMode = ""
        showBottomDialog()
        mAdapter?.notifyItemChanged(position)
    }

    override fun onImageClick(position: Int) {
//        if (position == 0) {
//            showBottomDialog()
//        }
    }

    private fun showBottomDialog() {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.filepick_bottom_sheet)

        val rlaGallery = dialog.findViewById<RelativeLayout>(R.id.rlaGallery)
        val rlaCamera = dialog.findViewById<RelativeLayout>(R.id.rlaCamera)
        val rlaDocument = dialog.findViewById<RelativeLayout>(R.id.rlaVideo)
        val rlaVoice = dialog.findViewById<RelativeLayout>(R.id.rlaVoice)
        val rlaVideoPick = dialog.findViewById<RelativeLayout>(R.id.rlaVideoPick)

        rlaVoice.visibility = View.GONE
        rlaVideoPick.visibility = View.GONE
        rlaGallery.visibility = View.VISIBLE
        rlaCamera.visibility = View.VISIBLE

        if (currentEditMode == "profile_photo") {
            rlaDocument.visibility = View.GONE
        }

        rlaGallery.setOnClickListener {
            val limit = if (currentEditMode == "profile_photo") 1 else 10
            Constant.isFileLimit = limit
            Log.d("Constant.isFileLimit", Constant.isFileLimit.toString())

            openAlbumSelectActivity(Constant.IMAGE)
            dialog.dismiss()
        }

        rlaVoice.setOnClickListener {
            if (currentEditMode == "profile_photo") {
                currentEditMode = ""
            }
            Constant.isFileLimit = 10
            openAlbumSelectActivity(Constant.AUDIO)
            dialog.dismiss()
        }

        rlaVideoPick.setOnClickListener {
            if (currentEditMode == "profile_photo") {
                currentEditMode = ""
            }
            val selectedVideoCount = Constant.selectedFiles.count { it.type == FileType.VIDEO }
            if (selectedVideoCount >= 2) {
                Toast.makeText(
                    requireContext(),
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
            if (currentEditMode == "profile_photo") {
                currentEditMode = ""
            }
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

    private fun checkCameraPermissionAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            openCameraIntent()
        } else {
            if (cameraPermissionDeniedCount >= 2 && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                showCameraPermissionSettingsDialog()
            } else {
                requestPermissions(
                    arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_REQUEST_CODE
                )
            }
        }
    }

    private fun showCameraPermissionSettingsDialog() {
        AlertDialog.Builder(requireContext()).setTitle(getString(R.string.permission_required))
            .setMessage(getString(R.string.camera_permission_is_permanently_denied_please_enable_it_from_app_settings))
            .setCancelable(false).setPositiveButton(getString(R.string.go_to_settings)) { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${requireContext().packageName}")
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
            if (currentEditMode=="profile_photo") {
                singleImageLauncher.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            }else{
                pickImagesLauncher!!.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            }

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

    private fun openCameraIntent() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(requireActivity().packageManager) != null) {
            val photoFile: File? = try {
                createImageFile()
            } catch (ex: IOException) {
                ex.printStackTrace()
                null
            }

            if (photoFile != null) {
                val photoURI = FileProvider.getUriForFile(
                    requireContext(), "${requireContext().packageName}.fileprovider", photoFile
                )
                cameraImageFilePath = photoFile.absolutePath
                intent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
                startActivityForResult(intent, CAMERA_IMAGE_REQUEST)
            } else {
                Toast.makeText(
                    requireContext(),
                    getString(R.string.could_not_create_file_for_photo),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            Toast.makeText(
                requireContext(), getString(R.string.no_camera_app_found), Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK) return

        val remaining =
            MAX_FILES - Constant.selectedFiles.size
        if (remaining <= 0) {
            Toast.makeText(
                requireContext(),
                "${getString(R.string.Max)} ${MAX_FILES} ${
                    getString(R.string.files_allowed)
                }",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        fun addPath(uri: Uri) {
            Log.d("isFilePickingUrl", uri.toString())
            if (Constant.selectedFiles.size >= MAX_FILES) return

            val mimeType = requireContext().contentResolver.getType(uri)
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

            Constant.selectedFiles.add(FileItem(uri.toString(), type))
            for (item in Constant.selectedFiles) {
                Log.d("SelectedFile", "Path: ${item.path}, Type: ${item.type}")
            }
        }

        when (requestCode) {
            CAMERA_IMAGE_REQUEST -> {
                if (currentEditMode == "profile_photo") {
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
                            profilePhotoFileItem = FileItem(uri.toString(), FileType.IMAGE)
                            val defaultProfileRes = R.drawable.default_profile
                            Glide.with(this).load(uri).placeholder(defaultProfileRes)
                                .error(defaultProfileRes).into(binding.imgProfile)
                        } else {
                            Toast.makeText(
                                requireContext(),
                                getString(R.string.camera_image_file_not_found),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } ?: run {
                        Toast.makeText(
                            requireContext(),
                            getString(R.string.camera_image_failed),
                            Toast.LENGTH_SHORT
                        )
                            .show()
                    }
                    currentEditMode = ""
                } else {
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
                            addPath(uri)
                        } else {
                            Toast.makeText(
                                requireContext(),
                                getString(R.string.camera_image_file_not_found),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } ?: run {
                        Toast.makeText(
                            requireContext(),
                            getString(R.string.camera_image_failed),
                            Toast.LENGTH_SHORT
                        )
                            .show()
                    }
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
                } else if (singleUri != null) {
                    addPath(singleUri)
                }
            }
        }
        if (currentEditMode != "profile_photo") {
            mAdapter?.notifyDataSetChanged()
        }
    }

    private fun getFileName(uri: Uri): String {
        var fileName: String? = null

        if (uri.scheme.equals("content", ignoreCase = true)) {
            val projection = arrayOf(OpenableColumns.DISPLAY_NAME)

            requireActivity().contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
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
        val storageDir: File = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            ?: requireContext().cacheDir
        return File.createTempFile(
            "${Constant.IMG_}${timeStamp}${Constant.underscore}", ".jpg", storageDir
        )
    }

    private fun isUploadFilesInServer(isFileType: String?) {
        if (SELECTED_MENU_ID == M_ATTACHMENTS || SELECTED_MENU_ID == M_HOMEWORK || SELECTED_MENU_ID == M_SCHOOL_CLASS_EVENTS || SELECTED_MENU_ID == M_ASSIGNMENT || SELECTED_MENU_ID == M_NOTICEBOARD || SELECTED_MENU_ID == M_LSRW) {
            Constant.selectedFiles.removeAt(0)
        }
        ProgressDialogHelper.updateProgress(50)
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

        when {
            Constant.selectedFiles.isNotEmpty() -> isFileUploadInAws(isFileType)
            isVideoSelectedArrayList.isNotEmpty() -> videoUploading()
            else -> onAllUploadsComplete()
        }
        ProgressDialogHelper.updateProgress(80)
    }


    private fun isFileUploadInAws(isFileType: String?) {
        Constant.isAwsUploadedFiles.clear()
        val iterator = Constant.selectedFiles.iterator()
        while (iterator.hasNext()) {
            val fileItem = iterator.next()
            if (fileItem.path.contains("amazonaws.")) {
                Constant.isAwsUploadedFiles.add(
                    AwsUploadedFiles(
                        isFileUrl = fileItem.path,
                        isFileType = fileItem.type.name,
                        originalFileName = getFileName(Uri.parse(fileItem.path)) // Store original file name
                    )
                )
                iterator.remove()
            }
        }

        val isCountryId = SharedPreference.getCountryId(requireContext())
        if (Constant.selectedFiles.isEmpty()) {
            if (isVideoSelectedArrayList.isEmpty()) {
                onAllUploadsComplete()
            } else {
                videoUploading()
            }
        } else {
            val outputDir = File(
                requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "CompressedOutput"
            )
            outputDir.mkdirs()
            val newSelectedFiles = mutableListOf<FileItem>()
            Constant.compressImageFilesOnly(
                context = requireContext(),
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
                                requireContext().contentResolver.openFileDescriptor(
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
                },
                onComplete = {
                    Constant.selectedFiles.clear()
                    Constant.selectedFiles.addAll(newSelectedFiles)
                    val isAwsUploadingFile = ArrayList<String>()

                    val isSelectedFileCount = Constant.selectedFiles.size
                    for (i in Constant.selectedFiles.indices) {
                        currentEditMode = ""
                        val originalFileName =
                            getFileName(Uri.parse(Constant.selectedFiles[i].path))
                        isAwsUploadingPreSigned?.getPreSignedUrl(
                            Constant.selectedFiles[i].path,
                            isChildDetails!!.school_id,
                            currentEditMode!!,
                            requireActivity(),
                            isCountryId!!,
                            true,
                            object : UploadCallback {
                                override fun onUploadSuccess(
                                    response: String?, isFileUploaded: String?
                                ) {
                                    isAwsUploadingFile.add(isFileUploaded!!)
                                    Constant.isAwsUploadedFiles.add(
                                        AwsUploadedFiles(
                                            isFileUrl = isFileUploaded,
                                            isFileType = Constant.selectedFiles[i].type.name,
                                            originalFileName = originalFileName // Store original file name
                                        )
                                    )

                                    if (isTotalSelectedItem == Constant.isAwsUploadedFiles.size) {
                                        onAllUploadsComplete()
                                    } else {
                                        if (isAwsUploadingFile.size == isSelectedFileCount) {
                                            videoUploading()
                                        }
                                    }
                                }

                                override fun onUploadError(error: String?) {
                                    Log.d("isUploadIssue", error.toString())
                                }
                            })
                    }

                    Log.d("Compressor", "All files compressed and uploaded.")
                })
        }
    }

    private fun videoUploading() {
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
                VimeoVideoUpload.uploadVideo(
                    requireActivity(), "quiz", "quiz", isVideoSelectedArrayList[i].path, this
                )
            }
        } else {
            onAllUploadsComplete()
        }
    }


    private fun showDataValidation(title: String, message: String, activity: Activity) {
        val inflater = LayoutInflater.from(activity)
        val view = inflater.inflate(R.layout.success_popup, null)

        val messageText = view.findViewById<TextView>(R.id.alertMessage)
        val titleText = view.findViewById<TextView>(R.id.alertTitle)
        val okButton = view.findViewById<TextView>(R.id.btnOk)
        titleText.text = title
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
            closePopup()
        }

    }

    override fun onUploadComplete(
        success: Boolean, iframe: String?, link: String?
    ) {
        requireActivity().runOnUiThread {
            Log.d("link", link.toString())
            Constant.isAwsUploadedFiles.add(
                AwsUploadedFiles(
                    isFileUrl = link.toString(), isFileType = Constant.VIDEO
                )
            )

            if (Constant.isAwsUploadedFiles.size == isTotalSelectedItem) {
                onAllUploadsComplete()
            }
        }
    }


    override fun onStop() {
        super.onStop()
        Constant.hideLoading(requireActivity())
    }


    override fun onFailure(errorMessage: String?) {
        requireActivity().runOnUiThread {
            Log.e("VimeoUploadError", errorMessage ?: "Unknown error")
        }
    }

    // Redesign: the card at the top shows the child's name, class chip and school (saved login details)
    private fun bindProfileCard() {
        val child = isChildDetails
        binding.lblProfileName.text = child?.name.orEmpty()
        val className = listOfNotNull(child?.standard_name, child?.section_name)
            .filter { it.isNotBlank() }.joinToString(" - ")
        binding.lblProfileRole.text = className
        binding.lblProfileRole.visibility = if (className.isBlank()) View.GONE else View.VISIBLE
        val schoolName = child?.school_name.orEmpty()
        binding.lblProfileSchool.text = schoolName
        binding.lnrProfileSchool.visibility = if (schoolName.isBlank()) View.GONE else View.VISIBLE
        Glide.with(this).load(child?.school_logo_url).placeholder(R.drawable.school_sample)
            .error(R.drawable.school_sample).into(binding.imgProfileSchool)
    }
}
