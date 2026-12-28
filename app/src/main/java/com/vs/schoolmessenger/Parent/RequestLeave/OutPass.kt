package com.vs.schoolmessenger.Parent.RequestLeave

import android.graphics.drawable.Drawable
import androidx.annotation.StringRes
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.DrawableImageViewTarget
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.GatePassBinding
import com.vs.schoolmessenger.databinding.ItemPassLineBinding

/** The pass of an approved leave, shown at the gate of the school. The leave comes from [LeaveRequest]. */
class OutPass : BaseActivity<GatePassBinding>() {

    override fun getViewBinding() = GatePassBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.outpass))
        val leave = Constant.isLeaveData ?: return finish() // Android had closed the app in the background
        // Gson leaves a field null when the API does not send it
        val name = leave.student_name.orEmpty().trim()
        binding.lblName.text = name
        binding.lblInitials.text = Constant.getFirstLetters(name)
        binding.lblClass.text =
            listOfNotNull(leave.class_name, leave.section_name).filter { it.isNotBlank() }.joinToString(" - ")
        showPhoto(SharedPreference.getChildDetails(this)?.profile)
        binding.dates.show(leave.leave_from.orEmpty(), leave.leave_to.orEmpty(), leave.no_of_days.orEmpty().trim())
        binding.lineType.show(R.string.type, leave.leave_type)
        binding.lineReason.show(R.string.reason, leave.reason)
        binding.lineApprovedBy.show(R.string.approved_by, leave.approved_by)
        binding.lineAppliedOn.show(R.string.applied_on, Constant.convertToReadableDateformat(leave.applied_on.orEmpty()))
    }

    /** Without a photo, or when it cannot be loaded, the initials stand in its place. */
    private fun showPhoto(url: String?) {
        binding.imgPhoto.isInvisible = true
        if (url.isNullOrBlank()) return
        Glide.with(this).load(url).into(object : DrawableImageViewTarget(binding.imgPhoto) {
            override fun setResource(resource: Drawable?) {
                super.setResource(resource)
                binding.imgPhoto.isInvisible = resource == null
            }
        })
    }

    private fun ItemPassLineBinding.show(@StringRes name: Int, value: String?) {
        lblName.setText(name)
        lblValue.text = value?.trim()
        root.isVisible = !value.isNullOrBlank()
    }
}
