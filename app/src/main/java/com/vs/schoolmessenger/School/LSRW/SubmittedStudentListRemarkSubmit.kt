package com.vs.schoolmessenger.School.LSRW

import android.content.Intent
import android.content.res.ColorStateList
import android.view.View
import android.widget.SeekBar
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.FilePreview
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Assignment.Utils.TpSendPopups
import com.vs.schoolmessenger.School.Homework.HomeWorkReportModel.FilePath
import com.vs.schoolmessenger.School.LSRW.Adapter.LsrwAttachmentAdapter
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwFileType
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwTaskRow
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwVoicePlayer
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.LsrwSubmissionReviewBinding
import java.util.Locale
import kotlin.math.roundToInt

/**
 * One student's LSRW submission: what they wrote, recorded and attached, and the score the teacher gives.
 * Everything shown is the submission-list item of that student, passed in [Constant.isPreViewData]
 * (id = item id, title = student_id, description = student_name, subjectName / sentBy = standard / section,
 * assignmentid = remark, category = the student's description), plus the task's own values in the extras.
 */
class SubmittedStudentListRemarkSubmit : BaseActivity<LsrwSubmissionReviewBinding>() {

    companion object {
        const val EXTRA_SKILL = "lw_skill"
        const val EXTRA_TASK = "lw_task"
        const val EXTRA_SUBJECT = "lw_subject"
        const val EXTRA_SUBMITTED_ON = "lw_submitted_on"
        const val EXTRA_AVATAR = "lw_avatar" // place in the student list: same avatar colour as the row
    }

    private var appViewModel: App? = null
    private var voices: LsrwVoicePlayer? = null

    private fun extra(key: String) = intent.getStringExtra(key)?.trim().orEmpty()
    private val skillStyle by lazy { LsrwTaskRow.skillStyle(extra(EXTRA_SKILL)) }
    private val skillColor by lazy { ContextCompat.getColor(this, skillStyle.fg) }
    private val skillTint by lazy { ContextCompat.getColor(this, skillStyle.bg) }

    override fun getViewBinding(): LsrwSubmissionReviewBinding = LsrwSubmissionReviewBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        @Suppress("DEPRECATION")
        val data = intent.getParcelableExtra<FilePreview>(Constant.isPreViewData) ?: return finish()

        with(binding.toolbarLayout) {
            lblParentToolBar.text = (data.description as String?)?.trim().orEmpty()
            lblParentToolBar.isSingleLine = false // a long name takes a second line instead of being cut
            lblParentToolBar.maxLines = 2
            lblSchoolName.text = listOf(data.subjectName, data.sentBy)
                .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.joinToString(" - ")
            lblSchoolName.visibility = if (lblSchoolName.text.isEmpty()) View.GONE else View.VISIBLE
            lblSchoolName.typeface =
                ResourcesCompat.getFont(this@SubmittedStudentListRemarkSubmit, R.font.anek_latin_semibold)
            imgSearchToolBar.visibility = View.GONE
            layoutCreateSlot.visibility = View.GONE
            rlaSpinner.visibility = View.GONE
            imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        }

