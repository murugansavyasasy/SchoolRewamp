package com.vs.schoolmessenger.School.QuizExam

import com.vs.schoolmessenger.School.QuizExam.Model.QuizQuestionsReport.GetQuizQuestionReportData

interface AddQuestionListener {
    fun onAddQuestion()
    fun onRemove(question: GetQuizQuestionReportData)
    fun onAddFiles(question: GetQuizQuestionReportData)

    /** A picture for the option 0 (A) to 3 (D). */
    fun onAddImage(question: GetQuizQuestionReportData, option: Int)
}
