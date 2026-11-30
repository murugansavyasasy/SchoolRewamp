package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam

/**
 * One card in the "Exams" or "Terms" list of the Exam overview.
 * [examIndex] points into data.exams for exam cards (opens the detail screen); null for terms.
 */
data class OneViewExamCardItem(
    val name: String,
    val term: String,
    val percent: String,
    val grade: String,
    val rank: String?,          // already "Rank 1 of 43", or null when there is no rank
    val result: String?,        // PASS / FAIL
    val line: String,           // "147 / 150 marks · Class avg 75.9% · Highest 98%"
    val examIndex: Int?
)
