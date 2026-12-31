package com.vs.schoolmessenger.School.ClassTest.Subject.ActivityClass

import android.content.Intent
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ClassTest.Class.ClassActivity.ClassActivity
import com.vs.schoolmessenger.School.ClassTest.ClassTestStep
import com.vs.schoolmessenger.School.ClassTest.ClassTestStepActivity
import com.vs.schoolmessenger.School.ClassTest.Subject.ModelClass.Subjectlistresponse
import com.vs.schoolmessenger.Utils.Constant

/** Step 3: the subjects of each chosen section. */
class SubjectActivity : ClassTestStepActivity() {

    override val step = ClassTestStep.SUBJECTS
    override val helpText get() = getString(R.string.choose_subjects_to_include_in_the_test)

    private var appViewModel: App? = null
    private var subjectAdapter: SubjectAdapter? = null

    override fun setupViews() {
        super.setupViews()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isSectionwisesubjectsdetail?.observe(this, ::onLoaded)
        }
        loadSubjects()
    }

    private fun loadSubjects() {
        Constant.showLoading(this)
        // the sections were chosen in SectionActivity
        appViewModel?.isSectionwisesubjectsdetail(accessToken, intent.getStringExtra(SECTION_IDS).orEmpty(), this)
    }

    private fun onLoaded(answer: Subjectlistresponse?) {
        Constant.hideLoading(this)
        val sections = answer?.takeIf { it.status }?.data.orEmpty()
        subjectAdapter = SubjectAdapter(sections, ::showCount)
        binding.rvStep.adapter = subjectAdapter
        when {
            answer == null -> showNothing(message = null, onTryAgain = ::loadSubjects)
            sections.isEmpty() -> showNothing(answer.message)
            else -> showContent()
        }
    }

    private fun showCount() {
        val subjects = subjectAdapter ?: return
        val chosen = subjects.chosen.size
        binding.lblCount.isVisible = chosen > 0
        binding.lblCount.text = getString(R.string.of_subjects_selected, chosen, subjects.total)
    }

    override fun onContinue() {
        val chosen = subjectAdapter?.chosen.orEmpty()
        if (chosen.isEmpty()) {
            Toast.makeText(this, R.string.please_select_atleast_one_subject, Toast.LENGTH_SHORT).show()
            return
        }
        Constant.isSelectedSubjectss = chosen
        startActivity(Intent(this, ClassActivity::class.java))
    }

    companion object {
        const val SECTION_IDS = "SECTION_IDS"
    }
}
