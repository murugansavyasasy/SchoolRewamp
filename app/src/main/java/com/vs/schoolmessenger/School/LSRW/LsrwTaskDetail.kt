package com.vs.schoolmessenger.School.LSRW

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Rect
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.FilePreview
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.GetFilePathDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.HomeWorkReportModel.FilePath
import com.vs.schoolmessenger.School.LSRW.Adapter.LsrwAttachmentAdapter
import com.vs.schoolmessenger.School.LSRW.Adapter.LsrwSubmissionAdapter
import com.vs.schoolmessenger.School.LSRW.SubmissionStudentListModel.StudentSubmissionLsrw
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwFileType
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwTaskRow
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.LsrwTaskDetailBinding
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * LSRW task detail (school side), opened from the task rows (skills-report) and the report's list (stats).
 * - Subject, skill, title, description, dates and files: the task item of those APIs, passed by [open].
 * - Students: lms/api/lsrw/submission-list for the task id, filtered here by submit_status.
 */
class LsrwTaskDetail : BaseActivity<LsrwTaskDetailBinding>() {

    companion object {
        private const val EXTRA_ID = "lw_id"
        private const val EXTRA_TITLE = "lw_title"
        private const val EXTRA_DESCRIPTION = "lw_description"
        private const val EXTRA_SUBJECT = "lw_subject"
        private const val EXTRA_SKILL = "lw_skill"
        private const val EXTRA_CREATED = "lw_created"
        private const val EXTRA_DUE = "lw_due"
        private const val EXTRA_URLS = "lw_urls"
        private const val EXTRA_TYPES = "lw_types"

        /** Most progress blocks drawn; bigger classes fill in proportion (the text keeps the exact count). */
        private const val MAX_BLOCKS = 30

        /** All values are the API item's own fields; any of them can be missing in the response. */
        fun open(
            context: Context, id: String?, title: String?, description: String?, subject: String?,
            activityType: String?, createdOn: String?, submissionDate: String?, files: List<FilePath>?
        ) {
            Constant.isVideoPostedDate = createdOn.orEmpty() // shown by the file viewer
            val usable = files.orEmpty().filter { !(it.url as String?).isNullOrBlank() }
            context.startActivity(Intent(context, LsrwTaskDetail::class.java).apply {
                putExtra(EXTRA_ID, id)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_DESCRIPTION, description)
                putExtra(EXTRA_SUBJECT, subject)
                putExtra(EXTRA_SKILL, activityType)
                putExtra(EXTRA_CREATED, createdOn)
                putExtra(EXTRA_DUE, submissionDate)
                putStringArrayListExtra(EXTRA_URLS, ArrayList(usable.map { it.url }))
                putStringArrayListExtra(EXTRA_TYPES, ArrayList(usable.map { (it.type as String?).orEmpty() }))
            })
        }
    }

    private enum class Filter { ALL, SUBMITTED, PENDING }

    private var appViewModel: App? = null
    private var students: List<StudentSubmissionLsrw> = emptyList()
    private var emptyMessage: String? = null
    private var filter = Filter.ALL
    private var studentAdapter: LsrwSubmissionAdapter? = null

    private fun extra(key: String) = intent.getStringExtra(key)?.trim().orEmpty()
    private val skillStyle by lazy { LsrwTaskRow.skillStyle(extra(EXTRA_SKILL)) }
    private val skillColor by lazy { ContextCompat.getColor(this, skillStyle.fg) }
    private val skillTint by lazy { ContextCompat.getColor(this, skillStyle.bg) }

    override fun getViewBinding(): LsrwTaskDetailBinding = LsrwTaskDetailBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        with(binding.toolbarLayout) {
            lblParentToolBar.text = getString(R.string.lsrw)
            lblSchoolName.text = getString(R.string.sc_lw_subtitle)
            lblSchoolName.visibility = View.VISIBLE
            lblSchoolName.typeface = ResourcesCompat.getFont(this@LsrwTaskDetail, R.font.anek_latin_semibold)
            imgSearchToolBar.visibility = View.GONE
            layoutCreateSlot.visibility = View.GONE
            rlaSpinner.visibility = View.GONE
            imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        }

        // While searching, the field moves up under the header so the found students show above the keyboard
        keepContentAboveKeyboard { shown ->
            if (shown && binding.edtStudentSearch.hasFocus()) binding.scrPage.post {
                val field = Rect()
                binding.edtStudentSearch.getDrawingRect(field)
                binding.scrPage.offsetDescendantRectToMyCoords(binding.edtStudentSearch, field)
                binding.scrPage.smoothScrollTo(0, field.top - resources.getDimensionPixelSize(R.dimen.eight))
            }
        }

        bindTask()
        bindAttachments()
        setupStudents()

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        appViewModel!!.islsrwStudentlist?.observe(this) { response ->
            Constant.hideLoading(this)
            students = if (response?.status == true) response.data.orEmpty() else emptyList()
            emptyMessage = response?.message
            binding.lnrTools.visibility = if (students.isEmpty()) View.GONE else View.VISIBLE
            showProgress()
            renderFilters()
            showStudents()
        }

        // Token of the school picked for this menu (staff details in SharedPreference), id of the opened task
        val token = SharedPreference.getStaffDetails(this)?.access_token
        val id = extra(EXTRA_ID)
        if (token.isNullOrEmpty() || id.isEmpty()) return
        Constant.showLoading(this)
        appViewModel!!.islsrwStudentlist(token, id, this)
    }

    private fun bindTask() {
        val skill = extra(EXTRA_SKILL)
        binding.frmSkillKey.visibility = if (skill.isEmpty()) View.GONE else View.VISIBLE
        binding.lblSkillKey.text = skill.take(1).uppercase(Locale.ROOT)
        binding.lblSkillKey.background = LsrwTaskRow.skillKey(this, skillColor)

        binding.lnrSkillChip.visibility = if (skill.isEmpty()) View.GONE else View.VISIBLE
        binding.lnrSkillChip.backgroundTintList = ColorStateList.valueOf(skillTint)
        binding.imgSkillChip.visibility = if (skillStyle.icon != null) View.VISIBLE else View.GONE
        skillStyle.icon?.let { binding.imgSkillChip.setImageResource(it) }
        binding.lblSkillChip.text = skill
        binding.lblSkillChip.setTextColor(skillColor)

        showOrHide(binding.lblSubject, extra(EXTRA_SUBJECT))
        showOrHide(binding.lblTaskTitle, extra(EXTRA_TITLE))
        showOrHide(binding.lblTaskDescription, extra(EXTRA_DESCRIPTION))

        val posted = readableDate(extra(EXTRA_CREATED))
        binding.lnrPosted.visibility = if (posted == null) View.GONE else View.VISIBLE
        binding.lblPosted.text = getString(R.string.sc_lw_posted_date, posted.orEmpty())
        binding.imgPosted.setColorFilter(skillColor)
        // Older tasks come without a submission_date: then no due date is shown
        val due = readableDate(extra(EXTRA_DUE))
        binding.lnrDue.visibility = if (due == null) View.GONE else View.VISIBLE
        binding.lblDue.text = getString(R.string.sc_tp_due_on, due.orEmpty())
        binding.imgDue.setColorFilter(skillColor)
    }

    private fun showOrHide(view: TextView, value: String) {
        view.text = value
        view.visibility = if (value.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun readableDate(value: String): String? = LsrwTaskRow.parseDate(value)
        ?.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault()))

    private fun bindAttachments() {
        val urls = intent.getStringArrayListExtra(EXTRA_URLS).orEmpty()
        val types = intent.getStringArrayListExtra(EXTRA_TYPES).orEmpty()
        if (urls.isEmpty()) return
        val files = urls.mapIndexed { i, url ->
            FilePath(url = url, type = LsrwFileType.of(types.getOrNull(i), url))
        }
        binding.lnrAttachments.visibility = View.VISIBLE
        binding.imgAttachClip.setColorFilter(skillColor)
        binding.lblAttachCount.text = files.size.toString()
        binding.rcyAttachments.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rcyAttachments.adapter = LsrwAttachmentAdapter(files, skillColor, skillTint) { position ->
            Constant.commonFileList = files.map { CommonFileData(type = it.type, path = it.url) }.toMutableList()
            Constant.selectedFileIndex = position
            startActivity(
                Intent(this, FilesViewActivity::class.java).putExtra(Constant.subjectName, extra(EXTRA_SUBJECT))
            )
        }
    }

    private fun setupStudents() {
        studentAdapter = LsrwSubmissionAdapter(readableDate(extra(EXTRA_DUE)), ::openSubmission)
        binding.rcyStudents.layoutManager = LinearLayoutManager(this)
        binding.rcyStudents.adapter = studentAdapter
        binding.edtStudentSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = showStudents()
        })
    }

    // One block per student, submitted ones filled in the skill colour.
    private fun showProgress() {
        val done = students.count(LsrwSubmissionAdapter::isSubmitted)
        val total = students.size
        binding.lnrProgress.removeAllViews()
        binding.lnrProgress.visibility = if (total == 0) View.GONE else View.VISIBLE
        binding.lblSubmittedOf.text =
            if (total == 0) "" else getString(R.string.sc_tp_submitted_of, done, total)
        if (total == 0) return
        val blocks = minOf(total, MAX_BLOCKS)
        val filled = when {
            total <= MAX_BLOCKS || done == 0 -> done
            else -> (done * blocks / total).coerceAtLeast(1) // never looks empty or full too early
        }
        val gap = resources.getDimensionPixelSize(if (blocks > 12) R.dimen.two else R.dimen.four)
        val off = ContextCompat.getColor(this, R.color.sc_lw_track)
        for (i in 0 until blocks) {
            binding.lnrProgress.addView(View(this).apply {
                setBackgroundResource(R.drawable.sc_lw_r3)
                backgroundTintList = ColorStateList.valueOf(if (i < filled) skillColor else off)
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                if (i > 0) marginStart = gap
            })
        }
    }

    private fun renderFilters() {
        val submitted = students.count(LsrwSubmissionAdapter::isSubmitted)
        binding.lnrFilters.removeAllViews()
        listOf(
            Filter.ALL to getString(R.string.sc_tp_filter_all, students.size),
            Filter.SUBMITTED to getString(R.string.sc_tp_filter_submitted, submitted),
            Filter.PENDING to getString(R.string.sc_tp_filter_pending, students.size - submitted)
        ).forEach { (key, label) ->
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
        val shown = students.withIndex().filter { (_, s) ->
            val inFilter = when (filter) {
                Filter.ALL -> true
                Filter.SUBMITTED -> LsrwSubmissionAdapter.isSubmitted(s)
                Filter.PENDING -> !LsrwSubmissionAdapter.isSubmitted(s)
            }
            inFilter && (query.isEmpty() || LsrwSubmissionAdapter.nameOf(s).contains(query, true) ||
                    LsrwSubmissionAdapter.classOf(s).contains(query, true))
        }
        // Avatar colour follows the student's place in the full list, so it doesn't change with filters
        studentAdapter?.submit(shown.map { it.value to it.index })
        binding.lnrNoStudents.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        binding.lblNoStudents.text =
            if (students.isEmpty() && !emptyMessage.isNullOrBlank()) emptyMessage // API message
            else getString(R.string.no_data_found)
    }

    /** A submitted student's work: the existing remark screen, with the submission-list fields it reads. */
    private fun openSubmission(item: StudentSubmissionLsrw) {
        Constant.isVideoPostedDate = item.submitted_date
        val preview = FilePreview(
            id = item.id,
            title = item.student_id,
            description = item.student_name,
            subjectName = item.standard,
            sentBy = item.section,
            thumbnail = item.thumbnail,
            isUnread = true,
            isCompleted = true,
            isMenuType = Constant.M_LSRW,
            fileList = item.file_path.orEmpty().map { GetFilePathDetails(type = it.type, url = it.url) },
            submittedCount = 0,
            totalCount = 0,
            assignmentid = item.remark,
            created_date = "",
            category = item.description.orEmpty(),
            assignmentsubject = "",
            isParentAssignment = false
        )
        startActivity(
            Intent(this, SubmittedStudentListRemarkSubmit::class.java)
                .putExtra(Constant.isPreViewData, preview)
                // the task being answered (this screen's task) and the student's own submitted_date
                .putExtra(SubmittedStudentListRemarkSubmit.EXTRA_SKILL, extra(EXTRA_SKILL))
                .putExtra(SubmittedStudentListRemarkSubmit.EXTRA_TASK, extra(EXTRA_TITLE))
                .putExtra(SubmittedStudentListRemarkSubmit.EXTRA_SUBJECT, extra(EXTRA_SUBJECT))
                .putExtra(SubmittedStudentListRemarkSubmit.EXTRA_SUBMITTED_ON, item.submitted_date as String?)
                .putExtra(SubmittedStudentListRemarkSubmit.EXTRA_AVATAR, students.indexOf(item))
        )
    }
}
