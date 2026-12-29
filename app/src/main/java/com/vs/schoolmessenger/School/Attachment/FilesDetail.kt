package com.vs.schoolmessenger.School.Attachment

import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.LayoutInflater
import androidx.annotation.PluralsRes
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.orDash
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Attachment.DataClass.AttachmentDataReport
import com.vs.schoolmessenger.School.Attachment.DataClass.files
import com.vs.schoolmessenger.School.Event.ChildHomeWorkStandard.SchoolNameTarget
import com.vs.schoolmessenger.School.Event.ChildHomeWorkStandard.TargetData
import com.vs.schoolmessenger.School.Event.ChildHomeWorkStandard.receiverNames
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.FilesDetailBinding
import com.vs.schoolmessenger.databinding.ItemFilesPlateBinding

/** One sent file. From the history of the staff (AttachmentReport) also who received it (attachment target API), for a child not. */
class FilesDetail : BaseActivity<FilesDetailBinding>() {

    override fun getViewBinding(): FilesDetailBinding = FilesDetailBinding.inflate(layoutInflater)

    private var appViewModel: App? = null

    override fun setupViews() {
        super.setupViews()
        val record: AttachmentDataReport? =
            Gson().fromJson(intent.getStringExtra(EXTRA_RECORD), AttachmentDataReport::class.java)
        if (record == null) {
            finish()
            return
        }
        val isForChild = intent.getBooleanExtra(EXTRA_FOR_CHILD, false)
        if (isForChild) showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        else showStaffHeader(record)
        showRecord(record)
        if (!isForChild) setupReceivers(record)
    }

    private fun setupReceivers(record: AttachmentDataReport) {
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getattachmentchildhomework?.observe(this) { answer ->
                Constant.hideLoading(this)
                // Gson leaves a list that the API did not send as null
                showReceivers((answer?.data as List<TargetData>?).orEmpty(), answer?.message)
            }
        }
        binding.lblTryAgain.setOnClickListener { loadReceivers(record) }
        loadReceivers(record)
    }

    private fun showStaffHeader(record: AttachmentDataReport) {
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        val school = SharedPreference.getUserDetails(this)?.staff_details?.find { it.school_id == record.school_id }
            ?: SharedPreference.getStaffDetails(this)
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = school?.school_name
        binding.toolbarLayout.imgSearchToolBar.isVisible = false
    }

    private fun showRecord(record: AttachmentDataReport) {
        val sheet = binding.lytSheet
        sheet.lytPosted.stackOnLargeText()
        sheet.showText(record)
        sheet.lblTitle.setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.twenty_two_sp))
        sheet.lblDescription.setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.sixteen_sp))
        val time = (record.date as String?).orEmpty().substringAfter(' ', "")
        sheet.lblPostedOn.text = listOf(record.postedDay(this), time).filter(String::isNotBlank).joinToString(", ").orDash()
        // the prints share the width of the sheet, which is known after the first layout
        sheet.lytPrints.doOnLayout { it.post { showPrints(record) } }
    }

    /** One photo or video as wide as the sheet; more files as equal squares, as many in a row as fit. */
    private fun showPrints(record: AttachmentDataReport) {
        val sheet = binding.lytSheet
        val gap = px(R.dimen.twele) // after every print, see item_files_print
        val room = sheet.lytPrints.width - sheet.lytPrints.paddingStart - sheet.lytPrints.paddingEnd
        val only = record.files.singleOrNull()
        when (only?.type) {
            FileType.IMAGE, FileType.VIDEO -> {
                val width = minOf(room - gap, px(R.dimen.four_hundred))
                sheet.showFiles(record, width, width * 3 / 4)
            }

            else -> sheet.showFiles(record, room / maxOf(2, room / px(R.dimen.one_fourty)) - gap)
        }
    }

    /** The access token, file id and target type are those the old preview page sent. */
    private fun loadReceivers(record: AttachmentDataReport) {
        val user = SharedPreference.getUserDetails(this)
        val staff = if (user?.staff_role == Constant.isStaffRole) SharedPreference.getStaffDetails(this)
        else user?.staff_details?.firstOrNull()
        val id = record.id.toIntOrNull()
        val targetType = (record.target_type as String?)?.toIntOrNull()
        if (id == null || targetType == null) return
        binding.lytSentTo.isVisible = false
        Constant.showLoading(this)
        appViewModel?.getattachmentchildhomework(staff?.access_token.orEmpty(), id, targetType, this)
    }

    /** [message] is what the API says, null when the server gave no answer. */
    private fun showReceivers(targets: List<TargetData>, message: String?) {
        val names = targets.receiverNames()
        val kind = targets.firstNotNullOfOrNull { (it.name as List<SchoolNameTarget>?)?.firstOrNull() }
        val isStandards = !kind?.standardList.isNullOrEmpty()

        binding.lytSentTo.isVisible = true
        binding.lblTryAgain.isVisible = names.isEmpty() && message == null
        binding.lblReceivers.text = when {
            names.isEmpty() -> message ?: getString(R.string.something_went_wrong_please_try_again_later)
            isStandards -> inOneSentence(names)
            else -> resources.getQuantityString(countOf(kind), names.size, names.size)
        }
        binding.scrollCorridor.isVisible = isStandards
        binding.lytNames.isVisible = !isStandards && names.isNotEmpty()
        if (isStandards) showCorridor(names) else showPlates(names)
    }

    @PluralsRes
    private fun countOf(kind: SchoolNameTarget?): Int = when {
        !kind?.institute.isNullOrEmpty() -> R.plurals.sc_nb_n_schools
        !kind?.group.isNullOrEmpty() -> R.plurals.sc_msg_n_groups
        !kind?.sectionList.isNullOrEmpty() -> R.plurals.sc_msg_n_sections
        !kind?.std.isNullOrBlank() -> R.plurals.sc_tp_students_count
        else -> R.plurals.sc_msg_n_staff
    }

    /** The doors of the standards; the file slides into every letter slot once. */
    private fun showCorridor(names: List<String>) {
        binding.scrollCorridor.clipToOutline = true
        binding.vwCorridor.show(names, names.map { false })
        binding.vwCorridor.doOnLayout { binding.vwCorridor.show(names, names.map { true }) }
    }

    private fun showPlates(names: List<String>) {
        binding.lytNames.removeAllViews()
        names.forEach {
            ItemFilesPlateBinding.inflate(LayoutInflater.from(this), binding.lytNames, true).root.text = it
        }
    }

    private fun px(id: Int) = resources.getDimensionPixelSize(id)

    companion object {
        private const val EXTRA_RECORD = "record"
        private const val EXTRA_FOR_CHILD = "is_for_child"

        /** Sent as JSON, not Parcelable: a field the API leaves out is null and would crash the parcel code. */
        fun open(context: Context, record: AttachmentDataReport, isForChild: Boolean = false) = context.startActivity(
            Intent(context, FilesDetail::class.java)
                .putExtra(EXTRA_RECORD, Gson().toJson(record))
                .putExtra(EXTRA_FOR_CHILD, isForChild)
        )
    }
}
