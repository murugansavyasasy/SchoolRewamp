package com.vs.schoolmessenger.Parent.Attendance.AttendanceReport

import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.RequestLeave.show
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.AttendanceReportParentBinding

/** Leave History: the days on which the child was absent. */
class AttendanceReport : BaseActivity<AttendanceReportParentBinding>() {

    private val dayAdapter = AttendanceReportAdapter()
    private var appViewModel: App? = null
    private var absentDays: List<AttendanceReportStudentData> = emptyList()

    override fun getViewBinding() = AttendanceReportParentBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.leave_history))
        keepContentAboveKeyboard()
        binding.rcyAbsentDays.adapter = dayAdapter
        binding.lytNone.lytGhosts.isVisible = false
        setupSearch()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isChildAttendanceReport?.observe(this, ::onDaysAnswered)
        }
        loadDays()
    }

    private fun setupSearch() {
        binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(R.string.sc_lv_search_history)
        binding.search.edtSearch.setHint(R.string.sc_lv_search_history)
        binding.search.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.search.edtSearch.doAfterTextChanged { if (absentDays.isNotEmpty()) showDays() }
    }

    private fun loadDays() {
        val token = SharedPreference.getChildDetails(this)?.access_token ?: return
        binding.lytNone.root.isVisible = false
        Constant.showLoading(this)
        appViewModel?.getChildAttendanceReport(token, this)
    }

    private fun onDaysAnswered(answer: ChildAttendanceResponse?) {
        Constant.hideLoading(this)
        // Gson leaves the list null when the API does not send it
        absentDays = answer?.takeIf { it.status }?.data.orEmpty()
        binding.toolbarLayout.imgSearchToolBar.isVisible = absentDays.isNotEmpty()
        when {
            absentDays.isNotEmpty() -> showDays()
            answer == null -> {
                binding.search.close()
                binding.lytNone.show(getString(R.string.Something_went_wrong_Please_try_again), ::loadDays)
            }
            else -> {
                binding.search.close()
                binding.lytNone.show(answer.message.orEmpty().ifBlank { getString(R.string.no_list_found) })
            }
        }
    }

    private fun showDays() {
        val search = binding.search.edtSearch.text.toString().trim()
        val found = absentDays.filter { day ->
            listOf(day.date.orEmpty(), Constant.convertDateTimeFormat(day.date.orEmpty()), day.day.orEmpty())
                .any { it.contains(search, ignoreCase = true) }
        }
        if (found.isEmpty()) binding.lytNone.show(getString(R.string.no_list_found))
        else binding.lytNone.root.isVisible = false
        dayAdapter.show(found)
    }
}
