package com.vs.schoolmessenger.Dashboard.Fragments.Profile

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.UserDetails
import com.vs.schoolmessenger.Dashboard.Fragments.Model.ProfileField
import com.vs.schoolmessenger.Dashboard.Fragments.Model.ProfileItem
import com.vs.schoolmessenger.Dashboard.Fragments.Profile.Listener.DocumentClickListener
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.ProfileFragmentBinding

class SchoolProfileRewampFragment : Fragment(), View.OnClickListener, DocumentClickListener {
    private lateinit var binding: ProfileFragmentBinding
    private lateinit var appViewModel: App
    private var isAccessToken: String? = null
    var userDetails: UserDetails? = null
    var staffDetails: StaffDetails? = null
    private var isStaffDetails: StaffDetails? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        binding = ProfileFragmentBinding.inflate(layoutInflater)
        isStaffDetails = SharedPreference.getStaffDetails(requireContext())
        userDetails = SharedPreference.getUserDetails(requireContext())
        bindProfileCard()

        if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
            isAccessToken = isStaffDetails!!.access_token

        } else {
            isAccessToken = userDetails!!.staff_details[0].access_token
        }

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel.init()

        fetchProfileData()

        binding.btnupdateprofile.visibility = View.GONE
        binding.btnupdateprofile.setOnClickListener(this)
        binding.imgEdit.visibility = View.GONE

        binding.recyclerview.layoutManager = LinearLayoutManager(requireContext())

        appViewModel.isSchoolprofilelist?.observe(viewLifecycleOwner) { response ->
            Constant.hideLoading(requireActivity())
            if (response?.status == true && !response.data.isNullOrEmpty()) {
                val items = mutableListOf<ProfileItem>()

                val sectionsMap = response.data.firstOrNull() ?: emptyMap()

                var photoUrl: String? = null

                for ((sectionName, fields) in sectionsMap) {
                    items.add(ProfileItem.Header(sectionName))

                    fields.forEach { field ->
                        items.add(ProfileItem.Field(field))

                        if (sectionName.equals("PhotoPath", ignoreCase = true) &&
                            field.node.equals("photoPath", ignoreCase = true)
                        ) {
                            photoUrl = field.value
                            Log.d("Profile Image Details", "Photo URL -> $photoUrl")
                        }
                    }
                }

                binding.recyclerview.adapter =
                    SchoolProfileRewampFragmentAdapter(items, requireContext(), this)
                binding.recyclerview.visibility = View.VISIBLE
                binding.lytNoDataFound.visibility = View.GONE


                val defaultProfileRes = R.drawable.default_profile
                if (!photoUrl.isNullOrEmpty()) {
                    Glide.with(this)
                        .load(photoUrl)
                        .placeholder(defaultProfileRes)
                        .error(defaultProfileRes)
                        .into(binding.imgProfile)
                } else {
                    Glide.with(this)
                        .load(defaultProfileRes)
                        .into(binding.imgProfile)
                }

            } else {
                binding.recyclerview.visibility = View.GONE
                binding.lytNoDataFound.visibility = View.VISIBLE
            }
        }


        return binding.root
    }


    private fun fetchProfileData() {
        Constant.showLoading(requireActivity())
        appViewModel!!.isSchoolprofilelist(isAccessToken!!, requireActivity())
    }

    override fun onClick(v: View?) {
        when (v?.id) {

        }
    }

    override fun onStop() {
        super.onStop()
        Constant.hideLoading(requireActivity())
    }


    override fun onDocumentClicked(
        field: ProfileField,
        position: Int
    ) {
        TODO("Not yet implemented")
    }

    // Redesign: the card at the top repeats what Home shows (name, role chip, school logo and name),
    // from the saved login details (no extra API call)
    private fun bindProfileCard() {
        val staff = if (userDetails?.staff_role == Constant.isStaffRole) isStaffDetails
        else userDetails?.staff_details?.firstOrNull()
        binding.lblProfileName.text = staff?.name.orEmpty()
        val role = staff?.role.orEmpty()
        binding.lblProfileRole.text = role
        binding.lblProfileRole.visibility = if (role.isBlank()) View.GONE else View.VISIBLE
        val schoolName = staff?.school_name.orEmpty()
        binding.lblProfileSchool.text = schoolName
        binding.lnrProfileSchool.visibility = if (schoolName.isBlank()) View.GONE else View.VISIBLE
        Glide.with(this).load(staff?.school_logo).placeholder(R.drawable.school_sample)
            .error(R.drawable.school_sample).into(binding.imgProfileSchool)
    }
}
