package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile

import android.content.Context
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileFieldType.MONO
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileFieldType.PHONE
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewDateUtil
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileFieldType.TEXT

/**
 * Turns the profile API response (data[0]) into the sections shown on the Profile screen.
 * Section order, field order and field types follow the design (OneViewProfile.dc.html).
 */
object OneViewProfileSectionMapper {

    fun build(context: Context, p: OneViewProfileData): List<OneViewProfileSection> {
        val a = p.additional_details
        fun s(id: Int) = context.getString(id)
        fun f(label: Int, value: String?, type: OneViewProfileFieldType = TEXT) =
            OneViewProfileField(s(label), value?.trim().orEmpty(), type)

        return listOf(
            OneViewProfileSection(
                s(R.string.one_view_pf_basic_details), listOf(
                    f(R.string.one_view_pf_gender, p.gender),
                    f(R.string.one_view_pf_dob, formatDate(p.dob)),
                    f(R.string.one_view_pf_blood_group, p.blood_group_name),
                    f(R.string.one_view_pf_student_type, p.student_type),
                    f(R.string.one_view_pf_roll_no, p.roll_no, MONO),
                    f(R.string.one_view_pf_medium, p.medium),
                    f(R.string.one_view_pf_joining_class, p.joining_class_name),
                    f(R.string.one_view_pf_doj, formatDate(p.doj)),
                    f(R.string.one_view_pf_admission_date, formatDate(p.admission_date)),
                    f(R.string.one_view_pf_house_group, p.house_group_name),
                    f(R.string.one_view_pf_house, p.house_or_group),
                    f(R.string.one_view_pf_community, p.community_name),
                    f(R.string.one_view_pf_fee_category, p.fee_category_name),
                    f(R.string.one_view_bus_student, p.is_bus_student),
                    f(R.string.one_view_hostel_student, p.is_hostel_student),
                    f(R.string.one_view_pf_nationality, p.nationality),
                    f(R.string.one_view_pf_religion, p.religion),
                    f(R.string.one_view_pf_caste, p.caste),
                    f(R.string.one_view_pf_sub_caste, p.sub_caste)
                )
            ),
            OneViewProfileSection(
                s(R.string.one_view_father), listOf(
                    f(R.string.one_view_pf_name, p.father_name),
                    f(R.string.one_view_pf_mobile, a?.father_mobile, PHONE),
                    f(R.string.one_view_pf_email, a?.father_email_address),
                    f(R.string.one_view_pf_occupation, p.father_occupation),
                    f(R.string.one_view_pf_qualification, p.father_qualification),
                    f(R.string.one_view_pf_annual_income, p.father_annual_income),
                    f(R.string.one_view_pf_organisation, a?.father_organisation),
                    f(R.string.one_view_pf_office_address, a?.father_office_address),
                    f(R.string.one_view_pf_office_contact, a?.father_office_contact_no, PHONE),
                    f(R.string.one_view_pf_aadhaar_no, p.father_adhaar_number, MONO)
                )
            ),
            OneViewProfileSection(
                s(R.string.one_view_mother), listOf(
                    f(R.string.one_view_pf_name, p.mother_name),
                    f(R.string.one_view_pf_mobile, a?.mother_mobile, PHONE),
                    f(R.string.one_view_pf_email, a?.mother_email_address),
                    f(R.string.one_view_pf_occupation, p.mother_occupation),
                    f(R.string.one_view_pf_qualification, p.mother_qualification),
                    f(R.string.one_view_pf_annual_income, p.mother_annual_income),
                    f(R.string.one_view_pf_organisation, a?.mother_organisation),
                    f(R.string.one_view_pf_office_address, a?.mother_office_address),
                    f(R.string.one_view_pf_office_contact, a?.mother_office_contact_no, PHONE),
                    f(R.string.one_view_pf_aadhaar_no, p.mother_adhaar_number, MONO)
                )
            ),
            OneViewProfileSection(
                s(R.string.one_view_guardian), listOf(
                    f(R.string.one_view_pf_name, a?.guardian_name),
                    f(R.string.one_view_pf_relation_to_child, a?.relation_child),
                    f(R.string.one_view_pf_contact, a?.guardian_contact, PHONE),
                    f(R.string.one_view_pf_email, a?.guardian_email_address),
                    f(R.string.one_view_pf_occupation, a?.guardian_occupation),
                    f(R.string.one_view_pf_office_address, a?.guardian_office_address)
                )
            ),
            // Each sibling is one row: name on the left, class – section on the right.
            OneViewProfileSection(
                s(R.string.one_view_pf_siblings),
                p.sibling_details.orEmpty().map { sibling ->
                    OneViewProfileField(
                        label = joinNonBlank(" ", sibling.student_name, sibling.last_name),
                        value = joinNonBlank(" – ", sibling.class_name, sibling.section_name)
                    )
                }
            ),
            OneViewProfileSection(
                s(R.string.one_view_pf_contact), listOf(
                    f(R.string.one_view_pf_primary_mobile, p.primary_mobile, PHONE),
                    f(R.string.one_view_pf_secondary_mobile, p.secondary_mobile, PHONE),
                    f(R.string.one_view_pf_whatsapp, p.whatsapp_number, MONO),
                    f(R.string.one_view_pf_email, p.email)
                )
            ),
            OneViewProfileSection(
                s(R.string.one_view_pf_address), listOf(
                    f(R.string.one_view_pf_address, p.residental_address),
                    f(R.string.one_view_pf_city, p.residental_city),
                    f(R.string.one_view_pf_state, p.residental_state),
                    f(R.string.one_view_pf_country, p.residental_country),
                    f(R.string.one_view_pf_pincode, p.residental_pincode, MONO)
                )
            ),
            OneViewProfileSection(
                s(R.string.one_view_pf_id_numbers), listOf(
                    f(R.string.one_view_pf_aadhaar_no, p.student_adhaar_number, MONO),
                    f(R.string.one_view_pf_aadhaar_name, a?.adhaar_name),
                    f(R.string.one_view_pf_emis_no, p.emis_number, MONO),
                    f(R.string.one_view_pf_pen, p.pen_number, MONO),
                    f(R.string.one_view_pf_apaar_id, a?.student_apaar_no, MONO),
                    f(R.string.one_view_pf_gr_no, a?.gr_number, MONO),
                    f(R.string.one_view_pf_rte_no, p.rte_number, MONO),
                    f(R.string.one_view_pf_sts_no, p.sts_number, MONO),
                    f(R.string.one_view_pf_bhavishya_jyothi_no, p.bhavishya_jyothi_number, MONO),
                    f(R.string.one_view_pf_apl_bpl_card_no, p.apl_bpl_card_number, MONO),
                    f(R.string.one_view_pf_school_dise_no, p.school_dise_number, MONO),
                    f(R.string.one_view_pf_community_certificate_no, p.community_certificate_number, MONO),
                    f(R.string.one_view_pf_income_certificate_no, p.income_certificate_number, MONO),
                    f(R.string.one_view_pf_bank_account_no, p.bank_account_number, MONO),
                    f(R.string.one_view_pf_bank_name, p.bank_name)
                )
            ),
            OneViewProfileSection(
                s(R.string.one_view_pf_health), listOf(
                    f(R.string.one_view_pf_height, p.height),
                    f(R.string.one_view_pf_weight, p.weight),
                    f(R.string.one_view_pf_identification_mark_1, p.mark_identification_a),
                    f(R.string.one_view_pf_identification_mark_2, p.mark_identification_b),
                    f(R.string.one_view_pf_medical_inspection, p.medical_inspection),
                    f(R.string.one_view_pf_medical_condition, p.medical_condition),
                    f(R.string.one_view_pf_physically_challenged, p.physically_challeged),
                    f(R.string.one_view_pf_vaccination, p.vaccination)
                )
            ),
            OneViewProfileSection(
                s(R.string.one_view_pf_languages), listOf(
                    f(R.string.one_view_pf_mother_tongue, a?.mother_language),
                    f(R.string.one_view_pf_second_language, a?.second_language),
                    f(R.string.one_view_pf_achievements, p.acheivements),
                    f(R.string.one_view_pf_hobbies, p.hobbies),
                    f(R.string.one_view_pf_remarks, p.remarks)
                )
            ),
            OneViewProfileSection(
                s(R.string.one_view_pf_previous_school), listOf(
                    f(R.string.one_view_pf_school_location, p.school_and_location),
                    f(R.string.one_view_pf_class_studied, p.class_previously),
                    f(R.string.one_view_pf_year_of_study, p.year_of_study),
                    f(R.string.one_view_pf_percentage_grade, p.percentage_or_grade),
                    f(R.string.one_view_pf_leaving_certificate_no, p.leaving_certificate_no, MONO)
                )
            )
        )
    }

    /** API sends DD/MM/YYYY → shown as "2 Apr 2015". Anything else is shown as received. */
    private fun formatDate(raw: String?): String = OneViewDateUtil.format(raw)

    private fun joinNonBlank(separator: String, vararg parts: String?): String =
        parts.filterNot { it.isNullOrBlank() }.joinToString(separator) { it!!.trim() }
}
