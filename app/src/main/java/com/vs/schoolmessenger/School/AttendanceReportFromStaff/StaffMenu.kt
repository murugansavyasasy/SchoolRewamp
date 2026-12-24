package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import androidx.appcompat.widget.ListPopupWindow
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.ItemStaffAvatarBinding
import com.vs.schoolmessenger.databinding.ItemStaffMenuBinding

/** Dropdown under the staff field: everyone first, then each staff member. No staff member (null) means everyone. */
object StaffMenu {

    fun show(anchor: View, staff: List<NameAndIds>, selected: NameAndIds?, onPick: (NameAndIds?) -> Unit) {
        val rows = listOf<NameAndIds?>(null) + staff
        ListPopupWindow(anchor.context).apply {
            anchorView = anchor
            isModal = true
            width = anchor.width
            verticalOffset = anchor.resources.getDimensionPixelSize(R.dimen.six)
            setBackgroundDrawable(backgroundOf(anchor))
            setAdapter(StaffAdapter(rows, selected))
            setOnItemClickListener { _, _, position, _ ->
                dismiss()
                onPick(rows[position])
            }
            show()
            listView?.divider = null
            setSelection(rows.indexOfFirst { it?.id == selected?.id })
        }
    }

    private fun backgroundOf(anchor: View): Drawable? {
        val menu = ContextCompat.getDrawable(anchor.context, R.drawable.sc_pt_menu) ?: return null
        val space = anchor.resources.getDimensionPixelSize(R.dimen.six)
        return LayerDrawable(arrayOf(menu)).apply { setPadding(space, space, space, space) }
    }

    private class StaffAdapter(private val rows: List<NameAndIds?>, private val selected: NameAndIds?) : BaseAdapter() {

        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val binding = if (convertView != null) ItemStaffMenuBinding.bind(convertView)
            else ItemStaffMenuBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            val staff = rows[position]
            val context = parent.context
            val about = if (staff == null) context.getString(R.string.sc_sar_everyone) else staff.designation
            val isSelected = staff?.id == selected?.id
            binding.avatar.show(staff)
            binding.lblStaffName.text = staff?.name ?: context.getString(R.string.sc_sar_all_staff)
            binding.lblStaffAbout.text = about
            binding.lblStaffAbout.isVisible = !about.isNullOrBlank()
            binding.imgStaffTick.isVisible = isSelected
            if (isSelected) binding.root.setBackgroundResource(R.drawable.sc_nb_soft_r12) else binding.root.background = null
            return binding.root
        }
    }
}

/** Initials of a staff member, or the group picture for everyone. */
fun ItemStaffAvatarBinding.show(staff: NameAndIds?) {
    imgEveryone.isVisible = staff == null
    lblInitials.isVisible = staff != null
    lblInitials.text = Constant.getFirstLetters(staff?.name.orEmpty())
}
