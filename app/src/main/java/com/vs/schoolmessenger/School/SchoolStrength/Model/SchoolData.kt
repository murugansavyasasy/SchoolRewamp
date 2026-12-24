package com.vs.schoolmessenger.School.SchoolStrength.Model

import com.google.gson.annotations.SerializedName

data class SchoolData(
    @SerializedName("total_staff_strength") val totalStaff: String?,
    @SerializedName("total_male_staffs_strength") val maleStaff: String?,
    @SerializedName("total_female_staffs_strength") val femaleStaff: String?,
    @SerializedName("total_other_staffs_strength") val otherStaff: String?,
    @SerializedName("total_student_strength") val totalStudents: String?,
    @SerializedName("total_boys_strength") val boys: String?,
    @SerializedName("total_girls_strength") val girls: String?,
    @SerializedName("total_others_strength") val otherStudents: String?,
    val standards: List<Standard>?,
    val previous: PreviousStrength?
)
