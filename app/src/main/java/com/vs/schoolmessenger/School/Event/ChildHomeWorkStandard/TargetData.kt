package com.vs.schoolmessenger.School.Event.ChildHomeWorkStandard

data class TargetData(
    val type: String,
    val name: List<SchoolNameTarget>
)

/** The name of every standard, institute, group or section; a student or staff member as "name - class - section". */
fun List<TargetData>.receiverNames(): List<String> = flatMap { target ->
    // Gson leaves a list that the API did not send as null
    (target.name as List<SchoolNameTarget>?).orEmpty().flatMap(SchoolNameTarget::names)
}

private val SchoolNameTarget.names: List<String>
    get() = when {
        !standardList.isNullOrEmpty() -> standardList
        !institute.isNullOrEmpty() -> institute
        !group.isNullOrEmpty() -> group
        !sectionList.isNullOrEmpty() -> sectionList
        !name.isNullOrBlank() -> listOf(listOfNotNull(name, std, sec).filter(String::isNotBlank).joinToString(" - "))
        else -> emptyList()
    }


