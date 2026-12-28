package com.vs.schoolmessenger.Parent.EventsHolidays.HolidayActivity

import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Dashboard.Fragments.ParentHolidaysFragment
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.HolidayParentBinding

/** Holidays opened from Attendance: the holiday calendar of the parent under a header with a back button. */
class Holidays : BaseActivity<HolidayParentBinding>() {

    override fun getViewBinding() = HolidayParentBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.HoliDay))
        supportFragmentManager.setFragmentResultListener(ParentHolidaysFragment.LOADED, this) { _, _ -> addRewardPoints() }
        if (supportFragmentManager.findFragmentById(R.id.lytHolidays) == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.lytHolidays, ParentHolidaysFragment.underHeader())
                .commit()
        }
    }

    private fun addRewardPoints() {
        val points = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@Holidays))
            addProperty(APIKeyNames.activity, Constant.add_points_view_holidays)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        val app = ViewModelProvider(this)[App::class.java]
        app.init()
        app.isAddRewardPoints("", points, this)
    }
}
