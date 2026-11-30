package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam

// GET api/student-one-view-report/exam-analytics (student_id + academic_year_id only)
// trend: summary → improving / steady / declining; subject_analysis → up / steady / down
// result: exam / term → "PASS" / "FAIL"; subject → "P" / "F"
data class OneViewExamAnalyticsResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewExamAnalyticsData>?
)

data class OneViewExamAnalyticsData(
    val summary: OneViewExamSummary?,
    val strongest_subjects: List<OneViewSubjectAverage>?,
    val weakest_subjects: List<OneViewSubjectAverage>?,
    val improving_subjects: List<String>?,
    val declining_subjects: List<String>?,
    val subjects: List<OneViewSubjectRef>?,
    val exams: List<OneViewExamResult>?,
    val terms: List<OneViewTermResult>?,
    val subject_analysis: List<OneViewSubjectAnalysis>?,
    val charts: OneViewExamCharts?
)

data class OneViewExamSummary(
    val exams_taken: String?,
    val terms_taken: String?,
    val average_percentage: String?,
    val term_average_percentage: String?,
    val latest_exam_name: String?,
    val latest_percentage: String?,
    val latest_grade: String?,
    val latest_class_average: String?,
    val best_exam_name: String?,
    val best_percentage: String?,
    val weakest_exam_name: String?,
    val weakest_percentage: String?,
    val trend: String?,
    val trend_delta: String?,
    val consistency: String?,
    val vs_class_average: String?,
    val best_rank: String?,
    val best_rank_exam_name: String?,
    val best_rank_out_of: String?,
    val passed: String?,
    val failed: String?
)

data class OneViewSubjectAverage(
    val subject_id: String?,
    val subject_name: String?,
    val average: String?
)

data class OneViewSubjectRef(
    val subject_id: String?,
    val subject_name: String?
)

/** One exam (also passed to the exam detail screen as JSON). */
data class OneViewExamResult(
    val exam_id: String?,
    val exam_name: String?,
    val term_id: String?,
    val term_name: String?,
    val total_obtained: String?,
    val total_max: String?,
    val percentage: String?,
    val grade: String?,
    val class_average: String?,
    val class_highest: String?,
    val class_size: String?,
    val rank: String?,
    val rank_out_of: String?,
    val result: String?,
    val subjects: List<OneViewExamSubjectMark>?
)

data class OneViewExamSubjectMark(
    val subject_id: String?,
    val subject_name: String?,
    val obtained: String?,
    val max: String?,
    val percentage: String?,
    val grade: String?,
    val result: String?,
    val special: String?,
    val class_average: String?,
    val class_highest: String?
)

data class OneViewTermResult(
    val term_id: String?,
    val term_name: String?,
    val total_obtained: String?,
    val total_max: String?,
    val percentage: String?,
    val grade: String?,
    val class_average: String?,
    val class_highest: String?,
    val class_size: String?,
    val rank: String?,
    val rank_out_of: String?,
    val result: String?,
    val subjects: List<OneViewTermSubject>?
)

data class OneViewTermSubject(
    val subject_id: String?,
    val subject_name: String?,
    val obtained: String?,
    val max: String?,
    val percentage: String?,
    val grade: String?,
    val class_average: String?,
    val class_highest: String?,
    val exams: List<OneViewTermSubjectExam>?
)

data class OneViewTermSubjectExam(
    val exam_id: String?,
    val exam_name: String?,
    val obtained: String?,
    val max: String?,
    val percentage: String?,
    val grade: String?
)

data class OneViewSubjectAnalysis(
    val subject_id: String?,
    val subject_name: String?,
    val exam_count: String?,
    val average: String?,
    val best_exam_name: String?,
    val best_percentage: String?,
    val lowest_exam_name: String?,
    val lowest_percentage: String?,
    val latest_exam_name: String?,
    val latest_percentage: String?,
    val latest_grade: String?,
    val trend: String?,
    val trend_delta: String?,
    val vs_class_average: String?,
    val failed_exams: String?
)

data class OneViewExamCharts(
    val exam_trend: OneViewChartData?,
    val subject_by_exam: OneViewChartData?,
    val latest_vs_class: OneViewChartData?,
    val term_trend: OneViewChartData?
)

data class OneViewChartData(
    val exam_name: String?,                 // only in latest_vs_class
    val labels: List<String>?,
    val series: List<OneViewChartSeries>?
)

data class OneViewChartSeries(
    val name: String?,
    val data: List<String>?                 // "" = no mark
)
