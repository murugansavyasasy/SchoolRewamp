package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.view.View
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Hostel.OneViewHostelData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFeeSplitBinder
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewOptionalParams
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.StudentOneViewHostelBinding

/**
 * Student One View → Hostel. One API (reporting URL, access token, required params only):
 * GET api/student-one-view-report/hostel → room card + hostel fee card.
 * hostel_name "" means no room is allocated → empty state instead of the cards (design note).
 */
class StudentOneViewHostel : BaseActivity<StudentOneViewHostelBinding>() {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_SUBTITLE = "student_subtitle"   // "Name · Class – Section"
    }

    override fun getViewBinding(): StudentOneViewHostelBinding {
        return StudentOneViewHostelBinding.inflate(layoutInflater)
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

        // Toolbar: "Hostel" + "Name · Class – Section"
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.one_view_hostel)
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        binding.toolbarLayout.lblSchoolName.text = subtitle
        binding.toolbarLayout.lblSchoolName.visibility =
            if (subtitle.isBlank()) View.GONE else View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        appViewModel!!.oneViewHostel?.observe(this) { response ->
            Constant.hideLoading(this)
            val data = response?.data?.firstOrNull()
            when {
                response == null ->
                    showError(getString(R.string.something_went_wrong_please_try_again_later))

                !response.status || data == null ->
                    showError(response.message ?: getString(R.string.no_data_found))

                data.hostel_name.isNullOrBlank() ->
                    showError(getString(R.string.one_view_ho_no_room))

                else -> bindHostel(data)
            }
        }

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        Constant.showLoading(this)
        appViewModel!!.getOneViewHostel(isAccessToken, studentId, academicYearId, optionalParams.isOlderDetails, countryId, this)
    }

    private fun bindHostel(data: OneViewHostelData) {
        binding.lytNoData.visibility = View.GONE
        binding.svContent.visibility = View.VISIBLE

        // Room card
        binding.lblHostelName.text = data.hostel_name?.trim()
        binding.lblRoomNo.text = data.room_no.orDash()
        binding.lblBedNo.text = data.bed_no.orDash()
        binding.lblFloorName.text = data.floor_name.orDash()
        bindRow(binding.rowRoomType, binding.lblRoomType, data.room_type)
        bindRow(binding.rowMess, binding.lblMessType, data.mess_type)

        // Hostel fee card
        OneViewFeeSplitBinder.bind(
            card = binding.cardHostelFee,
            title = getString(R.string.one_view_ho_hostel_fee),
            total = data.total_fee_amount,
            paid = data.total_paid_amount,
            pending = data.total_pending_amount,
            discount = data.total_discount_amount
        )
    }

    private fun bindRow(row: View, valueView: TextView, value: String?) {
        valueView.text = value?.trim().orEmpty()
        row.visibility = if (value.isNullOrBlank()) View.GONE else View.VISIBLE
    }

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        OneViewEmptyState.show(binding.emptyState, R.drawable.art_sr_hostel, message)
    }

    private fun String?.orDash(): String =
        if (this.isNullOrBlank()) getString(R.string.one_view_empty_value) else this.trim()
}
