package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFileType
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee.OneViewDiscountAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee.OneViewOnlinePaymentAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee.OneViewReceiptAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewDiscountsData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewFeeDetailsData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewOnlinePayment
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewReceiptItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewMoneySum
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewReceiptSlipDrawable
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewOptionalParams
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.StudentOneViewFeeBinding
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.widget.LinearLayout
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee.OneViewFeeCardBinder
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Chart.OneViewCollectedChartView
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewFeeItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewFeePaidDetail
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFeeFormat
import com.vs.schoolmessenger.databinding.ItemOneViewFeeCardBinding
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Student One View → Fee (reporting URL, access token, country_id on every call).
 *  - Fee details tab: fee-details (totals, fee breakdown with payments) and discounts
 *  - Payments tab: receipts (fee_category chips: All / 1 school / 2 transport / 3 hostel) and
 *    online-payments
 * Each tab's 2 APIs are called only the first time that tab is opened; re-tapping a tab or
 * switching back to an already-loaded tab makes no call.
 *
 * Fee details tab follows the "summary B timeline" design: summary card with a collected-over-
 * time chart, swipeable fee cards, discounts with their share. Amounts are always shown exactly
 * as the API formats them (₹, $, KD ...); derived values (chart, %, totals) use exact BigDecimal
 * maths via OneViewMoneySum and are hidden when the amounts cannot be read safely.
 */
class StudentOneViewFee : BaseActivity<StudentOneViewFeeBinding>() {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_SUBTITLE = "student_subtitle"     // "Name · Class – Section"

