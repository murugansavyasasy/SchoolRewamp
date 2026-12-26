package com.vs.schoolmessenger.School.QuizExam

import com.vs.schoolmessenger.Parent.Assignment.Model.FilePath
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.QuizQuestionRequest
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.QuizRequestBody
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.UpdateQBankItem
import com.vs.schoolmessenger.School.QuizExam.Model.PickFromQuestionBank.GetPickFromQBankData
import com.vs.schoolmessenger.School.QuizExam.Model.QuizQuestionsReport.GetQuizQuestionReportData
import com.vs.schoolmessenger.School.QuizExam.Model.QuizQuestionsReport.QuestionSource

const val QUIZ_OPTIONS = 4

/** The parts of a question that must be filled in. */
enum class QuizQuestionPart { CHAPTER, QUESTION, OPTIONS, ANSWER, MARK }

/** "A" to "D" */
fun optionLetter(option: Int): String = ('A' + option).toString()

/** The texts of the options A to D. */
val GetQuizQuestionReportData.options: List<String>
    get() = listOf(a_option, b_option, c_option, d_option).map(String?::orEmpty)

fun GetQuizQuestionReportData.setOption(option: Int, text: String) = when (option) {
    0 -> a_option = text
    1 -> b_option = text
    2 -> c_option = text
    else -> d_option = text
}

/** The pictures of the options A to D, empty when there is none. */
val GetQuizQuestionReportData.images: List<String>
    get() = listOf(a_image, b_image, c_image, d_image).map(String?::orEmpty)

fun GetQuizQuestionReportData.setImage(option: Int, path: String) = when (option) {
    0 -> a_image = path
    1 -> b_image = path
    2 -> c_image = path
    else -> d_image = path
}

val GetQuizQuestionReportData.files: MutableList<FilePath>
    get() = file_path ?: mutableListOf<FilePath>().also { file_path = it }

/** 0 to 3, or null when no answer is chosen. The API counts from 1. */
var GetQuizQuestionReportData.correctOption: Int?
    get() = answer?.toIntOrNull()?.minus(1)?.takeIf { it in 0 until QUIZ_OPTIONS }
    set(option) {
        answer = option?.plus(1)?.toString().orEmpty()
    }

fun GetQuizQuestionReportData.missing(): Set<QuizQuestionPart> = buildSet {
    if (chapter.isNullOrBlank()) add(QuizQuestionPart.CHAPTER)
    if (question.isNullOrBlank()) add(QuizQuestionPart.QUESTION)
    if (options.any(String::isBlank)) add(QuizQuestionPart.OPTIONS)
    if (correctOption == null) add(QuizQuestionPart.ANSWER)
    if (mark <= 0) add(QuizQuestionPart.MARK)
}

fun GetPickFromQBankData.toQuestion() = GetQuizQuestionReportData(
    id = id,
    question = question,
    chapter = chapter,
    answer = answer,
    a_option = a_option,
    b_option = b_option,
    c_option = c_option,
    d_option = d_option,
    mark = mark,
    a_image = a_image,
    b_image = b_image,
    c_image = c_image,
    d_image = d_image,
    file_path = file_path?.toMutableList(),
    sourceType = QuestionSource.QBANK
)

/** What add-question and create-quiz need. Questions that differ from the [bank] are also changed there. */
fun quizRequest(
    quizId: String, subjectId: String, limit: Int, questions: List<GetQuizQuestionReportData>,
    bank: List<GetPickFromQBankData>
) = QuizRequestBody(
    quiz_id = quizId,
    questions = questions.map { it.toRequest() },
    max_mark = questions.sumOf { it.mark },
    ok_flag = false,
    open_to_student = questions.size == limit,
    update_question_bank = questions.filter { question ->
        question.sourceType == QuestionSource.QBANK && bank.any { it.id == question.id && question.isChangedFrom(it) }
    }.map { it.toBankItem(subjectId) }
)

private fun GetQuizQuestionReportData.toRequest() = QuizQuestionRequest(
    quesNo = id.orEmpty(),
    chapter = chapter.orEmpty(),
    question = question.orEmpty(),
    a_option = a_option.orEmpty(),
    b_option = b_option.orEmpty(),
    c_option = c_option.orEmpty(),
    d_option = d_option.orEmpty(),
    answer = answer.orEmpty(),
    mark = mark,
    iframe = iframe.orEmpty(),
    thumbnail = thumbnail.orEmpty(),
    file_path = files.toMutableList(),
    a_image = a_image.orEmpty(),
    b_image = b_image.orEmpty(),
    c_image = c_image.orEmpty(),
    d_image = d_image.orEmpty()
)

private fun GetQuizQuestionReportData.isChangedFrom(original: GetPickFromQBankData): Boolean {
    val before = original.toQuestion()
    return question != before.question || chapter != before.chapter || options != before.options ||
            images != before.images || answer != before.answer || mark != before.mark
}

private fun GetQuizQuestionReportData.toBankItem(subjectId: String) = UpdateQBankItem(
    ques_no = id.orEmpty(),
    subject_id = subjectId,
    chapter = chapter.orEmpty(),
    question = question.orEmpty(),
    a_option = a_option.orEmpty(),
    b_option = b_option.orEmpty(),
    c_option = c_option.orEmpty(),
    d_option = d_option.orEmpty(),
    a_image = a_image.orEmpty(),
    b_image = b_image.orEmpty(),
    c_image = c_image.orEmpty(),
    d_image = d_image.orEmpty(),
    answer = answer.orEmpty(),
    mark = mark
)
