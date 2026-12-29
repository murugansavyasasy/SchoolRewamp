package com.vs.schoolmessenger.Parent.LSRW

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.LSRW.Model.LSRWSkillSubmitResponse
import com.vs.schoolmessenger.Parent.LSRW.Model.SkillData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.ApiCallRequest
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Attachment.makeLinksTappable
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeWorkReportModel.FilePath
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LSRW.Adapter.LsrwAttachmentAdapter
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.AwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.FilesUpload
import com.vs.schoolmessenger.Utils.ProgressDialogHelper
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ItemPickedFileBinding
import com.vs.schoolmessenger.databinding.ItemSkillTileBinding
import com.vs.schoolmessenger.databinding.SheetCertificateSentBinding
import com.vs.schoolmessenger.databinding.SkillTaskBinding
import java.io.File
import java.io.IOException

/** One LSRW skill of the child: what the teacher asks, and the files and text the child sends for it. */
class SkillTask : BaseActivity<SkillTaskBinding>() {

    override fun getViewBinding(): SkillTaskBinding = SkillTaskBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var hasTriedToSend = false
    private val picked = SkillFiles(this, ::showPickedFiles)
    private val upload by lazy {
        FilesUpload(this, SharedPreference.getChildDetails(this)?.school_id) { EventPopups.failed(this, null) {} }
    }