        // receipts fee_category values (API doc)
        private const val CATEGORY_SCHOOL = "1"
        private const val CATEGORY_TRANSPORT = "2"
        private const val CATEGORY_HOSTEL = "3"
    }

    override fun getViewBinding(): StudentOneViewFeeBinding {
        return StudentOneViewFeeBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""
    private var studentId = -1
    private var academicYearId = -1
    private var optionalParams = OneViewOptionalParams.NONE   // from One View (profile / StudentReport)
    private var countryId = 0

    // Each tab calls its 2 APIs only the first time it is opened (lazy, once).
    //  - Fee details: fee-details + discounts   - Payments: receipts + online-payments
    // A tab is marked loaded only when at least one of its calls succeeded, so a failed tab
    // retries when the user comes back to it from the other tab. Re-tapping the tab that is
    // already selected never calls anything.
    private var isDetailsTabSelected: Boolean? = null   // null = nothing selected yet
    private var detailsPending = 0
    private var paymentsPending = 0
    private var detailsLoaded = false
    private var paymentsLoaded = false
    private var detailsError: String? = null
    private var paymentsError: String? = null
    private var feeDetailsOk = false
    private var discountsOk = false
    private var receiptsOk = false
    private var onlineOk = false

    private var selectedCategory: String? = null     // null = All
    private lateinit var receiptAdapter: OneViewReceiptAdapter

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

        // Toolbar: "Fee" + "Name · Class – Section"
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.one_view_fee)
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        binding.toolbarLayout.lblSchoolName.text = subtitle
        binding.toolbarLayout.lblSchoolName.visibility =
            if (subtitle.isBlank()) View.GONE else View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Empty fee breakdown: taller card with the rupee mark; receipts summary: receipt paper
        val side = resources.getDimensionPixelSize(R.dimen.sixteen)
        val vertical = resources.getDimensionPixelSize(R.dimen.twenty_four)
        binding.emptyFees.root.setBackgroundResource(R.drawable.bg_sr_fee_empty)
        binding.emptyFees.root.setPadding(side, vertical, side, vertical)
        binding.lytReceiptSlip.background = OneViewReceiptSlipDrawable(this)
        binding.imgMessagePill.setImageDrawable(applicationInfo.loadIcon(packageManager))

        binding.rcyDiscounts.layoutManager = LinearLayoutManager(this)
        binding.rcyReceipts.layoutManager = LinearLayoutManager(this)
        binding.rcyOnlinePayments.layoutManager = LinearLayoutManager(this)
        receiptAdapter = OneViewReceiptAdapter { receipt -> openReceipt(receipt) }
        binding.rcyReceipts.adapter = receiptAdapter

        binding.tabFeeDetails.setOnClickListener { selectTab(details = true) }
        binding.tabPayments.setOnClickListener { selectTab(details = false) }

        binding.chipCategoryAll.setOnClickListener { selectCategory(null) }
        binding.chipCategorySchool.setOnClickListener { selectCategory(CATEGORY_SCHOOL) }
        binding.chipCategoryTransport.setOnClickListener { selectCategory(CATEGORY_TRANSPORT) }
        binding.chipCategoryHostel.setOnClickListener { selectCategory(CATEGORY_HOSTEL) }

        observeResponses()

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        binding.lytNoData.visibility = View.GONE
        binding.svContent.visibility = View.VISIBLE
        selectTab(details = true)   // opens on Fee details → loads only its 2 APIs
    }

    // ---------------------------------------------------------------- loading (per tab, once)

    private fun loadFeeDetailsTab() {
        if (detailsLoaded || detailsPending > 0) return
        detailsPending = 2
        detailsError = null
        feeDetailsOk = false
        discountsOk = false
        Constant.showLoading(this)
        appViewModel!!.getOneViewFeeDetails(isAccessToken, studentId, academicYearId, countryId, optionalParams.feeCategoryId, this)
        appViewModel!!.getOneViewDiscounts(isAccessToken, studentId, academicYearId, countryId, optionalParams.isOlderDetails, this)
    }

    private fun loadPaymentsTab() {
        if (paymentsLoaded || paymentsPending > 0) return
        paymentsPending = 2
        paymentsError = null
        receiptsOk = false
        onlineOk = false
        Constant.showLoading(this)
        appViewModel!!.getOneViewReceipts(isAccessToken, studentId, academicYearId, countryId, selectedCategory, optionalParams.isOlderDetails, this)
        appViewModel!!.getOneViewOnlinePayments(isAccessToken, studentId, academicYearId, countryId, optionalParams.isOlderDetails, this)
    }

    private fun observeResponses() {
        appViewModel!!.oneViewFeeDetails?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) detailsError = errorText(response?.message)   // first list of the tab: its message wins
            feeDetailsOk = data != null
            bindFeeDetails(data)
            onDetailsCallFinished()
        }

        appViewModel!!.oneViewDiscounts?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) detailsError = detailsError ?: errorText(response?.message)
            discountsOk = data != null
            bindDiscounts(data)
            onDetailsCallFinished()
        }

        appViewModel!!.oneViewReceipts?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) paymentsError = errorText(response?.message)   // first list of the tab: its message wins
            bindReceipts(data?.receipts.orEmpty())
            if (paymentsPending > 0) {
                receiptsOk = data != null
                onPaymentsCallFinished()
            } else {
                // fee_category chip reload (Payments tab already loaded)
                hideLoadingIfIdle()
            }
        }

        appViewModel!!.oneViewOnlinePayments?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) paymentsError = paymentsError ?: errorText(response?.message)
            onlineOk = data != null
            bindOnlinePayments(data?.payments.orEmpty())
            onPaymentsCallFinished()
        }
    }

    private fun onDetailsCallFinished() {
        if (detailsPending <= 0) return
        detailsPending--
        if (detailsPending > 0) return
        hideLoadingIfIdle()
        detailsLoaded = feeDetailsOk || discountsOk
        if (!detailsLoaded) showTabError(detailsError)
    }

    private fun onPaymentsCallFinished() {
        if (paymentsPending <= 0) return
        paymentsPending--
        if (paymentsPending > 0) return
        hideLoadingIfIdle()
        paymentsLoaded = receiptsOk || onlineOk
        if (!paymentsLoaded) showTabError(paymentsError)
    }

    private fun hideLoadingIfIdle() {
        if (detailsPending <= 0 && paymentsPending <= 0) Constant.hideLoading(this)
    }

    private fun errorText(message: String?): String =
        message?.takeIf { it.isNotBlank() } ?: getString(R.string.something_went_wrong_please_try_again_later)

    // Both calls of a tab failed: the tab shows its empty states, plus the API message.
    private fun showTabError(message: String?) {
        val pill = binding.lytMessagePill
        binding.lblMessagePill.text = message ?: getString(R.string.no_data_found)
        pill.removeCallbacks(hideMessagePill)
        pill.visibility = View.VISIBLE
        pill.alpha = 0f
        pill.translationY = 24 * resources.displayMetrics.density
        pill.animate().alpha(1f).translationY(0f).setDuration(220L).withEndAction(null).start()
        pill.postDelayed(hideMessagePill, 3500L)
    }

    private val hideMessagePill = Runnable {
        binding.lytMessagePill.animate().alpha(0f).setDuration(200L)
            .withEndAction { binding.lytMessagePill.visibility = View.GONE }.start()
    }

    // ---------------------------------------------------------------- tabs

    private fun selectTab(details: Boolean) {
        if (isDetailsTabSelected == details) return   // same tab tapped again → nothing
        isDetailsTabSelected = details
        binding.lytMessagePill.visibility = View.GONE
        binding.lytFeeDetails.visibility = if (details) View.VISIBLE else View.GONE
        binding.lytPayments.visibility = if (details) View.GONE else View.VISIBLE
        styleTab(binding.tabFeeDetails, details)
        styleTab(binding.tabPayments, !details)
        if (details) loadFeeDetailsTab() else loadPaymentsTab()
    }

    private fun styleTab(tab: TextView, selected: Boolean) {
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_one_view_segment_selected)
            tab.elevation = resources.displayMetrics.density
        } else {
            tab.background = null
            tab.elevation = 0f
        }
        tab.typeface = ResourcesCompat.getFont(this, if (selected) R.font.anek_latin_bold else R.font.anek_latin_semibold)
        tab.setTextColor(
            ContextCompat.getColor(this, if (selected) R.color.one_view_text else R.color.one_view_text_secondary)
        )
    }

    // ---------------------------------------------------------------- fee details tab

    // Design: "Fee details · summary B timeline".
    private fun bindFeeDetails(data: OneViewFeeDetailsData?) {
        if (data == null) {
            binding.cardFeeTotals.visibility = View.GONE
            binding.lytBreakdownHeader.visibility = View.GONE
            binding.scrollFeeCards.visibility = View.GONE
            binding.lytFeeDots.visibility = View.GONE
            OneViewEmptyState.show(binding.emptyFees, R.drawable.ic_sr_fee,
                getString(R.string.one_view_fee_breakdown), getString(R.string.one_view_fee_no_fees))
            return
        }
        bindSummary(data)
        bindFeeCards(data.fees.orEmpty())
    }

    // ---- summary card: total · still due / fully paid · % paid · collected over time · tiles

    private fun bindSummary(data: OneViewFeeDetailsData) {
        binding.cardFeeTotals.visibility = View.VISIBLE
        binding.lblFeeTotal.text = data.total_fee_amount.orDash()
        binding.lblTotalPaid.text = data.total_paid_amount.orDash()
        binding.lblTotalPending.text = data.total_pending_amount.orDash()
        binding.lblTotalDiscount.text = data.total_discount_amount.orDash()

        // "₹10,500.00 still due" (pending as sent) or "Fully paid" when pending is 0
        val pendingText = data.total_pending_amount?.trim().orEmpty()
        val hasPendingText = pendingText.isNotEmpty()
        val fullyPaid = hasPendingText && OneViewFeeFormat.isZeroAmount(pendingText)
        binding.lblFeeDue.visibility = if (hasPendingText && !fullyPaid) View.VISIBLE else View.GONE
        binding.lblFeeDue.text = getString(R.string.one_view_fee_still_due, pendingText)
        binding.lblFeeFullyPaid.visibility = if (fullyPaid) View.VISIBLE else View.GONE

        // Collected-over-time chart. Every amount (totals + each payment) is read together so they
        // share one currency format; if that is not possible the chart is hidden.
        val payments = data.fees.orEmpty().flatMap { it.paid_details.orEmpty() }
        val money = OneViewMoneySum.money(
            listOf(data.total_fee_amount, data.total_paid_amount, data.total_pending_amount, data.total_discount_amount) +
                    payments.map { it.paid_amount }
        )
        // Shown only when there is at least one payment (design: no chart for "0% paid")
        val chart = if (payments.isEmpty()) null else money?.let { buildCollectedChart(it, payments) }
        binding.lytCollected.visibility = if (chart == null) View.GONE else View.VISIBLE
        binding.chartCollected.setData(chart?.first)
        binding.lblCollectedNote.text = chart?.second.orEmpty()

        // "71.43% paid": paid_percentage from the API; calculated share only if it is missing
        val paidPct = data.paid_percentage?.trim()?.takeIf { it.isNotEmpty() }
            ?: money?.values?.let { v ->
                if (v[0].signum() > 0) OneViewMoneySum.percentLabel(OneViewMoneySum.percent(v[1], v[0])) else null
            }
        binding.lblFeePaidPercent.visibility = if (paidPct == null) View.GONE else View.VISIBLE
        binding.lblFeePaidPercent.text = paidPct?.let { getString(R.string.one_view_fee_paid_pct, it) }.orEmpty()
    }

    /**
     * Chart data + caption. values: [total, paid, pending, discount, payment 1, payment 2 …].
     * Payable = total − discount. Money collected steps up on each payment date (paid_details),
     * from the first payment's month to the current month.
     */
    private fun buildCollectedChart(
        money: OneViewMoneySum.Money, payments: List<OneViewFeePaidDetail>
    ): Pair<OneViewCollectedChartView.Data, String>? {
        val v = money.values
        val total = v[0]
        if (total.signum() <= 0) return null
        val paidTotal = v[1]
        val pending = v[2]
        val payable = total.subtract(v[3]).max(BigDecimal.ZERO)

        // Dated payments, oldest first
        val dated = payments.mapIndexedNotNull { i, p ->
            OneViewFeeCardBinder.parseDate(p.paid_date)?.let { it to v[4 + i] }
        }.sortedBy { it.first.timeInMillis }

        val today = Calendar.getInstance()
        val first = dated.firstOrNull()?.first ?: today
        val last = dated.lastOrNull()?.first?.takeIf { it.after(today) } ?: today
        fun monthIndex(c: Calendar) = (c.get(Calendar.YEAR) - first.get(Calendar.YEAR)) * 12 +
                (c.get(Calendar.MONTH) - first.get(Calendar.MONTH))
        val monthsCount = maxOf(1, monthIndex(last) + 1)
        val monthFormat = SimpleDateFormat("MMM", Locale.getDefault())
        val monthLabels = (0 until monthsCount).map { i ->
            val c = (first.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, i) }
            monthFormat.format(c.time)
        }

        var cumulative = BigDecimal.ZERO
        val points = dated.map { (date, value) ->
            cumulative = cumulative.add(value)
            OneViewCollectedChartView.Point(
                monthPos = monthIndex(date) + (date.get(Calendar.DAY_OF_MONTH) - 1) / 30f,
                cumulative = cumulative.toFloat()
            )
        }

        val ticks = listOf(
            BigDecimal.ZERO,
            total.divide(BigDecimal(3), 2, RoundingMode.HALF_UP),
            total.multiply(BigDecimal(2)).divide(BigDecimal(3), 2, RoundingMode.HALF_UP),
            total
        ).map { money.formatCompact(it) }

        val data = OneViewCollectedChartView.Data(
            total = total.toFloat(),
            payable = payable.toFloat(),
            collected = paidTotal.toFloat(),
            points = points,
            monthLabels = monthLabels,
            tickLabels = ticks,
            payableLabel = getString(R.string.one_view_fee_payable, money.formatWhole(payable)),
            gapLabel = if (pending.signum() > 0) getString(R.string.one_view_fee_due, money.formatWhole(pending))
            else getString(R.string.one_view_fee_fully_paid)
        )

        // Caption: "4 payments · latest ₹6,000 on 15 Oct 2026" (one line instead of a label per dot)
        val latest = dated.lastOrNull()
        val note = if (latest == null) {
            getString(R.string.one_view_fee_no_payments_yet)
        } else {
            val count = if (dated.size == 1) getString(R.string.one_view_fee_one_payment)
            else getString(R.string.one_view_fee_n_payments, dated.size.toString())
            getString(
                R.string.one_view_fee_collected_note, count, money.formatWhole(latest.second),
                SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(latest.first.time)
            )
        }
        return data to note
    }

    // ---- fee breakdown carousel

    private fun bindFeeCards(fees: List<OneViewFeeItem>) {
        val container = binding.lytFeeCards
        container.removeAllViews()
        val hasFees = fees.isNotEmpty()
        binding.lytBreakdownHeader.visibility = if (hasFees) View.VISIBLE else View.GONE
        binding.scrollFeeCards.visibility = if (hasFees) View.VISIBLE else View.GONE
        OneViewEmptyState.toggle(binding.emptyFees, !hasFees, R.drawable.ic_sr_fee,
            getString(R.string.one_view_fee_breakdown), getString(R.string.one_view_fee_no_fees))

        // 2+ fees → cards (screen − 72dp) wide so the next one peeks in; 1 fee → full width
        val density = resources.displayMetrics.density
        val screen = resources.displayMetrics.widthPixels
        val many = fees.size > 1
        val gap = (12 * density).toInt()
        val cardWidth = if (many) screen - (72 * density).toInt() else screen - (32 * density).toInt()

        val inflater = LayoutInflater.from(this)
        val collapseActions = mutableListOf<() -> Unit>()
        fees.forEachIndexed { i, fee ->
            val card = ItemOneViewFeeCardBinding.inflate(inflater, container, false)
            collapseActions += OneViewFeeCardBinder.bind(card, fee)
            card.root.layoutParams = LinearLayout.LayoutParams(cardWidth, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = if (i < fees.lastIndex) gap else 0
            }
            container.addView(card.root)
        }

        binding.scrollFeeCards.step = cardWidth + gap
        binding.scrollFeeCards.count = fees.size
        // Swiping to another fee closes every opened Payment history
        binding.scrollFeeCards.onPageChanged = { index ->
            collapseActions.forEach { it() }
            showFeePosition(index, fees.size)
        }
        showFeePosition(0, fees.size)
        binding.scrollFeeCards.reset()
    }

    /** "1 of 3" + dots (2+ fees); "1 fee" for a single fee. */
    private fun showFeePosition(index: Int, count: Int) {
        binding.lblFeePosition.visibility = if (count == 0) View.GONE else View.VISIBLE
        binding.lblFeePosition.text = if (count > 1)
            getString(R.string.one_view_fee_position, (index + 1).toString(), count.toString())
        else getString(R.string.one_view_fee_one_fee)

        val dots = binding.lytFeeDots
        dots.visibility = if (count > 1) View.VISIBLE else View.GONE
        if (count <= 1) return
        if (dots.childCount != count) {
            dots.removeAllViews()
            repeat(count) {
                dots.addView(View(this).apply { setBackgroundResource(R.drawable.bg_one_view_pager_dot) })
            }
        }
        val density = resources.displayMetrics.density
        for (i in 0 until count) {
            val dot = dots.getChildAt(i)
            val active = i == index
            dot.layoutParams = LinearLayout.LayoutParams(
                ((if (active) 18 else 6) * density).toInt(), (6 * density).toInt()
            ).apply { marginStart = (3 * density).toInt(); marginEnd = (3 * density).toInt() }
            dot.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, if (active) R.color.sc_primary_strong else R.color.one_view_switch_off)
            )
        }
    }

    private fun bindDiscounts(data: OneViewDiscountsData?) {
        val list = data?.discounts.orEmpty()
        // "2 · ₹1,500.00": count from the API (list size as fallback) + total of discount_amount,
        // added exactly by OneViewMoneySum. If the total cannot be worked out safely, only the count.
        val count = data?.count?.trim()?.takeIf { it.isNotEmpty() } ?: list.size.toString()
        val total = if (list.isEmpty()) null else OneViewMoneySum.sum(list.map { it.discount_amount })
        binding.lblDiscountCount.text =
            if (total == null) count else getString(R.string.one_view_fee_count_total, count, total)
        binding.rcyDiscounts.adapter = OneViewDiscountAdapter(list)
        binding.rcyDiscounts.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        binding.lytDiscountsCard.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        OneViewEmptyState.toggle(binding.emptyDiscounts, list.isEmpty(), R.drawable.ic_sr_tag,
            getString(R.string.one_view_fee_discounts), getString(R.string.one_view_fee_no_discounts))
    }

    // ---------------------------------------------------------------- payments tab

    private fun selectCategory(category: String?) {
        // Same chip again, or Payments still on its first load → no call
        if (category == selectedCategory || paymentsPending > 0) return
        selectedCategory = category
        styleChip(binding.chipCategoryAll, category == null)
        styleChip(binding.chipCategorySchool, category == CATEGORY_SCHOOL)
        styleChip(binding.chipCategoryTransport, category == CATEGORY_TRANSPORT)
        styleChip(binding.chipCategoryHostel, category == CATEGORY_HOSTEL)

        // Reload receipts for the picked fee_category (null = all)
        Constant.showLoading(this)
        appViewModel!!.getOneViewReceipts(isAccessToken, studentId, academicYearId, countryId, selectedCategory, optionalParams.isOlderDetails, this)
    }

    private fun styleChip(chip: TextView, selected: Boolean) {
        chip.setBackgroundResource(
            if (selected) R.drawable.bg_one_view_term_chip_selected else R.drawable.bg_one_view_term_chip
        )
        chip.setTextColor(
            ContextCompat.getColor(this, if (selected) R.color.white else R.color.one_view_text)
        )
    }

    private fun bindReceipts(receipts: List<OneViewReceiptItem>) {
        binding.lblReceiptCount.text = receipts.size.toString()
        // "Received" = total of the listed receipts' paid_amount (current fee_category chip).
        // The API sends no total, so OneViewMoneySum adds the formatted amounts exactly and
        // writes the total in the same currency style. If it cannot be sure (blank/unreadable
        // amount, mixed currencies) it returns null and the card is hidden — never a wrong total.
        val received = OneViewMoneySum.sum(receipts.map { it.paid_amount })
        binding.lblReceivedAmount.text = received.orEmpty()
        binding.cardReceived.visibility = if (received.isNullOrEmpty()) View.GONE else View.VISIBLE
        receiptAdapter.submit(receipts)
        binding.rcyReceipts.visibility = if (receipts.isEmpty()) View.GONE else View.VISIBLE
        binding.lytReceiptsCard.visibility = if (receipts.isEmpty()) View.GONE else View.VISIBLE
        OneViewEmptyState.toggle(binding.emptyReceipts, receipts.isEmpty(), R.drawable.ic_sr_receipt,
            getString(R.string.one_view_fee_receipts), getString(R.string.one_view_fee_no_receipts))
    }

    private fun bindOnlinePayments(payments: List<OneViewOnlinePayment>) {
        binding.lblOnlineCount.text =
            if (payments.size == 1) getString(R.string.one_view_fee_one_payment)
            else getString(R.string.one_view_fee_n_payments, payments.size.toString())
        binding.rcyOnlinePayments.adapter = OneViewOnlinePaymentAdapter(payments)
        binding.rcyOnlinePayments.visibility = if (payments.isEmpty()) View.GONE else View.VISIBLE
        OneViewEmptyState.toggle(binding.emptyOnline, payments.isEmpty(), R.drawable.ic_sr_card,
            getString(R.string.one_view_fee_online_payments), getString(R.string.one_view_fee_no_online))
    }

    /**
     * Eye icon → common FilesViewActivity with this one receipt (index 0), same as Certificates.
     *  - path ← invoice_path
     *  - type ← invoice_document_type via OneViewFileType (not sent / unknown → PDF).
     */
    private fun openReceipt(receipt: OneViewReceiptItem) {
        val path = receipt.invoice_path?.trim().orEmpty()
        if (path.isEmpty()) return
        val type = OneViewFileType.resolve(receipt.invoice_document_type)

        Constant.commonFileList.clear()
        Constant.commonFileList.add(CommonFileData(type = type, path = path))
        Constant.selectedFileIndex = 0
        Log.d("OneViewReceipt", "Opening $type: $path")
        startActivity(Intent(this, FilesViewActivity::class.java))
    }

    // ---------------------------------------------------------------- helpers

    private fun String?.orDash(): String =
        if (this.isNullOrBlank()) getString(R.string.one_view_empty_value) else this.trim()

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        OneViewEmptyState.show(binding.emptyState, R.drawable.art_sr_fee_report, message)
    }
}
