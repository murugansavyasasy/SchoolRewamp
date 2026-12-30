package com.vs.schoolmessenger.Parent.Noticeboard

import android.content.Context
import android.content.Intent
import android.util.TypedValue
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.Noticeboard.Adapter.NoticeFileAdapter
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.makeLinksTappable
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeStaffData
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.postedBy
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ParentNoticeDetailBinding

/** One notice for the parent, with its files. Makes no API call: the list (NoticeBoard) already has everything. */
class ParentNoticeDetail : BaseActivity<ParentNoticeDetailBinding>() {

    override fun getViewBinding(): ParentNoticeDetailBinding = ParentNoticeDetailBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        val notice: NoticeStaffData? =
            Gson().fromJson(intent.getStringExtra(EXTRA_NOTICE), NoticeStaffData::class.java)
        if (notice == null) {
            finish()
            return
        }
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        showPostedOn(notice)
        showNotice(notice)
        showFiles(notice)
    }

    /** Stands in the header, where the other pages have the name of the child. */
    private fun showPostedOn(notice: NoticeStaffData) {
        val day = notice.postedDay?.format("dd MMM, yyyy", ScPickerSheet.localeOf(this)) ?: notice.created_on as String?
        binding.toolbarLayout.lblSchoolName.showOrHide(
            day?.takeUnless { it.isBlank() }?.let { getString(R.string.posted_on) + " : " + it }
        )
    }

    private fun showNotice(notice: NoticeStaffData) {
        binding.lblTitle.showOrHide((notice.title as String?)?.trim())
        if (isLargeText) {
            binding.lblTitle.setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.twenty_sp))
        }
        binding.lblDescription.showOrHide((notice.description as String?)?.trim())
        binding.lblDescription.makeLinksTappable()
        val name = (notice.sent_by as String?)?.takeUnless { it.isBlank() }
        binding.lytPostedBy.isVisible = name != null
        binding.lblPostedBy.text = name?.let { postedBy(it, separator = " : ") }
    }

    private fun showFiles(notice: NoticeStaffData) {
        val files = notice.files
        binding.lytFiles.isVisible = files.isNotEmpty()
        binding.rvFiles.layoutManager = GridLayoutManager(this, if (isLargeText) 2 else 3)
        binding.rvFiles.adapter = NoticeFileAdapter(files) { file ->
            Constant.isVideoPostedDate = (notice.created_on as String?).orEmpty() // read by the file viewer
            NoticeBoardUi.openFile(this, files, file)
        }
    }

    companion object {
        private const val EXTRA_NOTICE = "notice"

        /** Sent as JSON, not Parcelable: a field the API leaves out is null and would crash the parcel code. */
        fun open(context: Context, notice: NoticeStaffData) = context.startActivity(
            Intent(context, ParentNoticeDetail::class.java).putExtra(EXTRA_NOTICE, Gson().toJson(notice))
        )
    }
}
