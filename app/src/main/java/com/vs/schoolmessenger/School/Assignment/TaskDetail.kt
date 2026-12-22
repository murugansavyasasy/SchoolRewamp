package com.vs.schoolmessenger.School.Assignment

import android.content.Intent
import android.os.Build
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Assignment.DataClass.AssignmentData
import com.vs.schoolmessenger.School.Assignment.Model.StudentSubmission
import com.vs.schoolmessenger.School.Assignment.Utils.TpTaskCard
import com.vs.schoolmessenger.School.Event.ChildHomeWorkStandard.SchoolNameTarget
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.TpTaskDetailBinding

/**
 * Tasks & Projects task detail (school side), opened from a History card (AssignmentAdapter).
 * - The task card: the AssignmentData report item passed in the intent.
 * - "Sent to": target API (getassignmentchildhomework, id + target type from the item's recipient_type).
 * - Attachments: the item's file_path list, opened in the common FilesViewActivity.
 * - Submissions: student list API (getassignmentlist, type TOTAL), filtered here by submit_status.
 */
class TaskDetail : BaseActivity<TpTaskDetailBinding>() {

    companion object {
        const val EXTRA_TASK = "tp_task"
    }

    private enum class Filter { ALL, SUBMITTED, PENDING }

    private var appViewModel: App? = null
    private lateinit var task: AssignmentData
    private var students: List<StudentSubmission> = emptyList()
    private var emptyMessage: String? = null
    private var filter = Filter.ALL
    private var submissionAdapter: TpSubmissionAdapter? = null

