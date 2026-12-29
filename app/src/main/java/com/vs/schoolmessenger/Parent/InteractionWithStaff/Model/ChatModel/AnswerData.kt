package com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.ChatModel

import com.google.gson.annotations.SerializedName

/** A question with the reply of the teacher. Gson leaves a value null when the API does not send it. */
data class AnswerData(
    val question_id: String?,
    val question: String?,
    val student_id: String?,
    val student_name: String?,
    val asked_on: String?,
    // the API document names the files in both ways
    @SerializedName("quesfilepath", alternate = ["ques_file_path"])
    val quesfilepath: List<FilePath>?,
    val reply_type: String?,
    val answer: String?,
    val answered_on: String?,
    @SerializedName("ansfilepath", alternate = ["ans_file_path"])
    val ansfilepath: List<FilePath>?,
    val chat_count: Int,
    val my_question: Boolean
)
