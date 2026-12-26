package com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummary

import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummaryModel.AllClassData
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummaryModel.AllClassResponse
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummaryModel.className
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanViewSummary.LessonPlanViewDetails
import com.vs.schoolmessenger.School.LessonPlan.show
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.databinding.LessonPlanBinding

/** How far the lesson plans of each subject are: for all classes, and for the classes of this staff. */
class LessonPlan : BaseActivity<LessonPlanBinding>() {

    override fun getViewBinding(): LessonPlanBinding = LessonPlanBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var requestType = Constant.allclass
    private var classes = emptyList<AllClassData>()

    private val classAdapter = LessonPlanClassAdapter { LessonPlanViewDetails.open(this, it, requestType) }

    private val report = LatestRequest<String> { type ->
        Constant.showLoading(this)
        appViewModel?.getlpStaffReport(accessToken, type, this)
    }

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.rcyClasses.adapter = classAdapter
        setupTabs()
        setupSearch()

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getlpStaffReport?.observe(this, ::onLoaded)
        }
    }

    /** Also after a lesson plan was changed on the next page. */
    override fun onResume() {
        super.onResume()
        report.ask(requestType)
    }

    private fun setupTabs() {
        // Staff only have their own classes
        val hasOnlyMine = Constant.user_details?.staff_role == Constant.isStaffRole
        binding.lytTabs.isVisible = !hasOnlyMine
        if (hasOnlyMine) requestType = Constant.myclass
        binding.lblTabAll.setOnClickListener { choose(Constant.allclass) }
        binding.lblTabMine.setOnClickListener { choose(Constant.myclass) }
        binding.lytTabs.addOnLayoutChangeListener { _, start, _, end, _, oldStart, _, oldEnd, _ ->
            if (end - start != oldEnd - oldStart) binding.viewTabLine.x = tabLineX()
        }
        showTabs()
    }

    private fun choose(type: String) {
        if (type == requestType) return
        requestType = type
        showTabs()
        binding.viewTabLine.animate().x(tabLineX()).setDuration(TAB_MILLIS)
            .setInterpolator(FastOutSlowInInterpolator()).start()
        classes = emptyList()
        classAdapter.show(classes)
        binding.lytEmpty.root.isVisible = false
        binding.toolbarLayout.imgSearchToolBar.isVisible = false
        binding.lytSearch.close()
        report.ask(type)
    }

    private fun showTabs() {
        showTab(binding.lblTabAll, requestType == Constant.allclass)
        showTab(binding.lblTabMine, requestType == Constant.myclass)
    }

    private fun showTab(tab: TextView, isChosen: Boolean) {
        tab.isSelected = isChosen
        tab.typeface = ResourcesCompat.getFont(this, if (isChosen) R.font.app_font_bold else R.font.app_font_semibold)
        tab.setTextColor(ContextCompat.getColor(this, if (isChosen) R.color.sc_ink else R.color.sc_ink_muted))
    }

    private fun tabLineX(): Float {
        val tab = if (requestType == Constant.allclass) binding.lblTabAll else binding.lblTabMine
        return tab.left + (tab.width - binding.viewTabLine.width) / 2f
    }

    private fun setupSearch() {
        binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(R.string.sc_lp_search_classes)
        binding.lytSearch.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.lytSearch.edtSearch.setHint(R.string.sc_lp_search_classes)
        binding.lytSearch.edtSearch.doAfterTextChanged { if (classes.isNotEmpty()) showClasses() }
    }

    private fun onLoaded(answer: AllClassResponse?) {
        if (!report.isAnswered()) return
        Constant.hideLoading(this)
        classes = answer?.takeIf { it.status }?.data.orEmpty()
        binding.toolbarLayout.imgSearchToolBar.isVisible = classes.isNotEmpty()
        if (classes.isEmpty()) showNothing(answer) else showClasses()
    }

    private fun showNothing(answer: AllClassResponse?) {
        classAdapter.show(emptyList())
        val message = answer?.message ?: getString(R.string.something_went_wrong_please_try_again_later)
        val isEveryClass = requestType == Constant.allclass
        // The help is about the template, so it only fits a message about the template
        val help = if (isEveryClass) R.string.sc_lp_empty_all else R.string.sc_lp_empty_mine
        binding.lytEmpty.show(
            message, help.takeIf { message.contains(TEMPLATE, ignoreCase = true) }, isEveryClass,
            onTryAgain = if (answer == null) ({ report.ask(requestType) }) else null
        )
    }

    private fun showClasses() {
        val search = binding.lytSearch.edtSearch.text.trim().toString()
        val found = classes.filter { subject ->
            listOf(subject.subject_name, subject.className, subject.staff_name)
                .any { it.orEmpty().contains(search, ignoreCase = true) }
        }
        classAdapter.show(found)
        if (found.isEmpty()) {
            binding.lytEmpty.show(getString(R.string.no_matching_lesson_plan_found), R.string.sc_nb_no_match_hint)
        } else {
            binding.lytEmpty.root.isVisible = false
        }
    }

    private companion object {
        const val TAB_MILLIS = 280L
        const val TEMPLATE = "template"
    }
}
