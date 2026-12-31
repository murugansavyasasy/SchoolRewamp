package com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamAnalysis

import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ExamReview.Activity.AnalysisActivity
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference

/** How the child did in the set that was picked in ParentSelectExamActivity. */
class ParentExamAnalysisActivity : AnalysisActivity() {

    override val isParent = true

    // a parent sends no student, the token names the child
    override fun ask(app: App) = app.isExamtestAnalysis(
        SharedPreference.getChildDetails(this)?.access_token.orEmpty(), "", Constant.isSelectedAnalysisSetId.orEmpty(), this
    )
}
