package com.vs.schoolmessenger.School.ExamReview.Activity

import android.content.Intent
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIdsResponse
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.StandardResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ClassTest.pickYear
import com.vs.schoolmessenger.School.ClassTest.toStandardSections
import com.vs.schoolmessenger.School.ExamReview.Adapter.AnalysisStudentAdapter
import com.vs.schoolmessenger.School.PTM.DataClass.StandardSection
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeSchoolOfNotification
import com.vs.schoolmessenger.databinding.ExamStandardSelectBinding

/** Class set analysis: the year, the class and the student. */
class ExamStandardActivity : BaseActivity<ExamStandardSelectBinding>() {

    /** The students of a section in a year. */
    private data class Group(val sectionId: String, val yearId: Int)

    override fun getViewBinding(): ExamStandardSelectBinding = ExamStandardSelectBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var yearId = 0
    private var classes = emptyList<StandardSection>()
    private var chosenClass: StandardSection? = null
    private var student: NameAndIds? = null

    private val classesRequest = LatestRequest(::loadClasses)
    private val studentsRequest = LatestRequest(::loadStudents)

    private val studentAdapter = AnalysisStudentAdapter { picked ->
        student = picked
        binding.btnSelectSet.isEnabled = true
    }

    private val accessToken: String
        get() = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()

    override fun setupViews() {
        Constant.clearClassTestFlowData()
        takeSchoolOfNotification()
        super.setupViews()
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, getString(R.string.class_set_analysis), isParent = false
        )
        binding.rvStudents.adapter = studentAdapter
        binding.btnSelectSet.isEnabled = false
        binding.btnSelectSet.setOnClickListener { openSets() }
        binding.lblClass.setOnClickListener {
            ScDropdown.show(it, classes.map(::nameOf), classes.indexOf(chosenClass)) { index -> choose(classes[index]) }
        }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isStandardSectionList?.observe(this, ::onClassesLoaded)
            it.isStudentList?.observe(this, ::onStudentsLoaded)
        }
        val hasYear = binding.lytYear.pickYear {
            yearId = it.id
            classesRequest.ask(yearId)
        }
        if (!hasYear) showNothing(getString(R.string.no_data_available))
    }

    private fun nameOf(section: StandardSection) = "${section.standardName} - ${section.sectionName}"

    private fun loadClasses(yearId: Int) {
        Constant.showLoading(this)
        appViewModel?.isGetStandardSection(accessToken, yearId, this)
    }

    private fun onClassesLoaded(answer: StandardResponse?) {
        Constant.hideLoading(this)
        if (!classesRequest.isAnswered()) return
        classes = answer?.takeIf { it.status }?.data.orEmpty().toStandardSections()
        binding.lytClass.isVisible = classes.isNotEmpty()
        val first = classes.firstOrNull()
        when {
            first != null -> choose(first)
            answer == null -> showNothing(message = null) { classesRequest.ask(yearId) }
            else -> showNothing(answer.message)
        }
    }

    private fun choose(section: StandardSection) {
        chosenClass = section
        binding.lblClass.text = nameOf(section)
        showStudents(emptyList())
        studentsRequest.ask(Group(section.sectionId, yearId))
    }

    private fun loadStudents(group: Group) {
        Constant.showLoading(this)
        appViewModel?.isGetStudentList(accessToken, group.sectionId, group.yearId, this)
    }

    private fun onStudentsLoaded(answer: NameAndIdsResponse?) {
        Constant.hideLoading(this)
        if (!studentsRequest.isAnswered()) return
        val students = answer?.takeIf { it.status }?.data.orEmpty()
        showStudents(students)
        when {
            answer == null -> showNothing(message = null) { chosenClass?.let(::choose) }
            students.isEmpty() -> showNothing(answer.message)
        }
    }

    private fun showStudents(students: List<NameAndIds>) {
        student = null
        binding.btnSelectSet.isEnabled = false
        binding.lytEmpty.root.isVisible = false
        studentAdapter.show(students)
    }

    private fun showNothing(message: String?, onTryAgain: (() -> Unit)? = null) {
        showStudents(emptyList())
        binding.lytEmpty.showSign(
            message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.something_went_wrong_please_try_again_later),
            icon = R.drawable.ic_sc_student_duo, onTryAgain = onTryAgain
        )
    }

    private fun openSets() {
        val section = chosenClass ?: return
        Constant.isSelectedStandardId = section.standardId
        Constant.isSelectedStandardName = section.standardName
        Constant.isSelectedSections = listOf(section)
        Constant.isSelectedStudent = student
        startActivity(Intent(this, SelectExamActivity::class.java))
    }
}