        val givenScore = scoreOf(data.assignmentid)
        bindTask(givenScore)
        bindAnswer(data)
        setupScore(givenScore)
        setupSubmit(data)
    }

    /** remark of the API ("68%"); null when it is empty, i.e. not scored yet. */
    private fun scoreOf(remark: String?): Int? =
        remark?.replace("%", "")?.trim()?.toDoubleOrNull()?.roundToInt()?.coerceIn(0, 100)

    private fun bindTask(givenScore: Int?) {
        val skill = extra(EXTRA_SKILL)
        binding.frmSkillKey.visibility = if (skill.isEmpty()) View.GONE else View.VISIBLE
        binding.lblSkillKey.text = skill.take(1).uppercase(Locale.ROOT)
        binding.lblSkillKey.background = LsrwTaskRow.skillKey(this, skillColor)

        binding.lblTaskTitle.text = extra(EXTRA_TASK)
        binding.lblTaskTitle.visibility = if (extra(EXTRA_TASK).isEmpty()) View.GONE else View.VISIBLE

        val submittedOn = extra(EXTRA_SUBMITTED_ON)
        binding.lblSubmitted.text = if (submittedOn.isEmpty()) getString(R.string.submitted)
        else LsrwTaskRow.submittedOn(this, submittedOn)

        binding.lblScored.visibility = if (givenScore == null) View.GONE else View.VISIBLE
        binding.lblScored.text = getString(R.string.sc_lw_scored_value, "$givenScore%")
        binding.lblScored.setTextColor(skillColor)
        binding.lblScored.backgroundTintList = ColorStateList.valueOf(skillTint)
    }

    private fun bindAnswer(data: FilePreview) {
        val note = data.category?.trim().orEmpty()
        binding.lnrNote.visibility = if (note.isEmpty()) View.GONE else View.VISIBLE
        binding.lnrNote.backgroundTintList = ColorStateList.valueOf(skillTint)
        binding.lblNoteTitle.setTextColor(skillColor)
        binding.lblNote.setLinkTextColor(skillColor)
        binding.lblNote.text = note

        val all = data.fileList.filter { !(it.url as String?).isNullOrBlank() }
            .map { FilePath(url = it.url, type = LsrwFileType.of(it.type as String?, it.url)) }
        val (audio, files) = all.partition { it.type == Constant.AUDIO }

        if (audio.isNotEmpty()) {
            binding.lnrVoices.visibility = View.VISIBLE
            voices = LsrwVoicePlayer(binding.lnrVoices, audio.map { it.url }, skillColor, skillTint)
        }
        if (files.isNotEmpty()) {
            binding.lnrAttachments.visibility = View.VISIBLE
            binding.imgAttachClip.setColorFilter(skillColor)
            binding.lblAttachCount.text = files.size.toString()
            // One file gets the whole width, so it can be read without opening it
            binding.rcyAttachments.layoutManager = GridLayoutManager(this, if (files.size == 1) 1 else 2)
            binding.rcyAttachments.adapter =
                LsrwAttachmentAdapter(files, skillColor, skillTint, grid = true) { openFile(files, it) }
        }
        binding.lblNoFiles.visibility = if (all.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openFile(files: List<FilePath>, position: Int) {
        Constant.commonFileList = files.map { CommonFileData(type = it.type, path = it.url) }.toMutableList()
        Constant.selectedFileIndex = position
        startActivity(
            Intent(this, FilesViewActivity::class.java).putExtra(Constant.subjectName, extra(EXTRA_SUBJECT))
        )
    }

    // Starts at the score already given; without one the teacher has to choose it before submitting.
    private fun setupScore(givenScore: Int?) {
        binding.meterScore.skillColor = skillColor
        binding.lblScore.setTextColor(skillColor)
        binding.meterScore.progress = givenScore ?: 0
        binding.meterScore.hasScore = givenScore != null
        showScore()
        binding.meterScore.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) binding.meterScore.hasScore = true
                showScore()
            }

            // a touch at the very start means 0% (no progress change is reported for it)
            override fun onStartTrackingTouch(bar: SeekBar) {
                binding.meterScore.hasScore = true
                showScore()
            }

            override fun onStopTrackingTouch(bar: SeekBar) = bar.invalidate()
        })
    }

    private fun showScore() {
        val scored = binding.meterScore.hasScore
        val score = binding.meterScore.progress
        binding.lblScore.text = if (scored) "$score%" else ""
        binding.lblScoreHint.setText(if (scored) R.string.sc_lw_score else R.string.sc_lw_slide_to_score)
        if (scored) binding.faceScore.show(score, skillColor, skillTint)
        binding.btnSubmitRemark.isEnabled = scored
        binding.btnSubmitRemark.setTextColor(
            ContextCompat.getColor(this, if (scored) R.color.white else R.color.sc_lw_muted)
        )
    }

    private fun setupSubmit(data: FilePreview) {
        appViewModel = ViewModelProvider(this)[App::class.java].apply { init() }
        appViewModel!!.islsrwremarkupdate?.observe(this) { response ->
            Constant.hideLoading(this)
            if (response?.status == true) showSuccess(data, response.message)
            else Constant.errorAlert1(
                this, getString(R.string.fail),
                (response?.message as String?)?.takeIf(String::isNotBlank)
                    ?: getString(R.string.something_went_wrong_please_try_again_later)
            )
        }

        // Login token of the side in use (SharedPreference)
        val token = if (Constant.isParentChoose) SharedPreference.getChildDetails(this)?.access_token
        else SharedPreference.getStaffDetails(this)?.access_token
        binding.btnSubmitRemark.setOnClickListener {
            if (token.isNullOrEmpty()) return@setOnClickListener
            voices?.pause()
            Constant.showLoading(this)
            appViewModel!!.islsrwremarkupdate(token, JsonObject().apply {
                addProperty(APIKeyNames.id, data.id) // id of the submission-list item
                addProperty(APIKeyNames.student_id, data.title) // student_id of the submission-list item
                addProperty(APIKeyNames.percentage, binding.meterScore.progress.toString()) // chosen score
            }, this)
        }
    }

    private fun showSuccess(data: FilePreview, message: String?) {
        // The popup shows only the student's initial
        val student = NameAndIds(0, (data.description as String?).orEmpty(), "", "", "", "")
        val slot = intent.getIntExtra(EXTRA_AVATAR, 0).coerceAtLeast(0)
        TpSendPopups.showSuccess(this, listOf(student), { slot }, message) {
            startActivity(Intent(this, LsrwMain::class.java).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
    }

    override fun onPause() {
        voices?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        voices?.release()
        super.onDestroy()
    }
}
