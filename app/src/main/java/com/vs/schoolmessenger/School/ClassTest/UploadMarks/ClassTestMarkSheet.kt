package com.vs.schoolmessenger.School.ClassTest.UploadMarks

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Parent.ClassTestMark.toMark
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.Model.ClassEntryMarkTestData
import java.math.BigDecimal

/** One activity that gets a mark. [max] is null when the API sends no number. */
class MarkActivity(
    val id: String, val name: String, val subjectId: String, val subjectName: String, val max: BigDecimal?
)

/** One student. [marks] has a text for each activity, in the same order; empty when there is no mark yet. */
class MarkStudent(
    val id: String, val name: String, val rollNo: String, val admissionNo: String, val marks: MutableList<String>
)

enum class MarkProblem { TOO_HIGH, NOT_A_MARK, MISSING }

/** The marks of one section in one class test, as the API sent them and with what is typed since. */
class ClassTestMarkSheet(private val classTestId: String, private val sectionId: String, test: ClassEntryMarkTestData) {

    val activities: List<MarkActivity>
    val students: List<MarkStudent>

    init {
        // Gson leaves a list null when the API does not send it
        val sent = test.subjects.orEmpty().flatMap { subject ->
            subject.activities.orEmpty().map { subject to it }
        }
        activities = sent.map { (subject, activity) ->
            MarkActivity(
                activity.classTestSubjectId, activity.activityName.orEmpty(), subject.subjectId,
                subject.subjectName.orEmpty(), activity.maxMark.toMark()
            )
        }
        val marksById = sent.map { (_, activity) -> activity.students.orEmpty().associateBy { it.studentId } }
        students = sent.flatMap { (_, activity) -> activity.students.orEmpty() }.distinctBy { it.studentId }.map { student ->
            MarkStudent(
                student.studentId, student.studentName.orEmpty(), student.rollNo.orEmpty(), student.admissionNo.orEmpty(),
                marksById.mapTo(mutableListOf()) { it[student.studentId]?.mark.orEmpty().trim() }
            )
        }
    }

    /** What is wrong with the mark of [student] in the activity at [index]. An empty mark is only wrong to publish. */
    fun problemOf(student: MarkStudent, index: Int, isPublish: Boolean): MarkProblem? {
        val text = student.marks[index]
        val max = activities[index].max
        val mark = text.toMark()
        return when {
            text.isEmpty() -> MarkProblem.MISSING.takeIf { isPublish }
            text.uppercase() in SIGNS -> null
            mark == null -> MarkProblem.NOT_A_MARK
            max != null && mark > max -> MarkProblem.TOO_HIGH
            else -> null
        }
    }

    /** The worst problem of the sheet with the first student who has it, or null when all is right. */
    fun firstProblem(isPublish: Boolean): Pair<MarkProblem, MarkStudent>? = students.flatMap { student ->
        activities.indices.mapNotNull { index -> problemOf(student, index, isPublish)?.let { it to student } }
    }.minByOrNull { (problem, _) -> problem.ordinal }

    /** All students are sent, also those that a search hides. */
    fun toJson(isPublish: Boolean) = JsonObject().apply {
        addProperty("class_test_id", classTestId)
        addProperty("section_id", sectionId)
        addProperty("is_publish", isPublish)
        add("subjects", listOfJson(activities.withIndex().groupBy { it.value.subjectId }.entries) { (subjectId, own) ->
            addProperty("subject_id", subjectId)
            add("activities", listOfJson(own) { (index, activity) ->
                addProperty("class_test_subject_id", activity.id)
                add("students", listOfJson(students) { student ->
                    addProperty("student_id", student.id)
                    addProperty("mark", student.marks[index])
                    addProperty("remarks", "")
                })
            })
        })
    }

    private fun <T> listOfJson(values: Collection<T>, fill: JsonObject.(T) -> Unit) = JsonArray().apply {
        values.forEach { value -> add(JsonObject().apply { fill(value) }) }
    }

    companion object {
        const val ABSENT = "AB"
        const val NOT_APPLICABLE = "NA"
        private val SIGNS = setOf(ABSENT, NOT_APPLICABLE)
    }
}
