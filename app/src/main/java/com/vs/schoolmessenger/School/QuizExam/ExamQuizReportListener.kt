package com.vs.schoolmessenger.School.QuizExam

import android.view.View
import com.vs.schoolmessenger.School.QuizExam.Model.QuizReport.GetQuizExamReportData

interface ExamQuizReportListener {
    /** Edit and delete, under [button]. */
    fun onOptions(quiz: GetQuizExamReportData, button: View)
    fun onAddQuestions(quiz: GetQuizExamReportData)
    fun onSubmissions(quiz: GetQuizExamReportData)
}
