package com.vs.schoolmessenger.School.ClassTest.Class.Models

/** One activity of a class test, as it is typed or as the API sent it. */
data class TestEntry(
    var examName: String = "",
    var testDate: String = "",
    var session: String = FORENOON,
    var maxMarks: String = "",
    var minMarks: String = "",
    var syllabus: String = "",
    var classTestSubjectId: String? = null,
    var canDelete: Boolean = true
) {
    val isFilled: Boolean
        get() = listOf(examName, testDate, maxMarks, minMarks, syllabus).any { it.isNotBlank() }

    val isComplete: Boolean
        get() = examName.isNotBlank() && maxMarks.isNotBlank() && minMarks.isNotBlank()

    /** Both marks are typed and the minimum is not below the maximum. */
    val isRangeWrong: Boolean
        get() {
            val max = maxMarks.trim().toLongOrNull() ?: return false
            val min = minMarks.trim().toLongOrNull() ?: return false
            return min >= max
        }

    companion object {
        // the session codes of the API
        const val FORENOON = "FN"
        const val AFTERNOON = "AN"
    }
}
