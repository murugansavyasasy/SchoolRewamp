package com.vs.schoolmessenger.School.NoticeBoard

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import com.bumptech.glide.Glide
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.Parent.Noticeboard.FilePath
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeStaffData
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.NoticeDetailBinding
import java.util.Calendar
import java.util.Date

/**
 * One notice, opened from the school-side history (NoticeBoardReport). Makes no API call: every value is the
 * tapped NoticeStaffData from the notice-board report API; the school logo comes from the login's staff_details.
 */
class NoticeDetail : BaseActivity<NoticeDetailBinding>() {

    override fun getViewBinding() = NoticeDetailBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName // dashboard menu name, as in history
        binding.toolbarLayout.lblSchoolName.visibility = View.GONE
        binding.toolbarLayout.imgSearchToolBar.visibility = View.GONE
        binding.toolbarLayout.layoutCreateSlot.visibility = View.GONE
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val notice: NoticeStaffData? =
            Gson().fromJson(intent.getStringExtra(EXTRA_NOTICE), NoticeStaffData::class.java)
        if (notice == null) {
            finish()
            return
        }
        showNotice(notice)
        showFiles(notice.file_path)
        showPeriod(notice)
        showSentTo(notice)
        binding.vwPeopleLine.isVisible = binding.lnrPostedBy.isVisible && binding.lnrSentTo.isVisible
        binding.lnrPeople.isVisible = binding.lnrPostedBy.isVisible || binding.lnrSentTo.isVisible
    }

    private fun showNotice(notice: NoticeStaffData) {
        val createdOn: String? = notice.created_on // "dd-MM-yyyy hh:mm a"
        val posted = NoticeBoardUi.parseCreatedOn(createdOn)
        binding.lnrPosted.isVisible = posted != null
        binding.lblPostedTime.isVisible = posted != null
        if (posted != null) {
            binding.lblPostedDay.text = NoticeBoardUi.dayNumber(posted)
            binding.lblPostedMonth.text = NoticeBoardUi.monthName(posted)
            val thisYear = Calendar.getInstance().get(Calendar.YEAR) ==
                Calendar.getInstance().apply { time = posted }.get(Calendar.YEAR)
            val date = if (thisYear) NoticeBoardUi.dayName(posted) else NoticeBoardUi.displayDate(posted)
            val time = createdOn.orEmpty().substringAfter(' ', "").trim()
            binding.lblPostedTime.text = listOf(date, time).filter { it.isNotEmpty() }.joinToString(", ")
        }
        showOrHide(binding.lblTitle, notice.title)
        showOrHide(binding.lblDescription, notice.description)
        showOrHide(binding.lblPostedBy, notice.sent_by)
        binding.lnrPostedBy.isVisible = binding.lblPostedBy.isVisible
    }

    private fun showOrHide(label: TextView, value: String?) {
        label.text = value.orEmpty().trim()
        label.isVisible = !value.isNullOrBlank()
    }

    private fun showFiles(files: List<FilePath>?) {
        binding.rcyFiles.isVisible = !files.isNullOrEmpty()
        if (files.isNullOrEmpty()) return
        val adapter = NoticeDetailFileAdapter(files) { position ->
            // The viewer matches upper-case type names
            Constant.commonFileList =
                files.map { CommonFileData(type = it.type.uppercase(), path = it.url) }.toMutableList()
            Constant.selectedFileIndex = position
            startActivity(Intent(this, FilesViewActivity::class.java).putExtra(Constant.subjectName, ""))
        }
        binding.rcyFiles.layoutManager = GridLayoutManager(this, if (adapter.singleMedia) 1 else 3)
        binding.rcyFiles.adapter = adapter
    }

    /** visible_from / visible_to, and whether today is before, inside or after them. */
    private fun showPeriod(notice: NoticeStaffData) {
        val start = NoticeBoardUi.parseApiDate(notice.visible_from)
        val end = NoticeBoardUi.parseApiDate(notice.visible_to)
        binding.lnrPeriodSection.isVisible = start != null && end != null
        if (start == null || end == null) return

        NoticeBoardUi.bindPeriod(binding.layoutPeriod, start, end)

        val now = Date()
        val dayAfterEnd = Calendar.getInstance().run {
            time = end
            add(Calendar.DAY_OF_YEAR, 1) // the last day still counts
            time
        }
        val (label, textColor, fill) = when {
            now.before(start) -> Triple(R.string.sc_nb_status_scheduled, R.color.sc_pt_warn, R.color.sc_pt_warn_bg)
            now.before(dayAfterEnd) -> Triple(R.string.sc_nb_status_active, R.color.sc_pt_green, R.color.sc_pt_green_bg)
            else -> Triple(R.string.sc_nb_status_ended, R.color.sc_ink_secondary, R.color.sc_pt_grey_bg)
        }
        binding.lblStatus.setText(label)
        binding.lblStatus.setTextColor(ContextCompat.getColor(this, textColor))
        binding.lblStatus.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, fill))
    }

    /** School and audience; hidden for the staff role (they received the notice), as before. */
    private fun showSentTo(notice: NoticeStaffData) {
        val user = SharedPreference.getUserDetails(this)
        val school: String? = notice.school_name
        val visible = user?.staff_role != Constant.isStaffRole && !school.isNullOrBlank()
        binding.lnrSentTo.isVisible = visible
        if (!visible) return

        binding.lblSchool.text = school.orEmpty().trim()
        // intended_for: the codes SchoolList sends ("all" / "staff" / "student"); anything else is shown as received
        val audience: String? = notice.intended_for
        showOrHide(
            binding.lblAudience, when {
                audience.equals(Constant.all__, true) -> getString(R.string.all)
                audience.equals(Constant.staff, true) -> getString(R.string.staff)
                audience.equals(Constant.student, true) -> getString(R.string.student)
                else -> audience
            }
        )
        val logo: String? = user?.staff_details?.firstOrNull { it.school_id == notice.school_id }?.school_logo
        if (!logo.isNullOrBlank()) {
            Glide.with(this).load(logo).error(R.drawable.school_sample).into(binding.imgSchoolLogo)
        }
    }

    companion object {
        private const val EXTRA_NOTICE = "notice"

        /** Sent as JSON, not Parcelable: a field the API leaves out is null and would crash the parcel code. */
        fun open(context: Context, notice: NoticeStaffData) {
            Constant.isVideoPostedDate = notice.created_on // read by the common file viewer
            context.startActivity(
                Intent(context, NoticeDetail::class.java).putExtra(EXTRA_NOTICE, Gson().toJson(notice))
            )
        }
    }
}
