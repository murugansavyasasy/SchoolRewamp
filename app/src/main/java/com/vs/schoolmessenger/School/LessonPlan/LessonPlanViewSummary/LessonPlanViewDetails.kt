package com.vs.schoolmessenger.School.LessonPlan.LessonPlanViewSummary

import android.content.Context
import android.content.Intent
import android.view.View
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanForm
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanStatus
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummaryModel.AllClassData
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummaryModel.className
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanViewSummaryModel.LessonPlanViewSummaryItem
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanViewSummaryModel.LessonPlanViewSummaryResponse
import com.vs.schoolmessenger.School.LessonPlan.jsonBody
import com.vs.schoolmessenger.School.LessonPlan.show
import com.vs.schoolmessenger.School.LessonPlan.showProgress
import com.vs.schoolmessenger.School.LessonPlan.status
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.databinding.ItemLessonPlanStatusBinding
import com.vs.schoolmessenger.databinding.LessonplanViewDetailsBinding
import org.json.JSONObject

/** The lesson plans of one subject, opened from LessonPlan. Create and delete are only for my own classes. */
class LessonPlanViewDetails : BaseActivity<LessonplanViewDetailsBinding>() {

    override fun getViewBinding(): LessonplanViewDetailsBinding = LessonplanViewDetailsBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var sectionSubjectId = "" // section_subject_id of the staff report
    private var requestType = "" // the tab it was opened from
    private var lessonPlans = emptyList<LessonPlanViewSummaryItem>()
    private var status: LessonPlanStatus? = null // null = all

