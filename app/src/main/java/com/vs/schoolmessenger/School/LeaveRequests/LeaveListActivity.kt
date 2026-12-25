package com.vs.schoolmessenger.School.LeaveRequests

import android.content.Intent
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveApproveRequest
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.LeaveRequestsBinding

/**
 * Leave applications by month, filtered by status and search, to approve or reject. The student page and the
 * staff page add their own API calls.
 */
abstract class LeaveListActivity : BaseActivity<LeaveRequestsBinding>() {

    /** A decision that was sent and waits for its answer. */
    private class Decision(val leave: LeaveApplication, val isApprove: Boolean)

    private lateinit var tabs: LeaveTabs
    private val leaveAdapter by lazy { LeaveRequestAdapter(::askToDecide, onOpen) }
    private var appViewModel: App? = null
    private var accessToken = ""
    private var months: List<LeaveMonth> = emptyList()
    private var sentDecision: Decision? = null

    /** Opens the details of an application; null when the page has none. */
    protected open val onOpen: ((LeaveApplication) -> Unit)? = null

    /** Observes the two answers and hands them to [onLeavesLoaded] and [onDecisionAnswered]. */
    protected abstract fun observeAnswers(app: App)

    protected abstract fun requestLeaves(app: App, accessToken: String)

    protected abstract fun sendDecision(app: App, accessToken: String, decision: LeaveApproveRequest)

    override fun getViewBinding() = LeaveRequestsBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        setupHeader(staff?.school_name.orEmpty())
        setupSearch()
        tabs = LeaveTabs(binding.scrollTabs, binding.lytTabs) {
            showLeaves { binding.rcyleaverequest.scrollToPosition(0) }
        }
        binding.rcyleaverequest.adapter = leaveAdapter
        binding.lblTryAgain.setOnClickListener { loadLeaves() }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            observeAnswers(it)
        }
    }

    private fun setupHeader(schoolName: String) = with(binding.toolbarLayout) {
        imgBack.setOnClickListener { onBackPressed() }
        lblParentToolBar.text = Constant.isSelectedMenuName
        lblSchoolName.isVisible = true
        lblSchoolName.text = schoolName
        lblSchoolName.typeface = ResourcesCompat.getFont(this@LeaveListActivity, R.font.app_font_semibold)
        lytTitleAndName.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginEnd = resources.getDimensionPixelSize(R.dimen.fourty) // a long title stays clear of the search icon
        }
        imgSearchToolBar.contentDescription = getString(R.string.sc_search)
        imgSearchToolBar.setOnClickListener { if (binding.lytSearch.isVisible) closeSearch() else openSearch() }
    }

    private fun setupSearch() {
        binding.imgCloseSearch.setOnClickListener { closeSearch() }
        binding.txtLeaveSearch.doAfterTextChanged { if (months.isNotEmpty()) showLeaves() }
    }

    private fun openSearch() {
        binding.lytSearch.isVisible = true
        binding.txtLeaveSearch.requestFocus()
        keyboard()?.showSoftInput(binding.txtLeaveSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeSearch() {
        binding.lytSearch.isVisible = false
        binding.txtLeaveSearch.text.clear()
        keyboard()?.hideSoftInputFromWindow(binding.txtLeaveSearch.windowToken, 0)
    }

    private fun keyboard() = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager

    protected fun loadLeaves() {
        val app = appViewModel ?: return
        binding.scrollEmpty.isVisible = false
        Constant.showLoading(this)
        requestLeaves(app, accessToken)
    }

    /** [loaded] is null when the server gave no answer; [message] is what the API says about an empty list. */
    protected fun onLeavesLoaded(loaded: List<LeaveMonth>?, message: String?) {
        Constant.hideLoading(this)
        months = loaded.orEmpty().filter { it.applications.isNotEmpty() }
        val hasLeaves = months.isNotEmpty()
        if (!hasLeaves) closeSearch()
        binding.scrollTabs.isVisible = hasLeaves
        binding.toolbarLayout.imgSearchToolBar.isVisible = hasLeaves
        when {
            hasLeaves -> showLeaves(::onLeavesShown)
            loaded == null -> showEmpty(getString(R.string.Something_went_wrong_Please_try_again), canRetry = true)
            else -> {
                binding.rcyleaverequest.isVisible = false
                showNoLeaves(message.orEmpty().ifBlank { getString(R.string.sc_leave_none) })
            }
        }
    }

    /** The page when nobody asked for leave. */
    protected open fun showNoLeaves(message: String) = showEmpty(message)

    /** The loaded applications are in the list. */
    protected open fun onLeavesShown() = Unit

    /** Shows the applications of the chosen tab and search; [onShown] runs when the list has them. */
    private fun showLeaves(onShown: () -> Unit = {}) {
        val search = binding.txtLeaveSearch.text.toString().trim()
        val rows = LeaveRow.of(months, tabs.selected, search)
        if (rows.isEmpty()) {
            showEmpty(
                if (search.isEmpty()) getString(tabs.selected.empty)
                else getString(R.string.sc_leave_no_match, search)
            )
        } else {
            binding.scrollEmpty.isVisible = false
            binding.rcyleaverequest.isVisible = true
        }
        leaveAdapter.submitList(rows) { onShown() }
    }

    private fun showEmpty(message: String, canRetry: Boolean = false) {
        binding.lblEmpty.text = message
        binding.lblTryAgain.isVisible = canRetry
        binding.scrollEmpty.isVisible = true
        binding.rcyleaverequest.isVisible = false
    }

    /** Moves to an application and marks it for a moment. */
    protected fun pointOut(leaveId: String) {
        val position = leaveAdapter.currentList.indexOfFirst { it is LeaveRow.Application && it.leave.id == leaveId }
        if (position == -1) return
        binding.rcyleaverequest.scrollToPosition(position)
        binding.rcyleaverequest.post {
            val card = binding.rcyleaverequest.findViewHolderForAdapterPosition(position)?.itemView ?: return@post
            card.softenWith(R.color.light_yellow_5)
            card.postDelayed({ card.backgroundTintList = null }, Constant.TIME_OUT)
        }
    }

    private fun askToDecide(leave: LeaveApplication, isApprove: Boolean) {
        val app = appViewModel ?: return
        LeaveSheets.confirm(this, leave, isApprove) {
            Constant.showLoading(this)
            sentDecision = Decision(leave, isApprove)
            sendDecision(app, accessToken, LeaveApproveRequest(leave.id, isApprove))
        }
    }

    protected fun onDecisionAnswered(isDone: Boolean, message: String?) {
        val decision = sentDecision ?: return
        sentDecision = null
        Constant.hideLoading(this)
        if (isDone) {
            val decided = decision.leave.decided(decision.isApprove)
            months = months.map { month ->
                LeaveMonth(month.name, month.applications.map { if (it.id == decided.id) decided else it })
            }
            showLeaves()
        }
        LeaveSheets.answer(this, decision.leave, decision.isApprove, isDone, message)
    }

    override fun onBackPressed() {
        super.onBackPressed()
        val intent = Intent(this, SchoolDashboard::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }
}
