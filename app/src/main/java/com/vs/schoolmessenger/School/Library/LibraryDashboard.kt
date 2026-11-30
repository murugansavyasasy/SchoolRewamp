package com.vs.schoolmessenger.School.Library

import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.LibraryViewBinding

/**
 * Library home screen logic, shared by
 *  - staff login  -> [LibraryActivity]   : staff token, issued-book-list-staff, "Staff" card
 *  - parent login -> StudentLibrary      : child token, issued-book-list-students, "Students" card
 */
class LibraryDashboard(
    private val activity: AppCompatActivity,
    private val binding: LibraryViewBinding,
    private val isParent: Boolean
) : View.OnClickListener {

    private val appViewModel: App = ViewModelProvider(activity)[App::class.java].also { it.init() }
    private val accessToken = LibUtils.accessToken(activity, isParent)

    private var borrowers: List<LibBorrower> = emptyList()

    fun setup() {
        LibUtils.applyInsets(activity, binding.main, binding.lytHeader)

        // only one "Issued books" card: Students for parent, Staff for staff
        LibUtils.showOrGone(binding.cardStudents, isParent)
        LibUtils.showOrGone(binding.cardStaff, !isParent)

        binding.imgBack.setOnClickListener(this)
        binding.cardStudents.setOnClickListener(this)
        binding.cardStaff.setOnClickListener(this)
        binding.rowTransactionHistory.setOnClickListener(this)
        binding.rowFineReport.setOnClickListener(this)

        observe()
        bindSummary()
    }

    /** Call from onResume so the numbers refresh after returning from a sub screen. */
    fun load() {
        Constant.showLoading(activity)
        if (isParent) {
            appViewModel.getissuedbookstudents(accessToken, activity)
        } else {
            appViewModel.getissuedbookstaff(accessToken, activity)
        }
    }

    private fun observe() {
        if (isParent) {
            appViewModel.getissuedbookstudents?.observe(activity) { response ->
                borrowers = response?.takeIf { it.status }?.data.orEmpty().map { it.toBorrower() }
                onLoaded(response == null)
            }
        } else {
            appViewModel.getissuedbookstaff?.observe(activity) { response ->
                borrowers = response?.takeIf { it.status }?.data.orEmpty().map { it.toBorrower() }
                onLoaded(response == null)
            }
        }
    }

    private fun onLoaded(failed: Boolean) {
        Constant.hideLoading(activity)
        if (failed) {
            Toast.makeText(
                activity,
                activity.getString(R.string.something_went_wrong_please_try_again_later),
                Toast.LENGTH_SHORT
            ).show()
        }
        bindSummary()
    }

    private fun bindSummary() {
        val res = activity.resources
        val total = borrowers.sumOf { it.books.size }
        val overdue = borrowers.sumOf { it.overdueCount }
        val onLoan = total - overdue

        // ---- header card ----
        binding.tvBooksOutCount.text = total.toString()
        binding.tvBooksOutLabel.text =
            res.getQuantityString(R.plurals.lib_books_count, total, total).substringAfter(' ')
        binding.tvOnLoanLegend.text = activity.getString(R.string.lib_n_on_loan, onLoan)
        binding.tvOverdueLegend.text = activity.getString(R.string.lib_n_overdue, overdue)
        // overdue legend only when something is overdue (as in the design)
        (binding.tvOverdueLegend.parent as? LinearLayout)?.let { legend ->
            val idx = legend.indexOfChild(binding.tvOverdueLegend)
            if (idx > 0) LibUtils.showOrGone(legend.getChildAt(idx - 1), overdue > 0)
        }
        LibUtils.showOrGone(binding.tvOverdueLegend, overdue > 0)

        if (overdue > 0) {
            binding.tvHeaderOverdue.visibility = View.VISIBLE
            binding.tvHeaderOverdue.text = activity.getString(R.string.lib_n_overdue, overdue)
            LibUtils.stylePill(
                binding.tvHeaderOverdue, R.color.lib_overdue_bg, R.color.lib_overdue_text,
                R.drawable.lib_ic_alert
            )
        } else {
            binding.tvHeaderOverdue.visibility = View.GONE
        }

        // progress bar: on loan | overdue
        setBarWeight(binding.vOnLoanBar, if (total == 0) 1f else onLoan.toFloat())
        setBarWeight(binding.vOverdueBar, overdue.toFloat())
        LibUtils.showOrGone(binding.vOnLoanBar, onLoan > 0 || total == 0)
        LibUtils.showOrGone(binding.vOverdueBar, overdue > 0)
        LibUtils.showOrGone(binding.vBarGap, onLoan > 0 && overdue > 0)

        // ---- issued books card ----
        val books = res.getQuantityString(R.plurals.lib_books_count, total, total)
        if (isParent) {
            binding.tvStudentsSummary.text = LibUtils.joinDot(
                books,
                res.getQuantityString(R.plurals.lib_students_count, borrowers.size, borrowers.size)
            )
            bindOverduePill(binding.tvStudentsOverdue, overdue)
        } else {
            binding.tvStaffSummary.text = LibUtils.joinDot(
                books,
                res.getQuantityString(R.plurals.lib_staff_member_count, borrowers.size, borrowers.size)
            )
            bindOverduePill(binding.tvStaffOverdue, overdue)
        }
    }

    private fun bindOverduePill(tv: TextView, count: Int) {
        if (count > 0) {
            tv.text = activity.getString(R.string.lib_n_overdue, count)
            LibUtils.stylePill(tv, R.color.lib_overdue_bg, R.color.lib_overdue_text, R.drawable.lib_ic_alert)
        } else {
            tv.text = activity.getString(R.string.lib_none_overdue)
            LibUtils.stylePill(tv, R.color.lib_neutral_pill, R.color.lib_neutral_text)
        }
    }

    private fun setBarWeight(view: View, weight: Float) {
        val lp = view.layoutParams as LinearLayout.LayoutParams
        lp.weight = weight
        view.layoutParams = lp
    }

    private fun open(target: Class<*>) {
        activity.startActivity(
            Intent(activity, target).putExtra(LibUtils.EXTRA_IS_PARENT, isParent)
        )
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imgBack -> activity.onBackPressedDispatcher.onBackPressed()
            R.id.cardStudents, R.id.cardStaff -> open(IssuedBooksActivity::class.java)
            R.id.rowTransactionHistory -> open(TransactionHistoryActivity::class.java)
            R.id.rowFineReport -> open(FineReportActivity::class.java)
        }
    }
}
