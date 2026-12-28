package com.vs.schoolmessenger.Dashboard.Fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.UserDetails
import com.vs.schoolmessenger.Parent.EventsHolidays.CalendarFragment
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.HelpFragmentBinding

class HolidaysFragment : Fragment(), View.OnClickListener {
    private lateinit var binding: HelpFragmentBinding

    private var isStaffDetails: StaffDetails? = null
    private var userDetails: UserDetails? = null


    private var appViewModel: App? = null
    private var isAccessToken: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = HelpFragmentBinding.inflate(layoutInflater)

        appViewModel = ViewModelProvider(requireActivity())[App::class.java]
        appViewModel?.init()
        userDetails = SharedPreference.getUserDetails(requireActivity())
        isStaffDetails = SharedPreference.getStaffDetails(requireActivity())

        // Staff with several schools: the first school's token, as the holidays are the same page for all
        isAccessToken = if (userDetails?.staff_role.equals(Constant.isStaffRole)) isStaffDetails?.access_token
        else userDetails?.staff_details?.firstOrNull()?.access_token

        loadHolidayData()
        loadCalendarFragment()

        appViewModel?.IsGetHolidayReport?.observe(viewLifecycleOwner) { response ->
            binding.calendarFragmentContainer.visibility = View.VISIBLE
            binding.lnrErrorMsg.visibility = View.GONE
            val calendarFragment = CalendarFragment.newInstance(response?.data ?: emptyList())
            childFragmentManager.commit {
                replace(R.id.calendarFragmentContainer, calendarFragment)
            }
        }

        return binding.root
    }

    override fun onClick(v: View?) {
        when (v?.id) {

        }
    }

    private fun loadHolidayData() {
        appViewModel?.IsGetHolidayReport(isAccessToken.orEmpty(), requireActivity())
    }

    private fun loadCalendarFragment() {
        val fragment = CalendarFragment()
        childFragmentManager.commit {
            replace(R.id.calendarFragmentContainer, fragment)
        }
    }

}
