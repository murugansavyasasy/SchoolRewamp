package com.vs.schoolmessenger.School.StudentReport

import com.google.gson.annotations.SerializedName
import com.vs.schoolmessenger.Repository.APIKeyNames


enum class SortType { NO_ASC, NO_DESC, ROLL_ASC, ROLL_DESC, NAME_ASC, NAME_DESC }
enum class GenderType { ALL, MALE, FEMALE, OTHERS }

data class StudentReportData(

    @SerializedName(APIKeyNames.id) val id: Int,
    @SerializedName(APIKeyNames.name) val name: String,
    @SerializedName(APIKeyNames.profile) val profile: String,
    @SerializedName(APIKeyNames.primary_mobile) val primary_mobile: String,
    @SerializedName(APIKeyNames.email) val email: String,
    @SerializedName(APIKeyNames.admission_no) val admission_no: String,
    @SerializedName(APIKeyNames.roll_no) val roll_no: String,
    @SerializedName(APIKeyNames.gender) val gender: String,
    @SerializedName(APIKeyNames.dob) val dob: String,
    @SerializedName(APIKeyNames.class_id) val class_id: String,
    @SerializedName(APIKeyNames.section_id) val section_id: String,
    @SerializedName(APIKeyNames.class_name) val class_name: String,
    @SerializedName(APIKeyNames.section_name) val section_name: String,
    @SerializedName(APIKeyNames.father_name) val father_name: String,
    @SerializedName(APIKeyNames.class_teacher) val class_teacher: String,
    @SerializedName(APIKeyNames.is_profile_edit) val is_profile_edit: Boolean,
    // Passed on to Student One View requests (get-student-report → e.g. "29854", "0")
    @SerializedName("fee_category_id") val fee_category_id: String? = null,
    @SerializedName("is_older_details") val is_older_details: String? = null,


//existing code
//    val admissionNumber: String,
//    val gender: String,
//    val dob: String,
//    val studentName: String,
//    val fatherName: String,
//    val teacherName: String,
//    val mobileNumber: String,
//    val email: String

)