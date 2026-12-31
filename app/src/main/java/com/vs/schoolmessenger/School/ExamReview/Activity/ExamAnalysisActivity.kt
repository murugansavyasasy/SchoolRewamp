package com.vs.schoolmessenger.School.ExamReview.Activity

import android.content.Intent
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference

/** How the picked student did in the set that was picked in SelectExamActivity. */
class ExamAnalysisActivity : AnalysisActivity() {

    override val isParent = false

    override fun setupViews() {
        super.setupViews()
        binding.lytStudent.showPickedStudent(::changeStudent)
    }

    override fun ask(app: App) = app.isExamtestAnalysis(
        SharedPreference.getStaffDetails(this)?.access_token.orEmpty(), Constant.isSelectedStudent?.id?.toString().orEmpty(),
        Constant.isSelectedAnalysisSetId.orEmpty(), this
    )

    private fun changeStudent() {
        startActivity(Intent(this, ExamStandardActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }
}