    override fun getViewBinding(): TpTaskDetailBinding = TpTaskDetailBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)

        val item = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_TASK, AssignmentData::class.java)
        } else {
            @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_TASK)
        }
        if (item == null) {
            finish()
            return
        }
        task = item

        // Header: menu name picked on the dashboard + the logged-in school (SharedPreference).
        val staff = SharedPreference.getStaffDetails(this)
        with(binding.toolbarLayout) {
            lblParentToolBar.text = Constant.isSelectedMenuName
            lblSchoolName.text = staff?.school_name
            lblSchoolName.visibility = View.VISIBLE
            lblSchoolName.typeface = ResourcesCompat.getFont(this@TaskDetail, R.font.anek_latin_semibold)
            imgSearchToolBar.visibility = View.GONE
            layoutCreateSlot.visibility = View.GONE
            rlaSpinner.visibility = View.GONE
            imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        }

        bindTaskCard()
        bindAttachments()
        setupSubmissions()

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        observeTargets()
        observeSubmissions()

        val token = staff?.access_token ?: return
        Constant.showLoading(this)
        // Same target type mapping the old detail used (recipient_type of the report item).
        appViewModel!!.getassignmentchildhomework(token, task.id.toInt(), targetType(task.recipient_type), this)
        appViewModel!!.getassignmentlist(token, task.id, "TOTAL", this)
    }

    private fun targetType(recipientType: String?): Int = when (recipientType?.trim()) {
        "SCHOOL" -> 1
        "STANDARD" -> 2
        "SECTION" -> 3
        "GROUP" -> 4
        "STUDENT" -> 5
        "STAFF" -> 6
        else -> 0
    }

    // The History card itself, shown in full (no line limits, no menu, no attachment strip).
    private fun bindTaskCard() {
        val card = binding.cardTask
        TpTaskCard.bind(card.root, task)
        card.lblTitle.maxLines = Int.MAX_VALUE
        card.lblDescription.maxLines = Int.MAX_VALUE
        card.options.visibility = View.GONE
        card.rytList2.visibility = View.GONE
        card.headerrelativeLayout.isClickable = false
        card.headerrelativeLayout.foreground = null
    }

    private fun bindAttachments() {
        val files = task.file_path
        if (files.isNullOrEmpty()) return
        binding.lnrAttachments.visibility = View.VISIBLE
        binding.lblAttachCount.text = files.size.toString()
        binding.rcyAttachments.layoutManager = GridLayoutManager(this, 3)
        binding.rcyAttachments.adapter = TpAttachmentAdapter(files) { position ->
            Constant.commonFileList = files.map { CommonFileData(type = it.type, path = it.url) }.toMutableList()
            Constant.selectedFileIndex = position
            startActivity(
                Intent(this, FilesViewActivity::class.java).putExtra(Constant.subjectName, task.subject)
            )
        }
    }

    private fun observeTargets() {
        appViewModel!!.getassignmentchildhomework?.observe(this) { response ->
            val data = response?.data
            if (response == null || !response.status || data.isNullOrEmpty()) return@observe
            val names = data.flatMap { target -> target.name.orEmpty().flatMap { targetNames(it) } }
            binding.flxTargets.removeAllViews()
            names.forEach { name ->
                val chip = LayoutInflater.from(this)
                    .inflate(R.layout.tp_target_chip, binding.flxTargets, false) as TextView
                chip.text = name
                binding.flxTargets.addView(chip)
            }
            // Target type as sent (e.g. SECTION), shown in sentence case.
            binding.lblSentType.text = data.mapNotNull { it.type?.takeIf(String::isNotBlank) }
                .joinToString(", ") { it.lowercase().replaceFirstChar(Char::titlecase) }
            binding.lnrSentTo.visibility = if (names.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    // One chip per standard / institute / group / section; a student or staff target is its name.
    private fun targetNames(target: SchoolNameTarget): List<String> = when {
        !target.standardList.isNullOrEmpty() -> target.standardList
        !target.institute.isNullOrEmpty() -> target.institute
        !target.group.isNullOrEmpty() -> target.group
        !target.sectionList.isNullOrEmpty() -> target.sectionList
        !target.name.isNullOrBlank() -> listOf(
            listOfNotNull(target.name, target.std, target.sec).filter { it.isNotBlank() }.joinToString(" - ")
        )
        else -> emptyList()
    }

    private fun setupSubmissions() {
        submissionAdapter = TpSubmissionAdapter(task.end_date) { student ->
            // Only a submitted student has work to open (same screen and extras as before).
            if (!student.submit_status.equals(Constant.SUBMITTED, true)) return@TpSubmissionAdapter
            startActivity(Intent(this, AssignmentStudentListDetail::class.java).apply {
                putParcelableArrayListExtra(Constant.submission_list, ArrayList(student.submissions_details))
                putExtra("title", task.title)
                putExtra(Constant.assignmentsubject, task.subject)
            })
        }
        binding.rcySubmissions.layoutManager = LinearLayoutManager(this)
        binding.rcySubmissions.adapter = submissionAdapter
        binding.edtStudentSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = showStudents()
        })
        renderFilters()
    }

    private fun observeSubmissions() {
        appViewModel!!.getassignmentlist?.observe(this) { response ->
            Constant.hideLoading(this)
            students = if (response?.status == true) response.data.orEmpty() else emptyList()
            emptyMessage = response?.message
            renderFilters()
            showStudents()
        }
    }

    private fun isSubmitted(s: StudentSubmission) = s.submit_status.equals(Constant.SUBMITTED, true)

    // All / Submitted / Pending chips (LSRW filter chip style); counts come from the student list.
    private fun renderFilters() {
        val submitted = students.count(::isSubmitted)
        binding.lblSubmittedOf.text = getString(R.string.sc_tp_submitted_of, submitted, students.size)
        val chips = listOf(
            Filter.ALL to getString(R.string.sc_tp_filter_all, students.size),
            Filter.SUBMITTED to getString(R.string.sc_tp_filter_submitted, submitted),
            Filter.PENDING to getString(R.string.sc_tp_filter_pending, students.size - submitted)
        )
        binding.lnrFilters.removeAllViews()
        chips.forEach { (key, label) ->
            val chip = LayoutInflater.from(this).inflate(R.layout.lsrw_filter_chip, binding.lnrFilters, false)
            val on = key == filter
            chip.findViewById<TextView>(R.id.txtFilter).apply {
                text = label
                setTextColor(ContextCompat.getColor(context, if (on) R.color.white else R.color.sc_ink))
            }
            chip.findViewById<ImageView>(R.id.imgFilterCheck).visibility = if (on) View.VISIBLE else View.GONE
            chip.setBackgroundResource(if (on) R.drawable.sc_lw_chip_on else R.drawable.sc_lw_chip_off)
            chip.isSelected = on
            chip.setOnClickListener {
                if (filter == key) return@setOnClickListener
                filter = key
                renderFilters()
                showStudents()
            }
            binding.lnrFilters.addView(chip)
        }
    }

    private fun showStudents() {
        val query = binding.edtStudentSearch.text?.toString()?.trim().orEmpty()
        val shown = students.filter { s ->
            when (filter) {
                Filter.ALL -> true
                Filter.SUBMITTED -> isSubmitted(s)
                Filter.PENDING -> !isSubmitted(s)
            } && (query.isEmpty() ||
                    s.student_name.orEmpty().contains(query, true) ||
                    s.standard.orEmpty().contains(query, true) ||
                    s.section.orEmpty().contains(query, true))
        }
        // Avatar colour follows the student's place in the full list, so it doesn't change with filters.
        submissionAdapter?.submit(shown.map { it to students.indexOf(it) })
        binding.rytStudentSearch.visibility = if (students.isEmpty()) View.GONE else View.VISIBLE
        binding.lnrNoSubmissions.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        binding.lblNoSubmissions.text = if (students.isEmpty() && !emptyMessage.isNullOrBlank()) {
            emptyMessage // API message when the list is empty
        } else {
            getString(R.string.no_data_found)
        }
    }
}
