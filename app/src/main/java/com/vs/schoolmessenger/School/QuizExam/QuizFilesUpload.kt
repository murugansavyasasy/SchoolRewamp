package com.vs.schoolmessenger.School.QuizExam

import android.app.Activity
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.QuizQuestionRequest
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.QuizRequestBody
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.FilesUpload
import com.vs.schoolmessenger.Utils.SharedPreference

/** Uploads the picked files of a quiz. [onReady] gets the request with the addresses of the uploaded files. */
class QuizFilesUpload(
    private val activity: Activity,
    private val onReady: (QuizRequestBody) -> Unit,
    private val onFailed: () -> Unit
) {
    private val upload by lazy { FilesUpload(activity, SharedPreference.getStaffDetails(activity)?.school_id, onFailed) }

    fun start(body: QuizRequestBody) {
        val files = body.questions.flatMap { question ->
            question.file_path.map { FileItem(it.url, NoticeBoardUi.fileType(it.type)) } +
                    question.images().map { FileItem(it, FileType.IMAGE) }
        }
        upload.start(files) {
            fillIn(body)
            onReady(body)
        }
    }

    private fun fillIn(body: QuizRequestBody) = body.questions.forEach { question ->
        question.file_path = question.file_path.map { it.copy(url = upload.addressOf(it.url)) }.toMutableList()
        question.a_image = question.a_image?.let(upload::addressOf)
        question.b_image = question.b_image?.let(upload::addressOf)
        question.c_image = question.c_image?.let(upload::addressOf)
        question.d_image = question.d_image?.let(upload::addressOf)
    }

    private fun QuizQuestionRequest.images() =
        listOfNotNull(a_image, b_image, c_image, d_image)
}
