package com.vs.schoolmessenger.School.ClassTest.Section

import android.content.Intent
import android.widget.Toast
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ClassTest.ClassTestChoice
import com.vs.schoolmessenger.School.ClassTest.ClassTestChoiceAdapter
import com.vs.schoolmessenger.School.ClassTest.ClassTestStep
import com.vs.schoolmessenger.School.ClassTest.ClassTestStepActivity
import com.vs.schoolmessenger.School.ClassTest.Subject.ActivityClass.SubjectActivity
import com.vs.schoolmessenger.School.PTM.DataClass.StandardSection
import com.vs.schoolmessenger.Utils.Constant

/** Step 2: the sections of the standard that take the test. */
class SectionActivity : ClassTestStepActivity() {

    override val step = ClassTestStep.SECTIONS
    override val helpText get() = getString(R.string.standard_select_one_or_more, Constant.isSelectedStandardName)

    private var sections = emptyList<StandardSection>()
    private val sectionAdapter = ClassTestChoiceAdapter(isSingle = false, onChanged = ::showCount)

    override fun setupViews() {
        super.setupViews()
        // chosen and loaded in StandardActivity
        sections = Constant.isAllStandardSections.filter { it.standardId == Constant.isSelectedStandardId }
        showAsTiles()
        binding.rvStep.adapter = sectionAdapter
        sectionAdapter.show(sections.map { ClassTestChoice(it.sectionId, it.sectionName) })
        if (sections.isEmpty()) showNothing(getString(R.string.no_section_found))
    }

    private fun showCount() {
        val count = sectionAdapter.pickedIds.size
        binding.lblCount.isVisible = true
        binding.lblCount.text = when (count) {
            0 -> getString(R.string._0_sections_selected)
            1 -> getString(R.string._1_section_selected)
            else -> getString(R.string.sections_selected, count)
        }
    }

    override fun onContinue() {
        val chosen = sections.filter { it.sectionId in sectionAdapter.pickedIds }
        if (chosen.isEmpty()) {
            Toast.makeText(this, R.string.please_select_at_least_one_section, Toast.LENGTH_SHORT).show()
            return
        }
        Constant.isSelectedSections = chosen
        startActivity(
            Intent(this, SubjectActivity::class.java)
                .putExtra(SubjectActivity.SECTION_IDS, chosen.joinToString(",") { it.sectionId })
        )
    }
}
