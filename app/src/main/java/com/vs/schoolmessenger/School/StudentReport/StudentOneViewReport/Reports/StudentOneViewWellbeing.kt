package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Wellbeing.OneViewWellbeingEntryAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing.OneViewAccomplishmentItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing.OneViewIncidentItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing.OneViewWellbeingEntry
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing.OneViewWellbeingReportType
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewOptionalParams
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.StudentOneViewWellbeingBinding

/**
 * Student One View → Well-being. Two APIs (reporting URL, access token, required params only):
 *  - accomplishments → positive entries ("Positive Behaviour" / "Accomplishments")
 *  - incidents       → negative entries ("Negative Incident" / "Indisciplinary Activity")
 * Both lists are merged into one, newest first; the chips filter All / Positive / Negative
 * on the device.
 */
class StudentOneViewWellbeing : BaseActivity<StudentOneViewWellbeingBinding>() {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_SUBTITLE = "student_subtitle"   // "Name · Class – Section"
    }

    private enum class Filter { ALL, POSITIVE, NEGATIVE }

    override fun getViewBinding(): StudentOneViewWellbeingBinding {
        return StudentOneViewWellbeingBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""
    private var studentId = -1
    private var academicYearId = -1
    private var optionalParams = OneViewOptionalParams.NONE   // from One View (profile / StudentReport)

    private var pendingCalls = 0
    // API message when a list has no data ("No incident reports found for the student."),
    // shown in the empty state of the matching filter / the whole page.
    private var accomplishmentsMessage: String? = null
    private var incidentsMessage: String? = null
    private var accomplishments: List<OneViewAccomplishmentItem>? = null   // null = API failed
    private var incidents: List<OneViewIncidentItem>? = null               // null = API failed

    private var allEntries: List<OneViewWellbeingEntry> = emptyList()
    private var filter = Filter.ALL
    private val entryAdapter = OneViewWellbeingEntryAdapter()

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
        studentId = intent.getIntExtra(EXTRA_STUDENT_ID, -1)
        academicYearId = intent.getIntExtra(EXTRA_ACADEMIC_YEAR_ID, -1)
        optionalParams = OneViewOptionalParams.fromIntent(intent)   // is_older_details / fee_category_id

        // Toolbar: "Well-being" + "Name · Class – Section"
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.one_view_wellbeing)
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        binding.toolbarLayout.lblSchoolName.text = subtitle
        binding.toolbarLayout.lblSchoolName.visibility =
            if (subtitle.isBlank()) View.GONE else View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.rcyWellbeingEntries.layoutManager = LinearLayoutManager(this)
        binding.rcyWellbeingEntries.adapter = entryAdapter

        binding.chipAll.setOnClickListener { selectFilter(Filter.ALL) }
        binding.chipPositive.setOnClickListener { selectFilter(Filter.POSITIVE) }
        binding.chipNegative.setOnClickListener { selectFilter(Filter.NEGATIVE) }

        observeResponses()

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        pendingCalls = 2
        Constant.showLoading(this)
        appViewModel!!.getOneViewAccomplishments(isAccessToken, studentId, academicYearId, optionalParams.isOlderDetails, this)
        appViewModel!!.getOneViewIncidents(isAccessToken, studentId, academicYearId, optionalParams.isOlderDetails, this)
    }

    private fun observeResponses() {
        appViewModel!!.oneViewAccomplishments?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            accomplishments = data?.let { it.accomplishments.orEmpty() }
            accomplishmentsMessage =
                if (accomplishments.isNullOrEmpty()) apiMessage(response?.message) else null
            onCallFinished()
        }

        appViewModel!!.oneViewIncidents?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            incidents = data?.let { it.incidents.orEmpty() }
            incidentsMessage =
                if (incidents.isNullOrEmpty()) apiMessage(response?.message) else null
            onCallFinished()
        }
    }

    /** API message as sent; null when blank (the default "Nothing recorded yet." is used then). */
    private fun apiMessage(message: String?): String? = message?.trim()?.takeIf { it.isNotEmpty() }

    /** Messages of the given lists joined on separate lines, or the default text. */
    private fun emptyMessage(vararg messages: String?): String =
        messages.filterNotNull().distinct().joinToString("\n")
            .ifEmpty { getString(R.string.one_view_wb_nothing) }

    // Render once both answered. 
    private fun onCallFinished() {
        pendingCalls--
        if (pendingCalls > 0) return
        Constant.hideLoading(this)

        // Nothing in either list → whole page with both API messages.
        if (accomplishments.isNullOrEmpty() && incidents.isNullOrEmpty()) {
            binding.svContent.visibility = View.GONE
            binding.lytNoData.visibility = View.VISIBLE
            OneViewEmptyState.showTwo(
                binding.emptyState, R.drawable.art_sr_wellbeing,
                R.drawable.ic_sr_star, emptyMessage(accomplishmentsMessage),
                R.drawable.ic_sr_flag, emptyMessage(incidentsMessage)
            )
            return
        }
        binding.lytNoData.visibility = View.GONE
        binding.svContent.visibility = View.VISIBLE
        bindWellbeing(accomplishments.orEmpty(), incidents.orEmpty())
    }

    private fun bindWellbeing(
        positives: List<OneViewAccomplishmentItem>,
        negatives: List<OneViewIncidentItem>
    ) {
        // Summary bar + legend
        binding.lblPositiveCount.text = getString(R.string.one_view_positive_count, positives.size)
        binding.lblNegativeCount.text = getString(R.string.one_view_negative_count, negatives.size)
        binding.viewPositiveBar.visibility = if (positives.isNotEmpty()) View.VISIBLE else View.GONE
        binding.viewNegativeBar.visibility = if (negatives.isNotEmpty()) View.VISIBLE else View.GONE
        setWeight(binding.viewPositiveBar, positives.size.toFloat())
        setWeight(binding.viewNegativeBar, negatives.size.toFloat())
        (binding.viewNegativeBar.layoutParams as LinearLayout.LayoutParams).marginStart =
            if (positives.isNotEmpty()) (2 * resources.displayMetrics.density).toInt() else 0

        // Tiles: counted by report_type
        binding.lblPositiveBehaviour.text =
            positives.count { it.report_type.matches(OneViewWellbeingReportType.POSITIVE_BEHAVIOUR) }.toString()
        binding.lblAccomplishments.text =
            positives.count { it.report_type.matches(OneViewWellbeingReportType.ACCOMPLISHMENTS) }.toString()
        binding.lblNegativeIncidents.text =
            negatives.count { it.report_type.matches(OneViewWellbeingReportType.NEGATIVE_INCIDENT) }.toString()
        binding.lblIndisciplinary.text =
            negatives.count { it.report_type.matches(OneViewWellbeingReportType.INDISCIPLINARY_ACTIVITY) }.toString()

        // Merged list, newest first
        allEntries = (positives.map {
            OneViewWellbeingEntry(
                isPositive = true,
                type = it.accomplishment_type?.trim().orEmpty(),
                reportType = it.report_type?.trim().orEmpty(),
                rawDate = it.accomplishment_date?.trim().orEmpty()
            )
        } + negatives.map {
            OneViewWellbeingEntry(
                isPositive = false,
                type = it.incident_type?.trim().orEmpty(),
                reportType = it.report_type?.trim().orEmpty(),
                rawDate = it.incident_date?.trim().orEmpty()
            )
        }).sortedByDescending { it.sortKey }

        binding.lblChipAllCount.text = allEntries.size.toString()
        binding.lblChipPositiveCount.text = positives.size.toString()
        binding.lblChipNegativeCount.text = negatives.size.toString()

        // Top of the page (design): one card per list with no data, with that API's message —
        // "Incidents · No incident reports found for the student." Shown for every filter.
        OneViewEmptyState.toggle(
            binding.emptyAccomplishments, positives.isEmpty(), R.drawable.ic_sr_certificate,
            getString(R.string.one_view_accomplishments), emptyMessage(accomplishmentsMessage)
        )
        OneViewEmptyState.toggle(
            binding.emptyIncidents, negatives.isEmpty(), R.drawable.ic_sr_wellbeing,
            getString(R.string.one_view_incidents), emptyMessage(incidentsMessage)
        )

        selectFilter(filter)
    }

    private fun selectFilter(newFilter: Filter) {
        filter = newFilter
        styleChip(binding.chipAll, binding.lblChipAll, binding.lblChipAllCount, filter == Filter.ALL)
        styleChip(binding.chipPositive, binding.lblChipPositive, binding.lblChipPositiveCount, filter == Filter.POSITIVE)
        styleChip(binding.chipNegative, binding.lblChipNegative, binding.lblChipNegativeCount, filter == Filter.NEGATIVE)

        val shown = when (filter) {
            Filter.ALL -> allEntries
            Filter.POSITIVE -> allEntries.filter { it.isPositive }
            Filter.NEGATIVE -> allEntries.filter { !it.isPositive }
        }
        entryAdapter.submit(shown)
        binding.rcyWellbeingEntries.visibility = if (shown.isEmpty()) View.GONE else View.VISIBLE
        binding.lytEntriesCard.visibility = if (shown.isEmpty()) View.GONE else View.VISIBLE
    }

    // Selected chip: dark fill + white text; others: white with grey border (design).
    private fun styleChip(chip: View, label: TextView, count: TextView, selected: Boolean) {
        chip.setBackgroundResource(
            if (selected) R.drawable.bg_one_view_term_chip_selected else R.drawable.bg_one_view_term_chip
        )
        val color = ContextCompat.getColor(
            this, if (selected) R.color.white else R.color.one_view_text
        )
        label.setTextColor(color)
        count.setTextColor(color)
    }

    private fun setWeight(view: View, weight: Float) {
        val params = view.layoutParams as LinearLayout.LayoutParams
        params.weight = weight
        view.layoutParams = params
    }

    private fun String?.matches(label: String): Boolean =
        this?.trim().equals(label, ignoreCase = true)

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        OneViewEmptyState.show(binding.emptyState, R.drawable.art_sr_wellbeing, message)
    }
}
