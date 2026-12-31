package com.vs.schoolmessenger.School.ExamReview.Activity

import android.content.Context
import androidx.core.view.isVisible
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LeaveRequests.showInitials
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.LayoutAnalysisStudentBinding

/** The student and class that were picked in ExamStandardActivity. */
fun LayoutAnalysisStudentBinding.showPickedStudent(onChange: () -> Unit) {
    val student = Constant.isSelectedStudent ?: return
    val className = Constant.isSelectedSections.firstOrNull()?.let { "${it.standardName} - ${it.sectionName}" }
    root.isVisible = true
    lblInitials.showInitials(student.name)
    lblName.text = student.name
    lblNumbers.showOrHide(root.context.joinWithLine(listOf(className, root.context.numbersOf(student))))
    btnChange.setOnClickListener { onChange() }
}

/** "Roll no: 5 | Admission no: SS-97", without those that the API sends empty. */
fun Context.numbersOf(student: NameAndIds): CharSequence = joinWithLine(
    listOf(
        student.roll_no?.takeIf { it.isNotBlank() }?.let { getString(R.string.sc_atr_roll_no, it) },
        student.admission_no?.takeIf { it.isNotBlank() }?.let { getString(R.string.sc_atr_admn_no, it) }
    )
)
