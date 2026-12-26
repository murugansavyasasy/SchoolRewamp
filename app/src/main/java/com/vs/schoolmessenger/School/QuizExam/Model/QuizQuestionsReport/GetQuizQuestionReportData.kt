package com.vs.schoolmessenger.School.QuizExam.Model.QuizQuestionsReport

import com.google.gson.annotations.SerializedName
import com.vs.schoolmessenger.Parent.Assignment.Model.FilePath

enum class QuestionSource {
    USER, API, QBANK
}

/** Not a data class: two questions that are still empty are not the same one. */
class GetQuizQuestionReportData(
    val id: String? = "",
    var question: String? = "",
    var chapter: String? = "",
    var answer: String? = "", // "1" to "4"
    var a_option: String? = "",
    var b_option: String? = "",
    var c_option: String? = "",
    var d_option: String? = "",
    var mark: Int = 0,
    val iframe: String? = "",
    val thumbnail: String? = "",
    var a_image: String? = "",
    var b_image: String? = "",
    var c_image: String? = "",
    var d_image: String? = "",
    @SerializedName("q_file_path")
    var file_path: MutableList<FilePath>? = mutableListOf(),
    var sourceType: QuestionSource? = QuestionSource.API // not sent by the API: where the question comes from
)
