package com.vs.schoolmessenger.School.QuizExam.QuizExamReport

import android.Manifest
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import androidx.core.text.BidiFormatter
import androidx.core.text.TextDirectionHeuristicsCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.RecipientActivity
import com.vs.schoolmessenger.Parent.Assignment.Model.FilePath
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.School.QuizExam.Adapter.AddQuestion.AddQuestionAdapter
import com.vs.schoolmessenger.School.QuizExam.AddQuestionListener
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.QuizRequestBody
import com.vs.schoolmessenger.School.QuizExam.Model.CreateQuiz.SaveCreateExamQuizDetails
import com.vs.schoolmessenger.School.QuizExam.Model.PickFromQuestionBank.GetPickFromQBank
import com.vs.schoolmessenger.School.QuizExam.Model.PickFromQuestionBank.GetPickFromQBankData
import com.vs.schoolmessenger.School.QuizExam.Model.QuizQuestionsReport.GetQuizQuestionReport
import com.vs.schoolmessenger.School.QuizExam.Model.QuizQuestionsReport.GetQuizQuestionReportData
import com.vs.schoolmessenger.School.QuizExam.Model.QuizQuestionsReport.QuestionSource
import com.vs.schoolmessenger.School.QuizExam.Model.QuizReport.GetQuizExamReportData
import com.vs.schoolmessenger.School.QuizExam.QuestionBankSheet
import com.vs.schoolmessenger.School.QuizExam.QuizFilesUpload
import com.vs.schoolmessenger.School.QuizExam.QuizPopups
import com.vs.schoolmessenger.School.QuizExam.QuizTempHolder
import com.vs.schoolmessenger.School.QuizExam.files
import com.vs.schoolmessenger.School.QuizExam.quizRequest
import com.vs.schoolmessenger.School.QuizExam.setImage
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.School.QuizExam.toQuestion
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.AddQuestionBinding
import java.io.File
import java.io.IOException

/** The questions of a new quiz (QuizDataTempHolder), or of a quiz that was already sent (opened with [open]). */
class AddQuestion : BaseActivity<AddQuestionBinding>(), AddQuestionListener {

    override fun getViewBinding(): AddQuestionBinding = AddQuestionBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var newQuiz: SaveCreateExamQuizDetails? = null // null = a quiz that was already sent
    private var quizId = ""
    private var subjectId = ""
    private var limit = 0
    private var submittedCount = 0
    private var bank = emptyList<GetPickFromQBankData>() // loaded once, by the first import
    private var removing: GetQuizQuestionReportData? = null

    /** The question that gets the picked file; [option] is 0 to 3 for the picture of an option. */
    private class Pick(val question: GetQuizQuestionReportData, val option: Int?)

    private var pick: Pick? = null
    private var photo: Uri? = null

    private lateinit var questionAdapter: AddQuestionAdapter
    private val upload = QuizFilesUpload(this, onReady = ::send) { EventPopups.failed(this, null) {} }

    private lateinit var pickImages: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var pickImage: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var pickVideos: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var pickDocuments: ActivityResultLauncher<Array<String>>
    private lateinit var takePhoto: ActivityResultLauncher<Uri>
    private lateinit var askForCamera: ActivityResultLauncher<String>

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard { isShown -> if (isShown) binding.rcyQuestions.post(::showTypedField) }

        val sentQuizId = intent.getStringExtra(Constant.quiz_Id)
        newQuiz = QuizDataTempHolder.quizDataBody.takeIf { sentQuizId == null }
        quizId = sentQuizId.orEmpty()
        subjectId = intent.getStringExtra(Constant.subjectID).orEmpty()
        submittedCount = intent.getIntExtra(Constant.submittedCount, 0)
        limit = newQuiz?.no_of_question?.toIntOrNull() ?: intent.getIntExtra(Constant.limitQuestion, 0)
        if (newQuiz == null && sentQuizId == null) { // Android closed the app in the meantime
            finish()
            return
        }

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.lblParentToolBar.text = newQuiz?.title ?: intent.getStringExtra(Constant.quiz_Title)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        binding.btnImport.showStartIcon(R.drawable.ic_sc_upload_simple_bold)
        binding.btnImport.isVisible = newQuiz == null // the subject of a new quiz is chosen later
        binding.btnImport.setOnClickListener { openBank() }
        binding.lblNote.isVisible = newQuiz == null && !intent.getBooleanExtra(Constant.openToStudent, false)
        binding.lblSend.setText(if (newQuiz == null) R.string.send_quiz else R.string.NEXT)
        binding.imgSend.isVisible = newQuiz == null
        binding.btnSend.setOnClickListener { onSend() }
        registerPickers()
        observeAnswers()

