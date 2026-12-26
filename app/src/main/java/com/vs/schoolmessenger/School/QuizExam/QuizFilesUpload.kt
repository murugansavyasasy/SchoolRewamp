package com.vs.schoolmessenger.School.QuizExam

import android.app.Activity
import com.vs.schoolmessenger.AWS.AwsUploadingPreSigned
import com.vs.schoolmessenger.AWS.UploadCallback
import com.vs.schoolmessenger.Parent.Assignment.Model.FilePath
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.QuizQuestionRequest
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.QuizRequestBody
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ProgressDialogHelper
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.util.VimeoVideoUpload

/**
 * Uploads the picked files of a quiz one by one: videos to Vimeo, the rest to AWS. [onReady] gets the request with
 * the addresses of the uploaded files.
 */
class QuizFilesUpload(
    private val activity: Activity,
    private val onReady: (QuizRequestBody) -> Unit,
    private val onFailed: () -> Unit
) {
    private val aws = AwsUploadingPreSigned()
    private val uploaded = mutableMapOf<String, String>() // picked path to address; kept when it is sent again

    fun start(body: QuizRequestBody) {
        val files = body.questions.flatMap { question ->
            question.file_path + question.images().map { FilePath(it, FileType.IMAGE.name) }
        }.filterNot { it.url.isBlank() || it.url.startsWith("http") || it.url in uploaded }
        if (files.isNotEmpty()) ProgressDialogHelper.show(activity)
        uploadNext(files, 0, body)
    }

    private fun uploadNext(files: List<FilePath>, index: Int, body: QuizRequestBody) {
        val file = files.getOrNull(index)
        if (file == null) {
            ProgressDialogHelper.dismiss()
            fillIn(body)
            onReady(body)
            return
        }
        ProgressDialogHelper.updateProgress(index * 100 / files.size)
        upload(file) { address ->
            if (address.isNullOrBlank()) {
                ProgressDialogHelper.dismiss()
                onFailed()
            } else {
                uploaded[file.url] = address
                uploadNext(files, index + 1, body)
            }
        }
    }

    /** [onDone] gets the address of the uploaded file, null when it failed. */
    private fun upload(file: FilePath, onDone: (String?) -> Unit) {
        fun finish(address: String?) = activity.runOnUiThread { if (!activity.isDestroyed) onDone(address) }
        if (file.type == FileType.VIDEO.name) {
            VimeoVideoUpload.uploadVideo(
                activity, Constant.quiz, Constant.quiz, file.url, object : VimeoVideoUpload.UploadCompletionListener {
                    override fun onUploadComplete(success: Boolean, iframe: String?, link: String?) =
                        finish(link.takeIf { success })

                    override fun onFailure(errorMessage: String?) = finish(null)
                })
        } else {
            aws.getPreSignedUrl(
                file.url, SharedPreference.getStaffDetails(activity)?.school_id, Constant.quiz, activity,
                SharedPreference.getCountryId(activity) ?: 0, false, object : UploadCallback {
                    override fun onUploadSuccess(response: String?, isFileUploaded: String?) = finish(isFileUploaded)
                    override fun onUploadError(error: String?) = finish(null)
                })
        }
    }

    private fun fillIn(body: QuizRequestBody) = body.questions.forEach { question ->
        question.file_path = question.file_path.map { it.copy(url = address(it.url)) }.toMutableList()
        question.a_image = question.a_image?.let(::address)
        question.b_image = question.b_image?.let(::address)
        question.c_image = question.c_image?.let(::address)
        question.d_image = question.d_image?.let(::address)
    }

    private fun address(path: String) = uploaded[path] ?: path

    private fun QuizQuestionRequest.images() =
        listOfNotNull(a_image, b_image, c_image, d_image)
}
