package com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamselection

import com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamAnalysis.ParentExamAnalysisActivity
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ExamReview.Activity.AnalysisSetsActivity
import com.vs.schoolmessenger.Utils.SharedPreference

/** The sets of class tests of the child. */
class ParentSelectExamActivity : AnalysisSetsActivity() {

    override val isParent = true
    override val analysisPage = ParentExamAnalysisActivity::class.java

    // a parent sends no class and section, the token names the child
    override fun ask(app: App) =
        app.isExamtestAnalysisSets(SharedPreference.getChildDetails(this)?.access_token.orEmpty(), "", "", this)
}
