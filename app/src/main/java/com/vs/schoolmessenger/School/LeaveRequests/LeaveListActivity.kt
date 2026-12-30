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
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.LeaveRequestsBinding

/** Leave applications by month, filtered by status and search. Every page adds its own API calls and buttons. */
abstract class LeaveListActivity : BaseActivity<LeaveRequestsBinding>() {

    private lateinit var tabs: LeaveTabs
    private val leaveAdapter by lazy { LeaveRequestAdapter(buttons, ::onButton, onOpen) }
    protected var appViewModel: App? = null
        private set
    protected var accessToken = ""
        private set
    private var months: List<LeaveMonth> = emptyList()

    /** Opens the details of an application; null when the page has none. */
    protected open val onOpen: ((LeaveApplication) -> Unit)? = null

    /** The two buttons of an application that waits. */
    protected abstract val buttons: LeaveButtons

    /** The page behind this one. */
    protected open val pageBefore: Class<*> = SchoolDashboard::class.java

    /** A button of a card: [isMain] for the second one, the filled one. */
    protected abstract fun onButton(leave: LeaveApplication, isMain: Boolean)

    /** Observes the answers and hands the applications to [onLeavesLoaded]. */
    protected abstract fun observeAnswers(app: App)

    protected abstract fun requestLeaves(app: App, accessToken: String)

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
        binding.rcyleaverequest.pointOut(
            leaveAdapter.currentList.indexOfFirst { it is LeaveRow.Application && it.leave.id == leaveId }
        )
    }

    /** [change] gives every application in its new form, or null when it is gone. */
    protected fun changeLeaves(change: (LeaveApplication) -> LeaveApplication?) =
        onLeavesLoaded(months.map { LeaveMonth(it.name, it.applications.mapNotNull(change)) }, message = null)

    override fun onBackPressed() {
        super.onBackPressed()
        val intent = Intent(this, pageBefore)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }
}