    private val lessonPlanAdapter = LessonPlanAdapter(::openOptions)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        val subject = Gson().fromJson(intent.getStringExtra(EXTRA_SUBJECT), AllClassData::class.java)
        requestType = intent.getStringExtra(EXTRA_REQUEST_TYPE).orEmpty()
        sectionSubjectId = subject?.section_subject_id.orEmpty()
        if (sectionSubjectId.isEmpty() || requestType.isEmpty()) {
            finish()
            return
        }

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.lblParentToolBar.setText(R.string.lesson_plan)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        showSubject(subject)
        setupSearch()
        binding.rcyLessonPlans.adapter = lessonPlanAdapter
        binding.btnCreate.setOnClickListener { LessonPlanForm.openToCreate(this, sectionSubjectId, requestType) }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getlpViewReport?.observe(this, ::onLoaded)
            it.islessonplandelete?.observe(this) { answer -> onDeleted(answer?.status == true, answer?.message) }
        }
    }

    /** Also after a lesson plan was created or changed. */
    override fun onResume() {
        super.onResume()
        if (!isFinishing) loadLessonPlans()
    }

    private fun showSubject(subject: AllClassData) {
        binding.lblSubject.text = subject.subject_name
        binding.lblClass.text = subject.className
        binding.lblStaff.text = subject.staff_name
        binding.lblStaff.isVisible = !subject.staff_name.isNullOrBlank()
        binding.lytProgress.showProgress(subject)
    }

    private fun setupSearch() {
        binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(R.string.sc_lp_search_plans)
        binding.lytSearch.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.lytSearch.edtSearch.setHint(R.string.sc_lp_search_plans)
        binding.lytSearch.edtSearch.doAfterTextChanged { if (lessonPlans.isNotEmpty()) showLessonPlans() }
    }

    private fun loadLessonPlans() {
        Constant.showLoading(this)
        appViewModel?.getlpViewReport(accessToken, sectionSubjectId, ALL_STATUSES, this)
    }

    private fun onLoaded(answer: LessonPlanViewSummaryResponse?) {
        Constant.hideLoading(this)
        lessonPlans = answer?.takeIf { it.status }?.data.orEmpty()
        val hasPlans = lessonPlans.isNotEmpty()
        binding.lytFooter.isVisible = requestType == Constant.myclass && answer != null
        binding.toolbarLayout.imgSearchToolBar.isVisible = hasPlans
        binding.scrollStatus.isVisible = hasPlans
        if (answer != null) showCount()
        if (hasPlans) {
            showStatuses()
            showLessonPlans()
        } else {
            lessonPlanAdapter.show(emptyList())
            binding.lytEmpty.show(
                answer?.message ?: getString(R.string.something_went_wrong_please_try_again_later),
                onTryAgain = if (answer == null) ::loadLessonPlans else null
            )
        }
    }

    /** Counted from the list, so that it also fits after a change on this page. */
    private fun showCount() {
        val total = lessonPlans.size
        val completed = lessonPlans.count { it.status == LessonPlanStatus.COMPLETED }
        val percent = if (total == 0) 0 else completed * 100 / total
        binding.lytProgress.showProgress(completed, total, "$completed / $total", percent)
    }

    /** All and each status, with its number of lesson plans. */
    private fun showStatuses() {
        binding.lytStatus.removeAllViews()
        (listOf<LessonPlanStatus?>(null) + LessonPlanStatus.entries).forEach { item ->
            val count = if (item == null) lessonPlans.size else lessonPlans.count { it.status == item }
            val chip = ItemLessonPlanStatusBinding.inflate(layoutInflater, binding.lytStatus, true).root
            chip.text = getString(R.string.sc_lp_status_count, getString(item?.label ?: R.string.all), count)
            chip.tag = item
            chip.isSelected = item == status
            chip.setOnClickListener { choose(item) }
        }
    }

    private fun choose(chosen: LessonPlanStatus?) {
        status = chosen
        binding.lytStatus.children.forEach { it.isSelected = it.tag == chosen }
        showLessonPlans()
        binding.rcyLessonPlans.scrollToPosition(0)
    }

    /** The lesson plans with the chosen status that fit the search. */
    private fun showLessonPlans() {
        val search = binding.lytSearch.edtSearch.text.trim().toString()
        val found = lessonPlans.withIndex().filter { (_, plan) ->
            (status == null || plan.status == status) && fits(plan, search)
        }
        lessonPlanAdapter.show(found)
        when {
            found.isNotEmpty() -> binding.lytEmpty.root.isVisible = false
            search.isEmpty() -> binding.lytEmpty.show(getString(R.string.no_lesson_plans_found))
            else -> binding.lytEmpty.show(
                getString(R.string.no_matching_lesson_plan_found), R.string.sc_nb_no_match_hint
            )
        }
    }

    private fun fits(plan: LessonPlanViewSummaryItem, search: String) = search.isEmpty() || plan.details.orEmpty()
        .any { it.name.orEmpty().contains(search, true) || it.value.orEmpty().contains(search, true) }

    private fun openOptions(lessonPlan: LessonPlanViewSummaryItem, button: View) {
        val id = lessonPlan.particular_id ?: return
        val options = buildList {
            add(R.string.edit to {
                LessonPlanForm.openToEdit(this@LessonPlanViewDetails, id, requestType)
            })
            if (requestType == Constant.myclass) add(R.string.delete to { askToDelete(id) })
        }
        ScDropdown.show(button, options.map { getString(it.first) }, selected = -1) { options[it].second() }
    }

    private fun askToDelete(id: String) = PtmPopups.confirm(
        this, getString(R.string.confirmation), getString(R.string.are_you_sure_you_want_to_delete_this_lesson_plan)
    ) {
        Constant.showLoading(this)
        val request = JSONObject().put(APIKeyNames.particular_id, id)
        appViewModel?.islessonplandelete(accessToken, request.jsonBody(), this)
    }

    private fun onDeleted(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        PtmPopups.message(
            this, getString(if (isDone) R.string.sc_tp_success_title else R.string.fail),
            message ?: getString(R.string.something_went_wrong_please_try_again_later)
        )
        if (isDone) loadLessonPlans()
    }

    companion object {
        private const val EXTRA_SUBJECT = "subject"
        private const val EXTRA_REQUEST_TYPE = "request_type"
        private const val ALL_STATUSES = 0

        /** [requestType] is the tab: Constant.allclass or Constant.myclass. */
        fun open(context: Context, subject: AllClassData, requestType: String) = context.startActivity(
            Intent(context, LessonPlanViewDetails::class.java)
                .putExtra(EXTRA_SUBJECT, Gson().toJson(subject))
                .putExtra(EXTRA_REQUEST_TYPE, requestType)
        )
    }
}
