package com.vs.schoolmessenger.School.ExamReview.Activity

import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference

/** The sets of class tests of the student that was picked in ExamStandardActivity. */
class SelectExamActivity : AnalysisSetsActivity() {

    override val isParent = false
    override val analysisPage = ExamAnalysisActivity::class.java

    override fun setupViews() {
        super.setupViews()
        binding.lytStudent.showPickedStudent(onChange = ::onBackPressed)
    }

    override fun ask(app: App) = app.isExamtestAnalysisSets(
        SharedPreference.getStaffDetails(this)?.access_token.orEmpty(), Constant.isSelectedStandardId,
        Constant.isSelectedSections.firstOrNull()?.sectionId.orEmpty(), this
    )
}
