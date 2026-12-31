package com.vs.schoolmessenger.School.ClassTest.Standard

import android.content.Intent
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.StandardResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ClassTest.ClassTestChoice
import com.vs.schoolmessenger.School.ClassTest.ClassTestChoiceAdapter
import com.vs.schoolmessenger.School.ClassTest.ClassTestStep
import com.vs.schoolmessenger.School.ClassTest.ClassTestStepActivity
import com.vs.schoolmessenger.School.ClassTest.Section.SectionActivity
import com.vs.schoolmessenger.School.ClassTest.pickYear
import com.vs.schoolmessenger.School.ClassTest.toStandardSections
import com.vs.schoolmessenger.School.PTM.DataClass.StandardSection
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.takeSchoolOfNotification
import com.vs.schoolmessenger.databinding.LayoutYearRowBinding

/** Step 1: the year and the standard of the test. */
class StandardActivity : ClassTestStepActivity() {

    override val step = ClassTestStep.STANDARD
    override val helpText get() = getString(R.string.choose_the_class_for_which_you_want_to_create_a_test)

    private var appViewModel: App? = null
    private var sections = emptyList<StandardSection>()
    private val standardAdapter = ClassTestChoiceAdapter(isSingle = true)
    private val standardsRequest = LatestRequest(::loadStandards)
    private var yearId = 0

    override fun setupViews() {
        Constant.clearClassTestFlowData()
        takeSchoolOfNotification()
        super.setupViews()
        binding.lblNote.isVisible = true
        binding.btnBack.setText(R.string.add_test_marks)
        binding.btnBack.setOnClickListener { openCreatedTests() }
        showAsTiles()
        binding.rvStep.adapter = standardAdapter

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isStandardSectionList?.observe(this, ::onLoaded)
        }
        val yearRow = LayoutYearRowBinding.inflate(layoutInflater, binding.lytTop, true)
        val hasYear = yearRow.pickYear {
            yearId = it.id
            standardsRequest.ask(yearId)
        }
        if (!hasYear) showNothing(getString(R.string.no_data_available))
    }

    private fun loadStandards(yearId: Int) {
        Constant.showLoading(this)
        appViewModel?.isGetStandardSection(accessToken, yearId, this)
    }

    private fun onLoaded(answer: StandardResponse?) {
        Constant.hideLoading(this)
        if (!standardsRequest.isAnswered()) return
        sections = answer?.takeIf { it.status }?.data.orEmpty().toStandardSections()
        val standards = sections.groupBy { it.standardId }.map { (id, own) ->
            val count = resources.getQuantityString(R.plurals.sc_msg_n_sections, own.size, own.size)
            ClassTestChoice(id, own.first().standardName, count)
        }
        standardAdapter.show(standards, pickedId = standards.firstOrNull()?.id)
        when {
            answer == null -> showNothing(message = null, onTryAgain = { standardsRequest.ask(yearId) })
            standards.isEmpty() -> showNothing(answer.message)
            else -> showContent()
        }
    }

    override fun onContinue() {
        val standard = sections.firstOrNull { it.standardId in standardAdapter.pickedIds }
        if (standard == null) {
            Toast.makeText(this, R.string.please_select_a_standard_to_continue, Toast.LENGTH_SHORT).show()
            return
        }
        Constant.isAllStandardSections = sections
        Constant.isSelectedStandardId = standard.standardId
        Constant.isSelectedStandardName = standard.standardName
        startActivity(Intent(this, SectionActivity::class.java))
    }
}
