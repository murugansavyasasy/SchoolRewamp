package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile

// How a value is shown on the Profile screen (design: plain text, monospace number, or number + call button).
enum class OneViewProfileFieldType { TEXT, MONO, PHONE }

data class OneViewProfileField(
    val label: String,
    val value: String,
    val type: OneViewProfileFieldType = OneViewProfileFieldType.TEXT
) {
    val hasValue: Boolean get() = value.isNotBlank()
}

data class OneViewProfileSection(
    val title: String,
    val fields: List<OneViewProfileField>
) {
    val filledFields: List<OneViewProfileField> get() = fields.filter { it.hasValue }
}
