package com.vs.schoolmessenger.School.DailyCollection

import android.view.View.MeasureSpec
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import com.google.android.flexbox.FlexboxLayout
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.DailyCollection.DailyCollectionModel.DailyCollectionReportResponse
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.DailyCollectionBinding
import java.util.Locale

/** Fees collected between two dates, by fee category, class or payment mode. */
class DailyCollection : BaseActivity<DailyCollectionBinding>() {

    /** [apiType] is the "type" of the daily-collection API. */
    private enum class GroupBy(val apiType: String, val helpText: Int) {
        CATEGORY(Constant.one, R.string.sc_fc_help_category),
        CLASS(Constant.two, R.string.sc_fc_help_class),
        MODE(Constant.three, R.string.sc_fc_help_mode)
    }

    private data class ReportRequest(val groupBy: GroupBy, val dates: FeeCollectionDates)

    private lateinit var locale: Locale
    private lateinit var receipt: FeeCollectionReceipt
    private var appViewModel: App? = null
    private var accessToken = ""
    private var countryId = ""

    private var groupBy = GroupBy.CATEGORY
    private var dates = FeeCollectionDates.today()
    private val latestRequest = LatestRequest<ReportRequest> { requestReport(it) }

    override fun getViewBinding(): DailyCollectionBinding = DailyCollectionBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        locale = ScPickerSheet.localeOf(this)
        receipt = FeeCollectionReceipt(binding)

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        countryId = SharedPreference.getCountryId(this).toString()
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name.orEmpty()
        binding.toolbarLayout.lblSchoolName.typeface = ResourcesCompat.getFont(this, R.font.app_font_semibold)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel?.init()
        appViewModel?.isGetDailyCollectionReport?.observe(this) { onReportLoaded(it) }

        chips().forEach { (chip, group) -> chip.setOnClickListener { showGroups(group) } }
        binding.lnrFrom.setOnClickListener { pickDates(isTo = false) }
        binding.lnrTo.setOnClickListener { pickDates(isTo = true) }
        binding.lblChangeDates.setOnClickListener { pickDates(isTo = false) }
        binding.lblTryAgain.setOnClickListener { loadReport() }
        loadReport()
    }

    // ---- Filter ----

    private fun chips() = mapOf(
        binding.lblCategory to GroupBy.CATEGORY,
        binding.lblClass to GroupBy.CLASS,
        binding.lblMode to GroupBy.MODE
    )

    private fun showGroups(group: GroupBy) {
        if (groupBy == group) return
        groupBy = group
        loadReport()
    }

    private fun pickDates(isTo: Boolean) {
        FeeCollectionDatesSheet(this, dates, isTo) {
            dates = it
            loadReport()
        }.show()
    }

    private fun showFilter() {
        chips().forEach { (chip, group) -> chip.isSelected = group == groupBy }
        showDay(dates.from, binding.lblFromDate, binding.lblFromDay)
        showDay(dates.to, binding.lblToDate, binding.lblToDay)
        val count = dates.dayCount
        binding.lblDayCount.text =
            if (count == 1) getString(R.string.one_view_att_one_day)
            else getString(R.string.one_view_att_n_days, count.toString())
        keepDayCountReadable()
    }

    private fun showDay(day: Long, lblDate: TextView, lblDay: TextView) {
        lblDate.text = FeeCollectionDates.text(day, FeeCollectionDates.FULL, locale)
        lblDay.text = FeeCollectionDates.text(day, FeeCollectionDates.WEEKDAY, locale)
    }

    /** The line between the dates never gets shorter than its text; on a small screen the To date moves below. */
    private fun keepDayCountReadable() {
        val unlimited = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        binding.lblDayCount.measure(unlimited, unlimited)
        binding.lnrDays.updateLayoutParams<FlexboxLayout.LayoutParams> {
            minWidth = binding.lblDayCount.measuredWidth + 2 * resources.getDimensionPixelSize(R.dimen.sixteen)
        }
    }

    // ---- Report ----

    private fun loadReport() {
        showFilter()
        binding.frmReport.isVisible = false
        binding.lnrEmpty.isVisible = false
        Constant.showLoading(this)
        latestRequest.ask(ReportRequest(groupBy, dates))
    }

    private fun requestReport(request: ReportRequest) {
        appViewModel?.isGetDailyCollectionReport(
            accessToken,
            request.groupBy.apiType,
            FeeCollectionDates.apiText(request.dates.from),
            FeeCollectionDates.apiText(request.dates.to),
            countryId,
            this
        )
    }

    private fun onReportLoaded(response: DailyCollectionReportResponse?) {
        if (response != null) addRewardPoints()
        if (!latestRequest.isAnswered()) return
        Constant.hideLoading(this)
        val report = if (response?.status == true) response.data.orEmpty() else emptyList()
        val groups = report.flatMap { it.collections.orEmpty() }
        when {
            response == null -> showEmpty(getString(R.string.Something_went_wrong_Please_try_again), canRetry = true)
            groups.isNotEmpty() -> {
                binding.frmReport.isVisible = true
                receipt.show(report.first().total_collection.orEmpty(), groups, dates.shortText(locale))
            }
            response.status || response.message.isNullOrBlank() ->
                showEmpty(getString(R.string.sc_fc_no_data), canRetry = false)
            else -> showEmpty(response.message, canRetry = false)
        }
    }

    private fun showEmpty(message: String, canRetry: Boolean) {
        binding.lblEmptyDates.text = dates.shortText(locale)
        binding.lblEmpty.text = message
        binding.lblEmptyHelp.setText(groupBy.helpText)
        binding.lblEmptyHelp.isVisible = !canRetry
        binding.lblChangeDates.isVisible = !canRetry
        binding.lblTryAgain.isVisible = canRetry
        binding.lnrEmpty.isVisible = true
        binding.lnrEmptyReceipt.print()
    }

    private fun addRewardPoints() {
        val points = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@DailyCollection))
            addProperty(APIKeyNames.activity, Constant.add_points_view_collections)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", points, this)
    }
}