        questionAdapter = AddQuestionAdapter(limit, canImport = newQuiz == null, listener = this)
        if (newQuiz != null) {
            showQuestions(listOf(GetQuizQuestionReportData(sourceType = QuestionSource.USER)))
        } else {
            Constant.showLoading(this)
            appViewModel?.isGetQuizQuestionReport(accessToken, quizId, this)
        }
    }

    private fun observeAnswers() {
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isGetQuizQuestionReport?.observe(this, ::onLoaded)
            it.isGetPickFromQBank?.observe(this, ::onBankLoaded)
            it.isDeleteQuizQuestion?.observe(this) { answer -> onDeleted(answer?.status == true, answer?.message) }
            it.isAddQuestion?.observe(this) { answer -> onSent(answer?.status == true, answer?.message) }
        }
    }

    // ---- Questions ----

    private fun onLoaded(answer: GetQuizQuestionReport?) {
        Constant.hideLoading(this)
        if (answer == null) {
            EventPopups.failed(this, null, onOk = ::finish)
            return
        }
        showQuestions(answer.data.orEmpty().onEach { it.sourceType = QuestionSource.API })
    }

    private fun showQuestions(questions: List<GetQuizQuestionReportData>) {
        questionAdapter.add(questions)
        binding.rcyQuestions.adapter = questionAdapter
        binding.lytLimit.isVisible = true
        binding.lytFooter.isVisible = true
        showCount()
    }

    /** "Question Limit : 1/5" and the bar under it. */
    private fun showCount() {
        val count = questionAdapter.questions.size
        val ofLimit = buildSpannedString {
            color(ContextCompat.getColor(this@AddQuestion, R.color.sc_primary_strong)) { bold { append("$count") } }
            append("/$limit")
        }
        binding.lblLimit.text = buildSpannedString {
            append(getString(R.string.question_limit)).append(" ")
            append(BidiFormatter.getInstance().unicodeWrap(ofLimit, TextDirectionHeuristicsCompat.LTR))
        }
        binding.viewTrack.show(count, limit)
        listOf(binding.btnSend, binding.imgSend, binding.lblSend).forEach { it.isEnabled = count > 0 }
    }

    override fun onAddQuestion() {
        if (!isComplete()) return
        questionAdapter.add(listOf(GetQuizQuestionReportData(sourceType = QuestionSource.USER)))
        showCount()
        binding.rcyQuestions.scrollToPosition(questionAdapter.questions.lastIndex)
    }

    /** Shows what is missing, and goes to the first question that is not complete. */
    private fun isComplete(): Boolean {
        val incomplete = questionAdapter.findIncomplete() ?: return true
        binding.rcyQuestions.scrollToPosition(incomplete)
        return false
    }

    /** A question that is already saved is also deleted by the API. */
    override fun onRemove(question: GetQuizQuestionReportData) {
        if (question.sourceType != QuestionSource.API || question.id.isNullOrEmpty()) {
            removeFromPage(question)
            return
        }
        PtmPopups.confirm(
            this, getString(R.string.confirmation),
            getString(R.string.are_you_sure_you_want_to_delete_this_question)
        ) {
            removing = question
            Constant.showLoading(this)
            val request = JsonObject().apply { addProperty("id", question.id) }
            appViewModel?.isDeleteQuizQuestion(accessToken, request, this)
        }
    }

    private fun onDeleted(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (isDone) removing?.let(::removeFromPage) else EventPopups.failed(this, message) {}
        removing = null
    }

    private fun removeFromPage(question: GetQuizQuestionReportData) {
        questionAdapter.remove(question)
        showCount()
    }

    private fun showTypedField() {
        val field = currentFocus ?: return
        field.requestRectangleOnScreen(Rect(0, 0, field.width, field.height))
    }

    // ---- Question bank ----

    private fun openBank() {
        if (bank.isEmpty()) {
            Constant.showLoading(this)
            appViewModel?.isGetPickFromQBank(accessToken, subjectId, this)
            return
        }
        val (fromBank, others) = questionAdapter.questions.partition { it.sourceType == QuestionSource.QBANK }
        QuestionBankSheet.show(
            this, bank, chosen = fromBank.mapNotNull { it.id }.toSet(), room = limit - others.size, onImport = ::import
        )
    }

    private fun onBankLoaded(answer: GetPickFromQBank?) {
        Constant.hideLoading(this)
        bank = answer?.takeIf { it.status }?.data.orEmpty()
        if (bank.isNotEmpty()) openBank()
        else PtmPopups.message(
            this, getString(if (answer == null) R.string.Oops else R.string.alert),
            answer?.message ?: getString(R.string.something_went_wrong_please_try_again_later)
        )
    }

    /** Adds the chosen bank questions, and takes out those that are no longer chosen. */
    private fun import(chosen: Set<String>) {
        questionAdapter.questions.filter { it.sourceType == QuestionSource.QBANK && it.id !in chosen }
            .forEach(questionAdapter::remove)
        val present = questionAdapter.questions.map { it.id }
        questionAdapter.add(bank.filter { it.id in chosen && it.id !in present }.map { it.toQuestion() })
        showCount()
    }

    // ---- Send ----

    private fun onSend() {
        if (!isComplete()) return
        when {
            questionAdapter.questions.size > limit -> QuestionBankSheet.showLimit(this)
            newQuiz == null && submittedCount > 0 -> confirm(
                resources.getQuantityString(R.plurals.sc_qz_submitted_by, submittedCount, submittedCount), ::confirmSend
            )
            else -> confirmSend()
        }
    }

    private fun confirm(question: String, onYes: () -> Unit) =
        PtmPopups.confirm(this, getString(R.string.confirmation), question, onYes = onYes)

    private fun confirmSend() {
        val made = questionAdapter.questions.size
        when {
            made < limit -> QuizPopups.askIncomplete(this, made, limit, ::confirmBankUpdate)
            newQuiz == null -> confirm(getString(R.string.are_you_sure_want_to_send_the_quiz), ::confirmBankUpdate)
            else -> confirmBankUpdate() // asked after the recipients are chosen
        }
    }

    private fun confirmBankUpdate() {
        val request = quizRequest(quizId, subjectId, limit, questionAdapter.questions, bank)
        val changed = request.update_question_bank.size
        if (changed == 0) goOn(request)
        else confirm(resources.getQuantityString(R.plurals.sc_qz_bank_changed, changed, changed)) { goOn(request) }
    }

    /** A new quiz still needs its recipients; they are sent together. */
    private fun goOn(request: QuizRequestBody) {
        if (newQuiz == null) {
            upload.start(request)
            return
        }
        QuizTempHolder.quizBody = request
        QuizDataTempHolder.quizDataBody = newQuiz
        startActivity(Intent(this, RecipientActivity::class.java))
    }

    private fun send(request: QuizRequestBody) {
        Constant.showLoading(this)
        appViewModel?.isQuizAddQuestion(accessToken, Gson().toJsonTree(request).asJsonObject, this)
    }

    private fun onSent(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (isDone) EventPopups.done(this, message.orEmpty()) else EventPopups.failed(this, message) {}
    }

    // ---- Files ----

    private fun registerPickers() {
        pickImages = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MOST_FILES), ::onPicked)
        pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { onPicked(listOfNotNull(it)) }
        pickVideos = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MOST_VIDEOS), ::onPicked)
        pickDocuments = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments(), ::onPicked)
        takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { isTaken ->
            onPicked(listOfNotNull(photo.takeIf { isTaken }))
        }
        askForCamera = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isAllowed ->
            when {
                isAllowed -> openCamera()
                ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA) ->
                    toast(R.string.camera_permission_is_required)
                else -> askToOpenSettings()
            }
        }
    }

    override fun onAddImage(question: GetQuizQuestionReportData, option: Int) {
        pick = Pick(question, option)
        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    /** The sheet with the kinds of files, the same as in the other modules. */
    override fun onAddFiles(question: GetQuizQuestionReportData) {
        if (question.files.size >= MOST_FILES) {
            toast(R.string.max_10_files_allowed)
            return
        }
        pick = Pick(question, option = null)
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.filepick_bottom_sheet)
        fun onTap(id: Int, action: () -> Unit) = dialog.findViewById<View>(id).setOnClickListener {
            dialog.dismiss()
            action()
        }
        onTap(R.id.rlaGallery) {
            pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        onTap(R.id.rlaVideoPick) {
            pickVideos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        }
        onTap(R.id.rlaVideo) { pickDocuments.launch(Constant.mimeTypes) } // this row is the documents one
        onTap(R.id.rlaCamera) {
            val permission = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            if (permission == PackageManager.PERMISSION_GRANTED) openCamera()
            else askForCamera.launch(Manifest.permission.CAMERA)
        }
        dialog.window?.apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.BOTTOM)
            setWindowAnimations(R.style.PopupAnimation)
        }
        dialog.show()
    }

    private fun openCamera() {
        val file = try {
            File.createTempFile(Constant.IMG_, ".jpg", getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: cacheDir)
        } catch (_: IOException) {
            toast(R.string.could_not_create_file_for_photo)
            return
        }
        val address = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        photo = address
        takePhoto.launch(address)
    }

    private fun askToOpenSettings() = PtmPopups.confirm(
        this, getString(R.string.permission_required),
        getString(R.string.camera_permission_is_permanently_denied_please_enable_it_from_app_settings)
    ) { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())) }

    private fun onPicked(uris: List<Uri>) {
        val (question, option) = pick?.let { it.question to it.option } ?: return
        pick = null
        if (uris.isEmpty()) return
        if (option != null) question.setImage(option, uris.first().toString())
        else addFiles(question, uris.map { FilePath(it.toString(), fileType(it).name) })
        questionAdapter.refresh(question)
    }

    /** As many as a question can have: 10 files, of which 2 videos. */
    private fun addFiles(question: GetQuizQuestionReportData, picked: List<FilePath>) {
        fun isVideo(file: FilePath) = file.type == FileType.VIDEO.name
        val (videos, others) = picked.partition(::isVideo)
        val roomForVideos = (MOST_VIDEOS - question.files.count(::isVideo)).coerceAtLeast(0)
        val allowed = others + videos.take(roomForVideos)
        val room = MOST_FILES - question.files.size
        if (videos.size > roomForVideos) toast(R.string.only_2_videos_are_allowed)
        else if (allowed.size > room) toast(R.string.max_10_files_allowed)
        question.files += allowed.take(room)
    }

    private fun fileType(uri: Uri): FileType {
        val mime = contentResolver.getType(uri).orEmpty()
        return when {
            mime.startsWith("image/") -> FileType.IMAGE
            mime.startsWith("video/") -> FileType.VIDEO
            mime == "application/pdf" -> FileType.PDF
            "excel" in mime || "spreadsheet" in mime -> FileType.EXCEL
            "powerpoint" in mime || "presentation" in mime -> FileType.PPT
            "word" in mime -> FileType.DOC
            mime == "text/plain" -> FileType.TXT
            else -> FileType.OTHER
        }
    }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    companion object {
        private const val MOST_FILES = 10
        private const val MOST_VIDEOS = 2

        /** For a quiz that was already sent. */
        fun open(context: Context, quiz: GetQuizExamReportData) = context.startActivity(
            Intent(context, AddQuestion::class.java)
                .putExtra(Constant.quiz_Id, quiz.id.orEmpty())
                .putExtra(Constant.quiz_Title, quiz.title)
                .putExtra(Constant.limitQuestion, quiz.no_of_questions)
                .putExtra(Constant.submittedCount, quiz.submitted_count)
                .putExtra(Constant.openToStudent, quiz.open_to_student)
                .putExtra(Constant.subjectID, quiz.subject_id)
        )
    }
}
