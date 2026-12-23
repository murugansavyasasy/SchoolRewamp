package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Transport.OneViewTransportData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFeeSplitBinder
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewOptionalParams
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.StudentOneViewTransportBinding

/**
 * Student One View → Transport. One API (reporting URL, access token, required params only):
 * GET api/student-one-view-report/transport → route card + transport fee card.
 *
 * The API gives formatted amounts only, so the paid / pending / discount split of the bar is
 * worked out here as amount ÷ total_fee_amount.
 */
class StudentOneViewTransport : BaseActivity<StudentOneViewTransportBinding>() {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_SUBTITLE = "student_subtitle"   // "Name · Class – Section"
    }

    override fun getViewBinding(): StudentOneViewTransportBinding {
        return StudentOneViewTransportBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""
    private var studentId = -1
    private var academicYearId = -1
    private var countryId = 0   // SharedPreference country (formats the fee amounts)
    private var optionalParams = OneViewOptionalParams.NONE   // from One View (profile / StudentReport)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        isAccessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
        countryId = SharedPreference.getCountryId(this)
        studentId = intent.getIntExtra(EXTRA_STUDENT_ID, -1)
        academicYearId = intent.getIntExtra(EXTRA_ACADEMIC_YEAR_ID, -1)
        optionalParams = OneViewOptionalParams.fromIntent(intent)   // is_older_details / fee_category_id

        // Toolbar: "Transport" + "Name · Class – Section"
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.one_view_transport)
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        binding.toolbarLayout.lblSchoolName.text = subtitle
        binding.toolbarLayout.lblSchoolName.visibility =
            if (subtitle.isBlank()) View.GONE else View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        appViewModel!!.oneViewTransport?.observe(this) { response ->
            Constant.hideLoading(this)
            val data = response?.data?.firstOrNull()
            when {
                response == null ->
                    showError(getString(R.string.something_went_wrong_please_try_again_later))

                !response.status || data == null ->
                    showError(response.message ?: getString(R.string.no_data_found))

                else -> bindTransport(data)
            }
        }

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        Constant.showLoading(this)
        appViewModel!!.getOneViewTransport(isAccessToken, studentId, academicYearId, optionalParams.isOlderDetails, countryId, this)
    }

    private fun bindTransport(data: OneViewTransportData) {
        binding.lytNoData.visibility = View.GONE
        binding.svContent.visibility = View.VISIBLE
        bindRoute(data)
        bindFee(data)
    }

    // ---------------------------------------------------------------- route card

    private fun bindRoute(data: OneViewTransportData) {
        binding.lblRouteName.text =
            data.route_name?.takeIf { it.isNotBlank() } ?: getString(R.string.one_view_empty_value)
        bindRow(binding.rowStop, binding.lblStopName, data.stop_name)
        bindRow(binding.rowFeeType, binding.lblFeeType, data.route_fee_type_name)

        // "June, July" → one chip per month
        val months = data.month_given.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        binding.flexMonths.removeAllViews()
        val inflater = LayoutInflater.from(this)
        months.forEach { month ->
            val chip = inflater.inflate(R.layout.item_one_view_month_chip, binding.flexMonths, false) as TextView
            chip.text = month
            binding.flexMonths.addView(chip)
        }
        binding.rowMonths.visibility = if (months.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun bindRow(row: View, valueView: TextView, value: String?) {
        valueView.text = value?.trim().orEmpty()
        row.visibility = if (value.isNullOrBlank()) View.GONE else View.VISIBLE
    }

    // ---------------------------------------------------------------- fee card

    private fun bindFee(data: OneViewTransportData) {
        OneViewFeeSplitBinder.bind(
            card = binding.cardTransportFee,
            title = getString(R.string.one_view_tr_transport_fee),
            total = data.total_fee_amount,
            paid = data.total_paid_amount,
            pending = data.total_pending_amount,
            discount = data.total_discount_amount
        )
    }

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        OneViewEmptyState.show(binding.emptyState, R.drawable.art_sr_transport, message)
    }
}
