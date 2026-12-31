package com.vs.schoolmessenger.School.ClassTest.Class.Models

/** The activities to test in one subject of one section. */
data class ClassTestItem(
    val subjectId: String,
    val subjectName: String,
    val sectionId: String,
    val sectionLabel: String,
    var isExpanded: Boolean = false,
    /** What was copied from the same subject of an earlier section; null when nothing was copied. */
    var copied: List<TestEntry>? = null,
    val tests: MutableList<TestEntry> = mutableListOf()
) {
    val isFilled: Boolean
        get() = tests.any { it.isFilled }

    val isComplete: Boolean
        get() = tests.isNotEmpty() && tests.all { it.isComplete && !it.isRangeWrong }

    /** Of its own, so that a change here does not change the other one. Without the activities that are still empty. */
    fun copyOfFilled() = copy(tests = tests.filter { it.isFilled }.map { it.copy() }.toMutableList())
}
