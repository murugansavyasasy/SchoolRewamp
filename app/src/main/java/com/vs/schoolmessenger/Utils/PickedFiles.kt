package com.vs.schoolmessenger.Utils

import android.Manifest
import android.app.AlertDialog
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.StringRes
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.flexbox.FlexboxLayout
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LSRW.CreateNewTask
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.databinding.DialogVoiceRecordingBinding
import com.vs.schoolmessenger.databinding.FilepickBottomSheetBinding
import com.vs.schoolmessenger.databinding.ItemPickedFileBinding
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

/**
 * The files the child picks for a skill or a task: photos, the camera, documents and videos, and [withVoice]
 * also a voice file or a recording. [withVideo] false leaves the videos out. Made before the [activity] starts, because of its result launchers.
 * [onChanged] runs when a file came or went.
 */
class PickedFiles(
    private val activity: BaseActivity<*>, private val withVoice: Boolean = true,
    private val withVideo: Boolean = true, private val onChanged: () -> Unit
) {

    var files = emptyList<FileItem>()
        private set

    private var cameraPhoto: String? = null // where the camera writes, while it is open
    private var recorder: MediaRecorder? = null
    private var recording: File? = null
    private var recordingDialog: Dialog? = null

    private val photos = activity.registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(CreateNewTask.MAX_FILES)
    ) { uris -> add(uris.map { FileItem(it.toString(), FileType.IMAGE) }) }

    private val videos = activity.registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_VIDEOS)
    ) { uris -> add(uris.map { FileItem(it.toString(), FileType.VIDEO) }) }

    private val documents = activity.registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> add(uris.map { FileItem(it.toString(), typeOfDocument(it)) }) }

    private val voice = activity.registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) addVoice(uri)
    }

    private val camera = activity.registerForActivityResult(ActivityResultContracts.TakePicture()) { isTaken ->
        val photo = cameraPhoto
        if (isTaken && photo != null) add(listOf(FileItem(photo, FileType.IMAGE)))
        cameraPhoto = null
    }

    private val cameraPermission = activity.registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isAllowed ->
        if (isAllowed) openCamera() else explain(
            Manifest.permission.CAMERA, R.string.camera_permission_is_required,
            R.string.camera_permission_is_permanently_denied_please_enable_it_from_app_settings
        )
    }

    private val microphonePermission = activity.registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isAllowed ->
        if (isAllowed) record() else explain(
            Manifest.permission.RECORD_AUDIO, R.string.microphone_permission_is_required,
            R.string.microphone_permission_is_permanently_denied_please_enable_it_from_app_settings
        )
    }

    /** Opens the sheet with the kinds of files. */
    fun choose() {
        val dialog = Dialog(activity)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val sheet = FilepickBottomSheetBinding.inflate(activity.layoutInflater)
        dialog.setContentView(sheet.root)
        fun View.opens(pick: () -> Unit) {
            isVisible = true
            setOnClickListener {
                dialog.dismiss()
                pick()
            }
        }
        sheet.rlaGallery.opens { photos.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
        sheet.rlaCamera.opens(::openCamera)
        sheet.rlaVideo.opens { documents.launch(Constant.mimeTypes) } // the id of the documents tile
        if (withVideo) sheet.rlaVideoPick.opens(::pickVideos)
        if (withVoice) {
            sheet.rlaVoice.opens { voice.launch("audio/*") }
            sheet.rlavoicerecorder.opens(::record)
        }
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.BOTTOM)
            setWindowAnimations(R.style.PopupAnimation)
        }
        dialog.show()
    }

    /** Begins with the files that were sent before. */
    fun startWith(sent: List<FileItem>) {
        files = sent
        onChanged()
    }

    private fun remove(file: FileItem) {
        files = files - file
        onChanged()
    }

    /** Fills [box] with the files, and [btnAdd] after them. */
    fun showIn(box: FlexboxLayout, btnAdd: View) {
        box.removeAllViews()
        files.forEachIndexed { index, file ->
            val item = ItemPickedFileBinding.inflate(activity.layoutInflater, box, true)
            NoticeBoardUi.bindFileTile(item.imgFile, item.imgType, file.type, file.path)
            item.lytType.isVisible = !item.imgFile.isVisible
            item.lblType.text = file.type.name
            item.imgPlay.isVisible = file.type == FileType.VIDEO
            item.lytFile.contentDescription = activity.getString(R.string.sc_nb_open_attachment, index + 1)
            item.lytFile.setOnClickListener {
                NoticeBoardUi.openFile(activity, files, file, setOf(FileType.IMAGE, FileType.VIDEO, FileType.AUDIO))
            }
            item.btnRemove.setOnClickListener { remove(file) }
        }
        box.addView(btnAdd)
    }

    /** The files to upload: large photos smaller, everything else as it is. */
    fun makeSmaller(onReady: (List<FileItem>) -> Unit) {
        val folder = File(activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CompressedOutput")
        folder.mkdirs()
        val (sent, picked) = files.partition { it.path.startsWith("http") }
        val ready = sent.toMutableList()
        Constant.compressImageFilesOnly(
            context = activity, files = picked, outputDir = folder.absolutePath,
            format = Bitmap.CompressFormat.JPEG, quality = PHOTO_QUALITY,
            maxWidth = LARGEST_PHOTO, maxHeight = LARGEST_PHOTO,
            onEachProcessed = { file, path, isDone -> ready += if (isDone && path != null) file.copy(path = path) else file },
            onComplete = { if (!activity.isDestroyed) onReady(ready) }
        )
    }

    private fun add(more: List<FileItem>) {
        for (file in more) {
            if (files.size >= CreateNewTask.MAX_FILES) {
                say(R.string.max_10_files_allowed)
                break
            }
            if (file.type == FileType.VIDEO && videoCount() >= MAX_VIDEOS) {
                say(R.string.only_2_videos_are_allowed)
                continue
            }
            files = files + file
        }
        if (more.isNotEmpty()) onChanged()
    }

    private fun videoCount() = files.count { it.type == FileType.VIDEO }

    private fun pickVideos() {
        if (videoCount() >= MAX_VIDEOS) say(R.string.only_2_videos_are_allowed)
        else videos.launch(PickVisualMediaRequest(PickVisualMedia.VideoOnly))
    }

    private fun typeOfDocument(uri: Uri): FileType {
        val name = activity.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
        return when (name.orEmpty().substringAfterLast('.').lowercase()) {
            "pdf" -> FileType.PDF
            "doc", "docx" -> FileType.DOC
            "xls", "xlsx" -> FileType.EXCEL
            "ppt", "pptx" -> FileType.PPT
            "txt" -> FileType.TXT
            else -> FileType.OTHER
        }
    }

    private fun addVoice(uri: Uri) {
        Constant.showLoading(activity)
        activity.lifecycleScope.launch {
            val voiceFile = Constant.convertToWav(activity, uri)
            Constant.hideLoading(activity)
            if (voiceFile == null) say(R.string.Failed_load_audio)
            else add(listOf(FileItem(voiceFile.absolutePath, FileType.AUDIO)))
        }
    }

    // region Camera

    private fun openCamera() {
        if (!isAllowed(Manifest.permission.CAMERA)) {
            cameraPermission.launch(Manifest.permission.CAMERA)
            return
        }
        try {
            val folder = activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: activity.cacheDir
            val photo = File.createTempFile(Constant.IMG_, ".jpg", folder)
            cameraPhoto = photo.absolutePath
            camera.launch(FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", photo))
        } catch (e: IOException) {
            say(R.string.could_not_create_file_for_photo)
        } catch (e: ActivityNotFoundException) {
            say(R.string.camera_not_available_on_this_device)
        }
    }

    // endregion

    // region Recording

    @Suppress("DEPRECATION") // the constructor with a context needs Android 12
    private fun record() {
        if (!isAllowed(Manifest.permission.RECORD_AUDIO)) {
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        val newRecorder = MediaRecorder()
        try {
            val folder = activity.getExternalFilesDir("recordings") ?: activity.cacheDir
            val target = File.createTempFile("AUDIO_", Constant.wav, folder)
            newRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            newRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            newRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            newRecorder.setOutputFile(target.absolutePath)
            newRecorder.prepare()
            newRecorder.start()
            recording = target
        } catch (e: IOException) {
            return failedToRecord(newRecorder)
        } catch (e: RuntimeException) { // the microphone is in use
            return failedToRecord(newRecorder)
        }
        recorder = newRecorder
        showRecording()
    }

    private fun failedToRecord(failed: MediaRecorder) {
        failed.release()
        say(R.string.failed_to_start_recording)
    }

    private fun showRecording() {
        val view = DialogVoiceRecordingBinding.inflate(activity.layoutInflater)
        view.btnStop.setOnClickListener { stopRecording() }
        recordingDialog = AlertDialog.Builder(activity).setView(view.root).setCancelable(false).show().apply {
            window?.setBackgroundDrawableResource(android.R.color.transparent)
        }
    }

    /** Keeps what is recorded so far. The screen also calls it when it is left. */
    fun stopRecording() {
        val running = recorder ?: return
        recorder = null
        recordingDialog?.dismiss()
        recordingDialog = null
        val isRecorded = try {
            running.stop()
            true
        } catch (e: RuntimeException) { // stopped before anything was recorded
            false
        }
        running.release()
        val voiceFile = recording?.takeIf { isRecorded && it.length() > 0 }
        recording = null
        if (voiceFile == null) say(R.string.recording_failed_file_empty)
        else add(listOf(FileItem(voiceFile.absolutePath, FileType.AUDIO)))
    }

    // endregion

    private fun isAllowed(permission: String) =
        ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED

    /** A denied permission can be asked again, or only be given in the settings of the phone. */
    private fun explain(permission: String, @StringRes required: Int, @StringRes inSettings: Int) {
        if (ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
            say(required)
            return
        }
        AlertDialog.Builder(activity).setTitle(R.string.permission_required).setMessage(inSettings)
            .setPositiveButton(R.string.go_to_settings) { _, _ ->
                activity.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${activity.packageName}".toUri())
                )
            }
            .setNegativeButton(R.string.Cancel, null).show()
    }

    private fun say(@StringRes text: Int) = Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()

    fun save(state: Bundle) {
        state.putString(STATE_FILES, Gson().toJson(files))
        state.putString(STATE_CAMERA, cameraPhoto)
    }

    fun restore(state: Bundle) {
        cameraPhoto = state.getString(STATE_CAMERA)
        files = Gson().fromJson(state.getString(STATE_FILES), Array<FileItem>::class.java).orEmpty().toList()
        onChanged()
    }

    private companion object {
        const val MAX_VIDEOS = 2
        const val PHOTO_QUALITY = 80
        const val LARGEST_PHOTO = 1280
        const val STATE_FILES = "picked_files"
        const val STATE_CAMERA = "camera_photo"
    }
}