    override fun setupViews() {
        super.setupViews()
        val skill: SkillData? = Gson().fromJson(intent.getStringExtra(EXTRA_SKILL), SkillData::class.java)
        if (skill == null) {
            finish()
            return
        }
        showHeader()
        showSkill(skill)
        showTaskFiles(skill)
        binding.lytForm.isVisible = !skill.is_submitted
        binding.btnAction.setText(if (skill.is_submitted) R.string.my_submission else R.string.submit)
        binding.btnAction.setOnClickListener {
            if (skill.is_submitted) MySubmissionView.open(this, skill.id) else submit(skill)
        }
        setupForm()

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.islsrwSkillSubmit?.observe(this, ::onSent)
        }
    }

    private fun showHeader() {
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.lsrw))
        binding.toolbarLayout.lblSchoolName.setText(R.string.sc_lw_subtitle)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        keepContentAboveKeyboard()
    }

    private fun showSkill(skill: SkillData) {
        binding.lytSkills.stackOnLargeText()
        val asked = Skill.of(skill.activity_type)
        listOf(binding.tileListening, binding.tileSpeaking, binding.tileReading, binding.tileWriting)
            .zip(Skill.entries).forEach { (tile, it) -> tile.show(it, isAsked = it == asked) }
        binding.lblSubject.showOrHide(skill.subject)
        binding.lblSkill.showOrHide(skill.activity_type)
        binding.lblTitle.showOrHide(skill.title?.trim())
        binding.lblDescription.showOrHide(skill.description?.trim())
        binding.lblDescription.makeLinksTappable()
        binding.lblDate.showOrHide(skillDay(skill.created_on))
    }

    private fun ItemSkillTileBinding.show(skill: Skill, isAsked: Boolean) {
        val text = ContextCompat.getColor(this@SkillTask, if (isAsked) R.color.white else R.color.sc_ink_secondary)
        val back = if (isAsked) R.color.sc_primary_strong else R.color.sc_nb_skel_tile
        root.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this@SkillTask, back))
        lblLetter.text = skill.letter
        lblLetter.setTextColor(text)
        lblName.setText(skill.label)
        lblName.setTextColor(text)
    }

    private fun showTaskFiles(skill: SkillData) {
        val files = skill.file_path.toFileItems()
        binding.lytTaskFiles.isVisible = files.isNotEmpty()
        if (files.isEmpty()) return
        binding.rvTaskFiles.adapter = LsrwAttachmentAdapter(
            files.map { FilePath(url = it.path, type = it.type.name) },
            ContextCompat.getColor(this, R.color.sc_primary_strong),
            ContextCompat.getColor(this, R.color.sc_nb_skel_tile)
        ) { openSkillFile(files, it, postedOn = "${skill.date.orEmpty()} ${skill.time.orEmpty()}".trim()) }
    }

    // region Form

    private fun setupForm() {
        NoticeBoardUi.markRequired(binding.lblFilesLabel)
        NoticeBoardUi.markRequired(binding.lblAnswerLabel)
        binding.edtAnswer.typeface = ResourcesCompat.getFont(this, R.font.app_font_regular)
        binding.edtAnswer.doAfterTextChanged { showWhatIsMissing() }
        binding.btnAddFile.setOnClickListener {
            hideKeyboard()
            picked.choose()
        }
        showPickedFiles()
    }

    private fun answer() = binding.edtAnswer.text.toString().trim()

    private fun showWhatIsMissing() {
        val noFile = hasTriedToSend && picked.files.isEmpty()
        val noAnswer = hasTriedToSend && answer().isEmpty()
        binding.btnAddFile.isActivated = noFile
        binding.lblFilesError.isVisible = noFile
        binding.edtAnswer.isActivated = noAnswer
        binding.lblAnswerError.isVisible = noAnswer
    }

    /** The picked files, with the box to add one after them. */
    private fun showPickedFiles() {
        binding.lytFiles.removeAllViews()
        picked.files.forEachIndexed { index, file ->
            val item = ItemPickedFileBinding.inflate(layoutInflater, binding.lytFiles, true)
            NoticeBoardUi.bindFileTile(item.imgFile, item.imgType, file.type, file.path)
            item.lytType.isVisible = !item.imgFile.isVisible
            item.lblType.text = file.type.name
            item.imgPlay.isVisible = file.type == FileType.VIDEO
            item.lytFile.contentDescription = getString(R.string.sc_nb_open_attachment, index + 1)
            item.lytFile.setOnClickListener {
                NoticeBoardUi.openFile(this, picked.files, file, setOf(FileType.IMAGE, FileType.VIDEO, FileType.AUDIO))
            }
            item.btnRemove.setOnClickListener { picked.remove(file) }
        }
        binding.lytFiles.addView(binding.btnAddFile)
        showWhatIsMissing()
    }

    private fun hideKeyboard() {
        binding.edtAnswer.clearFocus()
        getSystemService<InputMethodManager>()?.hideSoftInputFromWindow(binding.edtAnswer.windowToken, 0)
    }

    // endregion

    // region Sending

    private fun submit(skill: SkillData) {
        hasTriedToSend = true
        showWhatIsMissing()
        if (picked.files.isEmpty() || answer().isEmpty()) return
        hideKeyboard()
        ProgressDialogHelper.show(this)
        makeSmaller(picked.files) { files -> upload.start(files) { send(skill, files) } }
    }

    /** Large photos are sent smaller, everything else as it is. */
    private fun makeSmaller(files: List<FileItem>, onReady: (List<FileItem>) -> Unit) {
        val folder = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CompressedOutput")
        folder.mkdirs()
        val ready = mutableListOf<FileItem>()
        Constant.compressImageFilesOnly(
            context = this, files = files, outputDir = folder.absolutePath,
            format = Bitmap.CompressFormat.JPEG, quality = PHOTO_QUALITY,
            maxWidth = LARGEST_PHOTO, maxHeight = LARGEST_PHOTO,
            onEachProcessed = { file, path, isDone -> ready += if (isDone && path != null) file.copy(path = path) else file },
            onComplete = { if (!isDestroyed) onReady(ready) }
        )
    }

    private fun send(skill: SkillData, files: List<FileItem>) {
        // the request is made from this list
        Constant.isAwsUploadedFiles.clear()
        files.mapTo(Constant.isAwsUploadedFiles) { AwsUploadedFiles(upload.addressOf(it.path), it.type.name) }
        val request = ApiCallRequest.islsrwSkillSubmit(
            file_size = "${files.sumOf(::sizeOf) / BYTES_IN_KB} KB",
            iframe = "", id = skill.id.orEmpty(), thumbnail = "", description = answer()
        )
        Constant.showLoading(this)
        appViewModel?.islsrwSkillSubmit(accessToken, request, this)
    }

    private fun sizeOf(file: FileItem): Long {
        val uri = Uri.parse(file.path)
        if (uri.scheme != "content") return File(uri.path.orEmpty()).length()
        return try {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
        } catch (e: IOException) {
            0L // the size is only information for the server
        }
    }

    private fun onSent(answer: LSRWSkillSubmitResponse?) {
        Constant.hideLoading(this)
        if (answer?.status != true) {
            EventPopups.failed(this, answer?.message) {}
            return
        }
        val dialog = Dialog(this, R.style.ScPickerSheet)
        val sheet = SheetCertificateSentBinding.inflate(layoutInflater)
        sheet.lblResult.setText(R.string.sc_tp_success_title)
        sheet.lblSentMessage.text = answer.message
        sheet.btnOk.setOnClickListener { dialog.dismiss() }
        dialog.setOnDismissListener { backToSkills() }
        dialog.showAsScSheet(this, sheet.root)
    }

    /** A new list, which then shows this skill as submitted. */
    private fun backToSkills() {
        Constant.isAwsUploadedFiles.clear()
        Constant.isCommunicationType = 1
        startActivity(Intent(this, LSRW::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    // endregion

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        picked.save(outState)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        picked.restore(savedInstanceState)
    }

    override fun onPause() {
        picked.stopRecording()
        super.onPause()
    }

    companion object {
        private const val EXTRA_SKILL = "skill"
        private const val PHOTO_QUALITY = 80
        private const val LARGEST_PHOTO = 1280
        private const val BYTES_IN_KB = 1024

        /** Sent as JSON, not Parcelable: a field the API leaves out is null and would crash the parcel code. */
        fun open(context: Context, skill: SkillData) = context.startActivity(
            Intent(context, SkillTask::class.java).putExtra(EXTRA_SKILL, Gson().toJson(skill))
        )
    }
}
