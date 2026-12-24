package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import androidx.core.view.isVisible
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.databinding.ItemStaffAvatarBinding
import com.vs.schoolmessenger.databinding.ItemStaffMenuBinding

/** Dropdown under the staff field: everyone first, then each staff member. No staff member (null) means everyone. */
object StaffMenu {

    fun show(anchor: View, staff: List<NameAndIds>, selected: NameAndIds?, onPick: (NameAndIds?) -> Unit) {
        val rows = listOf<NameAndIds?>(null) + staff
        val chosen = rows.indexOfFirst { it?.id == selected?.id }
        ScDropdown.show(anchor, StaffAdapter(rows), chosen) { onPick(rows[it]) }
    }

    private class StaffAdapter(private val rows: List<NameAndIds?>) : BaseAdapter() {

        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val binding = if (convertView != null) ItemStaffMenuBinding.bind(convertView)
            else ItemStaffMenuBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            val staff = rows[position]
            val context = parent.context
            val about = if (staff == null) context.getString(R.string.sc_sar_everyone) else staff.designation
            binding.avatar.show(staff)
            binding.lblStaffName.text = staff?.name ?: context.getString(R.string.sc_sar_all_staff)
            binding.lblStaffAbout.text = about
            binding.lblStaffAbout.isVisible = !about.isNullOrBlank()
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
