package com.vs.schoolmessenger.Utils

import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import androidx.annotation.CallSuper
import androidx.annotation.StringRes
import androidx.core.content.getSystemService
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.viewbinding.ViewBinding
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.databinding.HomeworkPopupBinding
import com.vs.schoolmessenger.databinding.LayoutFilesFormBinding

/**
 * A description that is needed and files that are not: checks it, asks, uploads the files and hands them to [send].
 * [withVideo] is false where the school does not offer videos.
 */
abstract class FilesAnswerForm<VB : ViewBinding>(withVideo: Boolean = true) : BaseActivity<VB>() {

    /** The form in the layout of the page. */
    protected abstract val form: LayoutFilesFormBinding

    private var hasTriedToSend = false
    protected val picked =
        PickedFiles(this, withVoice = false, withVideo = withVideo, onChanged = ::showPickedFiles)
    private val upload by lazy { FilesUpload(this, schoolId) { EventPopups.failed(this, null) {} } }

    /** The folder of the uploaded files. */
    protected abstract val schoolId: String?

    /** Asked before it is sent. */
    @get:StringRes
    protected abstract val question: Int

    /** Sends the description and the uploaded [files], where [addressOf] tells their addresses. */
    protected abstract fun send(files: List<FileItem>)

    /** Points out what is missing besides the description; false when something is. */
    protected open fun checkOtherFields(): Boolean = true

    /** What stops it from being sent although the description is there; null when nothing does. */
    protected open fun obstacle(): String? = null

    protected val description: String get() = form.edtDescription.text.toString().trim()

    protected fun addressOf(file: FileItem) = upload.addressOf(file.path)

    /** The uploaded [files] as a concern sends them. */
    protected fun asJson(files: List<FileItem>) = JsonArray().apply {
        files.forEach { file ->
            add(JsonObject().apply {
                addProperty("url", addressOf(file))
                addProperty("type", file.type.name)
            })
        }
    }

    @CallSuper
    override fun setupViews() {
        super.setupViews()
        keepContentAboveKeyboard()
        NoticeBoardUi.markRequired(form.lblDescriptionLabel)
        form.edtDescription.typeface = ResourcesCompat.getFont(this, R.font.app_font_regular)
        form.edtDescription.doAfterTextChanged { showWhatIsMissing() }
        form.btnAddFile.setOnClickListener {
            hideKeyboard()
            picked.choose()
        }
        form.btnSubmit.setOnClickListener { submit() }
    }

    /** What is answered, above the form. */
    protected fun showSubject(label: CharSequence, title: String?) {
        form.lblTitleLabel.text = label
        form.lblTitle.text = title?.trim()
        form.lytTitle.isVisible = form.lblTitle.text.isNotEmpty()
    }

    /** An empty form again, after it was sent. */
    protected fun clear() {
        hasTriedToSend = false
        form.edtDescription.text.clear()
        picked.startWith(emptyList())
    }

    private fun showWhatIsMissing() {
        val isMissing = hasTriedToSend && description.isEmpty()
        form.edtDescription.isActivated = isMissing
        form.lblDescriptionError.isVisible = isMissing
    }

    private fun showPickedFiles() {
        picked.showIn(form.lytFiles, form.btnAddFile)
    }

    protected fun hideKeyboard() {
        form.edtDescription.clearFocus()
        getSystemService<InputMethodManager>()?.hideSoftInputFromWindow(form.edtDescription.windowToken, 0)
    }

    private fun submit() {
        hasTriedToSend = true
        showWhatIsMissing()
        if (!checkOtherFields()) return
        if (description.isEmpty()) {
            form.edtDescription.requestFocus()
            return
        }
        hideKeyboard()
        obstacle()?.let {
            EventPopups.failed(this, it) {}
            return
        }
        EventPopups.confirm(this, question) {
            ProgressDialogHelper.show(this)
            picked.makeSmaller { files ->
                upload.start(files) {
                    Constant.showLoading(this)
                    send(files)
                }
            }
        }
    }

    /** The answer of the API; [onOk] goes on when it was sent. [decorate] can change the picture of the success popup. */
    protected fun onSent(
        isDone: Boolean?, message: String?, decorate: (HomeworkPopupBinding) -> Unit = {}, onOk: () -> Unit
    ) {
        Constant.hideLoading(this)
        if (isDone == true) HomeworkPopups.success(this, message.orEmpty(), decorate, onOk)
        else EventPopups.failed(this, message) {}
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        picked.save(outState)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        picked.restore(savedInstanceState)
    }
}
