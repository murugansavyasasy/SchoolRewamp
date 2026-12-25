package com.vs.schoolmessenger.Dashboard.Fragments

import com.vs.schoolmessenger.Utils.AppColors

import com.vs.schoolmessenger.Dashboard.School.DashboardTour
import com.vs.schoolmessenger.Dashboard.School.DashboardMenuAdapter
import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context.INPUT_METHOD_SERVICE
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import com.airbnb.lottie.LottieAnimationView
import com.bumptech.glide.Glide
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.UserDetails
import com.vs.schoolmessenger.CommonScreens.Ads.AdSlider
import com.vs.schoolmessenger.CommonScreens.Ads.MenuAds
import com.vs.schoolmessenger.CommonScreens.Ads.AdsDisplayOptions
import com.vs.schoolmessenger.CommonScreens.MenuDetails.DashboardCountData
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuClickListener
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuDetail
import com.vs.schoolmessenger.CommonScreens.SchoolList.SchoolList
import com.vs.schoolmessenger.Dashboard.Combination.PrioritySelection
import com.vs.schoolmessenger.Dashboard.School.AutoScrollAdapterWithDots
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.Dashboard.School.SchoolMenuAdapter
import com.vs.schoolmessenger.Dashboard.School.WhatsNewShowcase
import com.vs.schoolmessenger.Dashboard.Settings.Notification.Notification
import com.vs.schoolmessenger.Dashboard.Settings.WhatsNew.WhatsNewActivity
import com.vs.schoolmessenger.Parent.BusTracking.BusList
import com.vs.schoolmessenger.Parent.Coupon.CouponView.CouponDashboardActivity
import com.vs.schoolmessenger.Parent.EBooks.Ebooks
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.AbsenteesMarking.AttendanceMark
import com.vs.schoolmessenger.School.AbsenteesReport.AbsenteesReport
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.ApproveStaffLeaveRequest
import com.vs.schoolmessenger.School.Assignment.AssignmentCreate
import com.vs.schoolmessenger.School.Attachment.Attachment
import com.vs.schoolmessenger.School.AttendanceReportFromStaff.AttendanceReportFromStaff
import com.vs.schoolmessenger.School.ClassTest.Standard.StandardActivity
import com.vs.schoolmessenger.School.Communication.CommunicationSchool
import com.vs.schoolmessenger.School.DailyCollection.DailyCollection
import com.vs.schoolmessenger.School.DailyCollection.FeeDiscount.FeeDiscount
import com.vs.schoolmessenger.School.Event.CreateEvent
import com.vs.schoolmessenger.School.ExamMarkUpload.ClassList.ClassList
import com.vs.schoolmessenger.School.ExamReview.Activity.ExamStandardActivity
import com.vs.schoolmessenger.School.FeePendingReport.FeePendingReport
import com.vs.schoolmessenger.School.Homework.HomeWorkCreate
import com.vs.schoolmessenger.School.Hostel.HostelList
import com.vs.schoolmessenger.School.ImportantInfo.ImportantInfo
import com.vs.schoolmessenger.School.InteractionWithStudent.InteractionWithStudent
import com.vs.schoolmessenger.School.LSRW.LsrwMain
import com.vs.schoolmessenger.School.LeaveRequests.LeaveRequests
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummary.LessonPlan
import com.vs.schoolmessenger.School.Library.LibraryActivity
import com.vs.schoolmessenger.School.MarkYourAttendance.MarkYourAttendance
import com.vs.schoolmessenger.School.MessageFromManagement.MessageFromManagement
import com.vs.schoolmessenger.School.NoticeBoard.CreateNoticeBoard
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardReport
import com.vs.schoolmessenger.School.PTM.Activity.PTM
import com.vs.schoolmessenger.School.QuizExam.ExamQuiz
import com.vs.schoolmessenger.School.SchoolNeeds.SchoolNeeds
import com.vs.schoolmessenger.School.SchoolRaiseConcern.SchoolRaiseConcernActivity
import com.vs.schoolmessenger.School.SchoolStrength.SchoolStrength
import com.vs.schoolmessenger.School.StaffLeaveRequest.StaffLeaveRequest
import com.vs.schoolmessenger.School.StudentReport.StudentReport
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FestivalPopup
import com.vs.schoolmessenger.Utils.Constant.FrequentSchoollyUsedMenuItems
import com.vs.schoolmessenger.Utils.Constant.isAcademicYearList
import com.vs.schoolmessenger.Utils.Constant.isSchoolAdItem
import com.vs.schoolmessenger.Utils.Constant.isSchoolContactDetails
import com.vs.schoolmessenger.Utils.Constant.isSchoolDashBoardData
import com.vs.schoolmessenger.Utils.Constant.isSchoolMenuCountDetails
import com.vs.schoolmessenger.Utils.Constant.isSchoolMenuDetails
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.SchoolHomeFragmentBinding
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.jvm.java

class SchoolHomeFragment : Fragment(), View.OnClickListener, MenuClickListener {

    private lateinit var binding: SchoolHomeFragmentBinding
    private var isMenuAdapter: SchoolMenuAdapter? = null
    private var appViewModel: App? = null
    var userDetails: UserDetails? = null
    var staffDetails: StaffDetails? = null
    var isDashBoardCountData: List<DashboardCountData>? = null
    var isAdsDisplayOptions: AdsDisplayOptions? = null
    var access_token = ""
    private lateinit var allMenuItems: List<MenuDetail>
    private lateinit var adapter: AutoScrollAdapterWithDots
    private lateinit var layoutManager: LinearLayoutManager
    private val snapHelper = PagerSnapHelper()
    private var currentPosition = 0
    private var mobile_number = ""
    private val REQUEST_CONTACT_PERMISSION = 1001

    private var originalMenuList = ArrayList<MenuDetail>()
    private var filteredMenuList = ArrayList<MenuDetail>()
    private var adSlider: AdSlider? = null

    // What's New sparkle button + one-time showcase bubble
    private var whatsNewShowcase: WhatsNewShowcase? = null


    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        binding = SchoolHomeFragmentBinding.inflate(inflater)
        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        Constant.checkBiometricSupport(requireActivity())
        binding.imgSearch.setOnClickListener(this)
        binding.imgSearchClose.setOnClickListener(this)
        mobile_number = SharedPreference.getMobileNumber(requireActivity()).toString()
        userDetails = SharedPreference.getUserDetails(requireActivity())
        staffDetails = SharedPreference.getStaffDetails(requireActivity())

        if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
            access_token = staffDetails!!.access_token
            binding.lblSchoolName.text = staffDetails!!.school_name
            binding.username.text = userDetails!!.staff_details[0].name
            binding.lblRole.text = userDetails!!.staff_details[0].role
            binding.profileImage.visibility = View.VISIBLE

            if (staffDetails!!.school_logo != "") {
                Glide.with(this)
                    .load(staffDetails!!.school_logo)
                    .error(R.drawable.school_sample)
                    .into(binding.profileImage)
            }
        } else {
            access_token = userDetails!!.staff_details[0].access_token
            if (userDetails!!.staff_details.size > 1) {
                binding.username.text = userDetails!!.staff_details[0].name
                binding.lblRole.text = userDetails!!.staff_details[0].role
                binding.lblSchoolName.visibility = View.GONE
                binding.profileImage.visibility = View.GONE
            } else {
                binding.lblSchoolName.visibility = View.VISIBLE
                binding.profileImage.visibility = View.VISIBLE
                binding.lblSchoolName.text = userDetails!!.staff_details[0].school_name
                binding.username.text = userDetails!!.staff_details[0].name
                binding.lblRole.text = userDetails!!.staff_details[0].role

                if (userDetails!!.staff_details[0].school_logo != "") {
                    Glide.with(this)
                        .load(userDetails!!.staff_details[0].school_logo)
                        .error(R.drawable.school_sample)
                        .into(binding.profileImage)
                }
            }
        }
        getGlobalVariables(access_token)
        appViewModel!!.isGlobalVariables?.observe(requireActivity()) { response ->
            if (response != null) {
                response.status
                response.message
                Constant.isGlobalVariableData = response.data[0]
                SharedPreference.putGlobalvariables(requireActivity(), response.data[0])
                checkContactPermission()
            }
        }

        appViewModel!!.isGetAcademicList?.observe(requireActivity()) { response ->
            response?.data?.let { academicList ->
                val data = academicList.sortedByDescending { it.current_academic_year }
                if (isAcademicYearList == data) return@observe
                isAcademicYearList = data
                val activeYear = data.find { it.current_academic_year == true }
                Constant.isCurrentAcademicYearId = activeYear?.id!!
            }
        }

        binding.imgBurgerMenu.setOnClickListener(this)
        binding.imgNotification.setOnClickListener(this)

        binding.profileImage.setOnClickListener {
            val imageUrl = if (userDetails!!.staff_role == Constant.isStaffRole) {
                staffDetails?.school_logo
            } else {
                userDetails!!.staff_details[0].school_logo
            }
            if (imageUrl.isNullOrEmpty()) return@setOnClickListener
            Constant.showImagePreview(requireContext(),imageUrl)
        }

        binding.imgBurgerMenu.setOnClickListener {
            (activity as? SchoolDashboard)?.openDrawer()
        }

        // What's New: sparkle button opens the same screen as Settings -> What's New
        // NEW icon: checked on every dashboard init; shown only while
        // Constant.currentSchoolVersion > saved school version (SharedPreference, default 0)
        binding.lottieWhatsNew.visibility =
            if (isNewFeatureAvailable()) View.VISIBLE else View.GONE
        binding.lottieWhatsNew.setOnClickListener { onNewFeatureClicked() }
        // Design: the What's New pill is always shown and opens the same screen; only the sparkle marks "new"
        binding.lnrWhatsNew.setOnClickListener { onNewFeatureClicked() }
        // dimBackground: grey out the rest of the screen so the focus is on the button + bubble
        whatsNewShowcase = WhatsNewShowcase(
            requireActivity(), binding.lottieWhatsNew, dimBackground = true
        ) {
            // sparkle tapped in side the showcase / "Explore Now" -> same as tapping the NEW icon
            onNewFeatureClicked()
        }

        appViewModel!!.isDashBoardData?.observe(requireActivity()) { response ->
            if (response != null) {
                val status = response.status
                response.message
                if (status) {
                    binding.gridRecyclerView.visibility = View.VISIBLE
                    binding.rytNORecordFound.visibility = View.GONE
                    val isDashboardResponse = response.data
                    isSchoolDashBoardData = isDashboardResponse

                    // festival first, so a birthday popup (if any) sits on top of it
                    if (isDashboardResponse.isNotEmpty() && isDashboardResponse[0].is_festival) {
                        FestivalPopup.show(requireActivity(), isDashboardResponse[0].festival_details)
                    }

                    if (isDashboardResponse.isNotEmpty() && isDashboardResponse[0].is_birthday) {
                        showBirthdayPopup()
                    }

                    Log.d("DashboardDataMenus", "DashboardData")
                    isSchoolContactDetails = isSchoolDashBoardData!![0].contactDetails
                    val safeActivity = activity ?: return@observe

                    appViewModel!!.isDashBoardCountData(
                        access_token, Constant.staff_, safeActivity
                    )
                    isSchoolMenuDetails = isSchoolDashBoardData!![0].menus
                    FrequentSchoollyUsedMenuItems = isSchoolDashBoardData!![0].frequently_used
                    originalMenuList.clear()
                    originalMenuList.addAll(isSchoolMenuDetails!!)
                    //Hardcode from here
                    //Added the hardcode data

                                        originalMenuList.add(
                        MenuDetail(
                            id = Constant.M_LIBRARY,
                            name = "Library",
                            description = "Library for staff"
                        )
                    )

                    originalMenuList.add(
                        MenuDetail(
                            id = Constant.M_PRINCIPAL_DISCOUNT,
                            name = "Principal Discount",
                            description = "Allows the Principal to manage and provide special discounts or fee concessions to students based on eligibility, approval, or institutional policies"
                        )
                    )

                    //Hardcode till here
                    filteredMenuList.clear()
                    filteredMenuList.addAll(originalMenuList)

                    allMenuItems = filteredMenuList
                    Constant.setMenuNames(allMenuItems)
                    isLoadData()
                    setupRecyclerView()
                } else {
                    binding.gridRecyclerView.visibility = View.GONE
                    binding.rytNORecordFound.visibility = View.VISIBLE
                }
            }
        }

        appViewModel!!.isDashBoardCountData?.observe(requireActivity()) { response ->
            if (response != null) {
                val safeActivity = activity ?: return@observe
                Constant.hideLoadingEnable(safeActivity)
                // screen is touchable again -> the showcase can be closed by a tap
                // (it waits while the guided tour is still to be shown)
                if (!isTourPending()) showWhatsNewShowcaseIfNeeded()
                val status = response.status
                response.message
                if (status) {
                    val isDashboardResponse = response.data
                    isDashBoardCountData = isDashboardResponse
                    isSchoolMenuCountDetails = isDashBoardCountData!![0].menu_details
                    // isGetAds()
                    isLoadData()
                    setupRecyclerView()
                    startTourIfNeeded()
                } else {
                    // Count API said no: no tour this time, so the coach mark is not held back by it
                    showWhatsNewShowcaseIfNeeded()
                }
            }
        }


        adSlider = AdSlider(
            binding.lytAds, binding.adViewPager, binding.adDotsIndicator, binding.imgCloseAd
        )
        // Design: the banner sits under Communication, inside the menu list. Take it out of the page here;
        // the menu adapter places it once the dashboard data arrives (isLoadData).
        (binding.lytAds.parent as? ViewGroup)?.removeView(binding.lytAds)

        appViewModel!!.isGetAds?.observe(viewLifecycleOwner) { response ->
            // status false / failure -> slider hidden (handled inside AdSlider.bind)
            isAdsDisplayOptions = response?.data
                ?.firstOrNull { it.ads_display_options != null }
                ?.ads_display_options
            isSchoolAdItem = if (response?.status == true) {
                response.data.filter { it.id != null }
            } else emptyList()

            adSlider?.bind(response)
        }



        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Back first closes the guided tour (counts as seen), then the What's New showcase
                if (dashboardTour?.isShowing == true) {
                    dashboardTour?.end()
                    return
                }
                if (whatsNewShowcase?.isShowing == true) {
                    whatsNewShowcase?.dismiss()
                    return
                }
                if (userDetails!!.is_parent && userDetails!!.is_staff || userDetails!!.staff_details.size > 1) {
                    val intent = Intent(requireActivity(), PrioritySelection::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                } else {
                    handleBackPress()
                }
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)


        binding.edtSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterDashboardMenu(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        isGetAcademicYear()
        isGetAds()


        return binding.root


    }

    // The see-through school sheet only pauses the dashboard, so closing it must not load the data again.
    // The data is due only after onStart; it is loaded in onResume, because behind the sheet the dashboard
    // can be started but not resumed, and a loader shown in onStart would never be hidden.
    private var isDataDue = false

    override fun onStart() {
        super.onStart()
        isDataDue = true
    }

    private fun isGetAcademicYear() {
        appViewModel!!.isGetAcademicYear(
            access_token!!, requireActivity()
        )
    }

    private fun filterDashboardMenu(query: String) {
        filteredMenuList.clear()

        if (query.isEmpty()) {
            filteredMenuList.addAll(originalMenuList)
        } else {
            val searchText = query.lowercase()

            originalMenuList.forEach { menu ->
                if (
                    menu.name.lowercase().contains(searchText) ||
                    menu.description.lowercase().contains(searchText)
                ) {
                    filteredMenuList.add(menu)
                }
            }
        }

        if (filteredMenuList.isEmpty()) {
            binding.gridRecyclerView.visibility = View.GONE
            binding.rytNORecordFound.visibility = View.VISIBLE
        } else {
            binding.gridRecyclerView.visibility = View.VISIBLE
            binding.rytNORecordFound.visibility = View.GONE
        }

        // menu list may not have loaded yet when the user starts typing (adapter is created in the menu API callback)
        isMenuAdapter?.updateList(filteredMenuList)
    }


    private fun showBirthdayPopup() {
        val inflater = LayoutInflater.from(requireActivity())
        val view = inflater.inflate(R.layout.birthday_popup, null)

        val rootView = requireActivity().findViewById<ViewGroup>(android.R.id.content)
        val dimView = View(requireActivity()).apply {
            setBackgroundColor(AppColors.get(R.color.light_gray_8))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            isClickable = true
        }

        val layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )

        rootView.addView(dimView)
        rootView.addView(view, layoutParams)

        val txtName: TextView = view.findViewById(R.id.txtName)
        val txtDate: TextView = view.findViewById(R.id.txtDate)
        val imgProfile: ImageView = view.findViewById(R.id.imgProfile)
        val lottieView: LottieAnimationView = view.findViewById(R.id.lottieBirthday)
        val txtSchoolName: TextView = view.findViewById(R.id.txtSchoolName)
        lottieView.playAnimation()

        if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
            txtName.text = staffDetails!!.name
            txtSchoolName.text = " - " + staffDetails!!.school_name
            Glide.with(this)
                .load(staffDetails!!.staff_profile)
                .error(R.drawable.default_profile)
                .into(imgProfile)
        } else {
            txtName.text = userDetails!!.staff_details[0].name
            txtSchoolName.text = " - " + userDetails!!.staff_details[0].school_name
            Glide.with(this)
                .load(userDetails!!.staff_details[0].staff_profile)
                .error(R.drawable.default_profile)
                .into(imgProfile)
        }

        val currentDate = SimpleDateFormat("dd, MMM yyyy", Locale.ENGLISH).format(Date())
        txtDate.text = currentDate

        dimView.setOnClickListener {
            rootView.removeView(view)
            rootView.removeView(dimView)
        }
        view.alpha = 0f
        view.animate().alpha(1f).setDuration(300).start()
    }


    private fun getGlobalVariables(token: String) {
        val jsonObject = JsonObject()
        val jsonArray = JsonArray()
        jsonObject.add("key_names", jsonArray)
        appViewModel!!.isGetGlobalVariables(jsonObject, token, requireActivity())
    }

    private fun checkContactPermission() {
        val safeActivity = activity ?: return

        if (ContextCompat.checkSelfPermission(safeActivity, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                safeActivity,
                arrayOf(Manifest.permission.READ_CONTACTS),
                REQUEST_CONTACT_PERMISSION
            )
        } else {
            if (!Constant.isGlobalVariableData!!.v_card_numbers.equals("")) {

                val contacts = mutableListOf<Pair<String, String>>()

                val numbers = Constant.isGlobalVariableData!!.v_card_numbers.split(",")
                for (item in numbers) {
                    contacts.add(
                        Pair(
                            Constant.isGlobalVariableData!!.contact_display_name,
                            item.trim()
                        )
                    )
                }
                val missingContacts = contacts.filterNot { contactExists(it.second) }
                if (missingContacts.isNotEmpty()) {
                    saveContactsPopup(missingContacts)
                }

            }
        }
    }

    private fun contactExists(phoneNumber: String): Boolean {
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )

        val projection = arrayOf(ContactsContract.PhoneLookup._ID)
        var exists = false
        val resolver = requireActivity().contentResolver
        val cursor = resolver.query(uri, projection, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                exists = true
            }
        }
        return exists
    }

    private fun saveContactsPopup(missingContacts: List<Pair<String, String>>) {
        val inflater = LayoutInflater.from(activity)
        val view = inflater.inflate(R.layout.save_contact_popup, null)

        val alertTitle: TextView = view.findViewById(R.id.alertTitle)
        val alertMessage: TextView = view.findViewById(R.id.alertMessage)
        alertTitle.text = Constant.isGlobalVariableData!!.contact_alert_title
        alertMessage.text = Constant.isGlobalVariableData!!.contact_alert_content
        // caller name in the illustration = the name the contact is saved with (API contact_display_name)
        view.findViewById<TextView>(R.id.lblScpCallerName).text =
            Constant.isGlobalVariableData!!.contact_display_name?.takeIf { it.isNotBlank() } ?: getString(R.string.app_name)

        // lblSave is the button row (icon + label) in the redesigned popup
        val btnSave: View = view.findViewById(R.id.lblSave)
        val btnNo: TextView = view.findViewById(R.id.lblNo)

        val rootView = requireActivity().findViewById<ViewGroup>(android.R.id.content)

        val dimView = View(activity).apply {
            setBackgroundColor(AppColors.get(R.color.sc_scp_scrim)) // design scrim
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
            isClickable = true // prevent clicks on background
        }

        val marginInPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 20f, requireActivity().resources.displayMetrics
        ).toInt()

        val popupLayoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER
            setMargins(marginInPx, 0, marginInPx, 0)
        }

        rootView.addView(dimView)
        rootView.addView(view, popupLayoutParams)

        val closePopup = {
            rootView.removeView(view)
            rootView.removeView(dimView)
        }

        btnSave.setOnClickListener {
            closePopup()
            saveContacts(missingContacts)
        }
        btnNo.setOnClickListener {
            closePopup()
        }
        // design: the close (X) button and a tap on the dimmed background also dismiss
        view.findViewById<View>(R.id.btnScpClose).setOnClickListener { closePopup() }
        dimView.setOnClickListener { closePopup() }
        dimView.isFocusable = true
        dimView.isFocusableInTouchMode = true
    }

    private fun saveContacts(missingContacts: List<Pair<String, String>>) {
        val newContacts = Array(missingContacts.size) { "" }
        // Loop through and check which contacts are missing
        for (i in missingContacts.indices) {
            val contact = missingContacts[i]
            if (!contactExists(contact.second)) {
                Log.d("Index", "Current index = $i")
                newContacts[i] = contact.second
            }
        }

        // Convert image to byte array (for contact photo)
        val bitmap = BitmapFactory.decodeResource(resources, R.drawable.school_splash_logo)
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        val byteArray = stream.toByteArray()

        val data = ArrayList<ContentValues>()

        // Add contact photo
        val rowPhoto = ContentValues().apply {
            put(
                ContactsContract.Data.MIMETYPE,
                ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE
            )
            put(ContactsContract.CommonDataKinds.Photo.PHOTO, byteArray)
        }
        data.add(rowPhoto)

        // Add all phone numbers
        for (i in newContacts.indices) {
            val number = newContacts[i]
            if (number.isNotEmpty()) {
                val rowNumber = ContentValues().apply {
                    put(
                        ContactsContract.RawContacts.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    )
                    put(ContactsContract.CommonDataKinds.Phone.NUMBER, number)
                    put(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    )
                }
                data.add(rowNumber)
            }
        }

        // Prepare Intent to insert contact (user will confirm)
        val intent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
        intent.putExtra(
            ContactsContract.Intents.Insert.NAME,
            Constant.isGlobalVariableData!!.contact_display_name
        ) // set contact name
        intent.putParcelableArrayListExtra(ContactsContract.Intents.Insert.DATA, data)

        startActivityForResult(intent, 100)
    }

    private fun setupRecyclerView() {
        val safeActivity = activity ?: return

        if (!FrequentSchoollyUsedMenuItems.isNullOrEmpty()) {
            binding.autoScrollRecyclerView.visibility = View.VISIBLE
            binding.lblFrequentlyUsed.visibility = View.VISIBLE

            layoutManager =
                LinearLayoutManager(safeActivity, LinearLayoutManager.HORIZONTAL, false)
            binding.autoScrollRecyclerView.layoutManager = layoutManager

            adapter = AutoScrollAdapterWithDots(
                FrequentSchoollyUsedMenuItems!!,
                isSchoolMenuCountDetails,
                this
            )
            binding.autoScrollRecyclerView.adapter = adapter

            if (binding.autoScrollRecyclerView.onFlingListener == null) {
                snapHelper.attachToRecyclerView(binding.autoScrollRecyclerView)
            }

            currentPosition = adapter.getMiddlePosition()
            layoutManager.scrollToPosition(currentPosition)

        } else {
            binding.autoScrollRecyclerView.visibility = View.GONE
            binding.lblFrequentlyUsed.visibility = View.GONE
        }
    }

    private fun isLoadData() {
        val safeActivity = activity ?: return

        isMenuAdapter = SchoolMenuAdapter(
            safeActivity,
            this,
            filteredMenuList,
            isSchoolMenuCountDetails,
            Constant.isShimmerViewDisable
        )

        // Redesign: sectioned menu (Communication / Attendance / Academics / More)
        binding.gridRecyclerView.layoutManager =
            DashboardMenuAdapter.gridLayoutManager(safeActivity, isMenuAdapter!!)
        binding.gridRecyclerView.adapter = isMenuAdapter
        isMenuAdapter!!.showAdsAfterCommunication(binding.lytAds)
    }

    override fun onClick(p0: View?) {
        when (p0?.id) {
            R.id.imgNotification -> {
                val intent = Intent(requireActivity(), Notification::class.java)
                startActivity(intent)
            }

            // Design: one search field. Search swaps the Search | What's new row for the field; X swaps back.
            R.id.imgSearch -> {
                binding.lnrSearchBar.visibility = View.GONE
                binding.rytsearch.visibility = View.VISIBLE
                binding.edtSearch.requestFocus()
            }

            R.id.imgSearchClose -> {
                hideKeyboard(binding.edtSearch)
                binding.edtSearch.text.clear()
                binding.rytsearch.visibility = View.GONE
                binding.lnrSearchBar.visibility = View.VISIBLE
            }

        }
    }

    private fun hideKeyboard(view: View) {
        val imm = requireContext()
            .getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(view.windowToken, 0)
        view.clearFocus()
    }

    private fun handleBackPress() {
        AlertDialog.Builder(requireContext()).setTitle(getString(R.string.Go_Back))
            .setMessage(getString(R.string.Do_you_want_Exit))
            .setPositiveButton(getString(R.string.Yes)) { _, _ ->
                requireActivity().finishAffinity()
            }.setNegativeButton(getString(R.string.No), null).show()
    }


    private fun isDashBoardData() {
        isMenuAdapter =
            SchoolMenuAdapter(requireActivity(), this, null, null, Constant.isShimmerViewShow)
        binding.gridRecyclerView.layoutManager =
            DashboardMenuAdapter.gridLayoutManager(requireContext(), isMenuAdapter!!)
        binding.gridRecyclerView.adapter = isMenuAdapter
        val language_Code=SharedPreference.getLanguage(requireActivity())?:"en"


        appViewModel!!.isDashBoardData(
            access_token, Constant.staff_, mobile_number,language_Code,requireActivity()
        )
    }

    private fun isGetAds() {
        activity?.let { safeActivity ->
            appViewModel?.isGetAds(access_token, MenuAds.DASHBOARD_MENU_ID, safeActivity)
        }
    }


    override fun onResume() {
        super.onResume()
        if (!isDataDue) {
            // onPause closed the tour and the What's New showcase: bring them back on the loaded menus
            if (isDashBoardCountData != null) {
                if (isTourPending()) startTourIfNeeded() else showWhatsNewShowcaseIfNeeded()
            }
            return
        }
        isDataDue = false
        Constant.showLoadingDisableScreen(requireActivity())
        isDashBoardData()
        setupRecyclerView()
        // Design (dashboard): "nothing moves on its own" -> the dashboard ad banner is swipe-only,
        // so its auto-advance timer is not started here. AdSlider itself (shared) is unchanged.
        Log.d("Loading", "Dashboard Data is Refreshed")
    }

    override fun onPause() {
        super.onPause()
        Constant.stopDelay()
        adSlider?.stop()
        // not closed by the user -> not saved, shown again next time
        stopWatchingPopups()
        whatsNewShowcase?.remove()
        // The menus can be loaded again in onResume (targets are replaced): close the tour, start it again then
        dashboardTour?.dismiss()
        dashboardTour = null
        isTourStarted = false
    }

    // Redesign guided tour: shown once per side (school / parent) after the menus load; skipping,
    // finishing or backing out marks it as seen for good (SharedPreference.KEY_SCHOOL_DASHBOARD_TOUR)
    private var dashboardTour: DashboardTour? = null
    private var isTourStarted = false

    private fun isTourPending(): Boolean {
        val safeActivity = activity ?: return false
        return !SharedPreference.isTourShown(safeActivity, SharedPreference.KEY_SCHOOL_DASHBOARD_TOUR)
    }

    private fun startTourIfNeeded() {
        if (isTourStarted || !isTourPending()) return
        binding.gridRecyclerView.post {
            val safeActivity = activity ?: return@post
            if (isTourStarted || !isResumed || view == null) return@post
            val steps = (isMenuAdapter as? DashboardMenuAdapter)?.tourSteps(binding.gridRecyclerView).orEmpty()
            // No tour possible (no menus): the What's new coach mark must not keep waiting for it
            if (steps.isEmpty()) {
                showWhatsNewShowcaseIfNeeded()
                return@post
            }
            isTourStarted = true
            dashboardTour = DashboardTour(safeActivity, binding.scrollHome, steps) {
                SharedPreference.setTourShown(safeActivity, SharedPreference.KEY_SCHOOL_DASHBOARD_TOUR)
                dashboardTour = null
                binding.scrollHome.scrollTo(0, 0)
                showWhatsNewShowcaseIfNeeded()
            }.also { it.show() }
        }
    }

    override fun onDestroyView() {
        adSlider?.stop()
        adSlider = null
        stopWatchingPopups()
        whatsNewShowcase?.remove()
        whatsNewShowcase = null
        super.onDestroyView()
    }

    private fun openWhatsNew() {
        startActivity(Intent(requireActivity(), WhatsNewActivity::class.java))
    }

    /** NEW icon: school feature version (Constant) newer than the saved one (SharedPreference). */
    private fun isNewFeatureAvailable(): Boolean {
        val safeActivity = activity ?: return false
        return Constant.currentSchoolVersion > SharedPreference.getSavedSchoolFeatureVersion(safeActivity)
    }

    /** NEW icon clicked: save the current school version, hide the icon now, then the existing navigation. */
    private fun onNewFeatureClicked() {
        val safeActivity = activity ?: return
        SharedPreference.setSavedSchoolFeatureVersion(safeActivity, Constant.currentSchoolVersion)
        binding.lottieWhatsNew.visibility = View.GONE
        openWhatsNew()
    }

    /**
     * Shows the What's New showcase once per new home screen (nothing saved), always LAST:
     * it waits until the loader, app tour, festival, birthday and save-contact popups are all
     * closed. Those popups are not changed; they are only detected on screen.
     */
    private fun showWhatsNewShowcaseIfNeeded() {
        if (activity == null || !isResumed || view == null) return
        // closed by the user on this screen -> not again until a new home screen is created
        if (whatsNewShowcase?.isClosedByUser != false) return
        // NEW icon hidden (feature already clicked) -> no showcase
        if (!binding.lottieWhatsNew.isVisible) return
        startWatchingPopups()
        updateWhatsNewShowcase()
    }

    // a popup added or removed changes the layout; the tour closing gives the window focus back
    private val popupLayoutWatcher = ViewTreeObserver.OnGlobalLayoutListener {
        updateWhatsNewShowcase()
    }
    private val popupFocusWatcher = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
        if (hasFocus) updateWhatsNewShowcase()
    }
    private var isWatchingPopups = false

    private fun startWatchingPopups() {
        if (isWatchingPopups) return
        val observer = activity?.window?.decorView?.viewTreeObserver ?: return
        observer.addOnGlobalLayoutListener(popupLayoutWatcher)
        observer.addOnWindowFocusChangeListener(popupFocusWatcher)
        isWatchingPopups = true
    }

    private fun stopWatchingPopups() {
        if (!isWatchingPopups) return
        isWatchingPopups = false
        val observer = activity?.window?.decorView?.viewTreeObserver ?: return
        if (!observer.isAlive) return
        observer.removeOnGlobalLayoutListener(popupLayoutWatcher)
        observer.removeOnWindowFocusChangeListener(popupFocusWatcher)
    }

    /** Show when nothing else is on screen; step aside (not saved) if another popup comes up. */
    private fun updateWhatsNewShowcase() {
        if (activity == null) return
        val showcase = whatsNewShowcase ?: return
        if (!isResumed || view == null || showcase.isClosedByUser || !binding.lottieWhatsNew.isVisible) {
            stopWatchingPopups()
            return
        }
        if (isOtherPopupOnScreen()) {
            if (showcase.isShowing) showcase.remove()
        } else if (!showcase.isShowing) {
            binding.lottieWhatsNew.post {
                if (isResumed && !isOtherPopupOnScreen()) whatsNewShowcase?.show()
            }
        }
    }

    /** True while the loader, app tour, festival, birthday or save-contact popup is open. */
    private fun isOtherPopupOnScreen(): Boolean {
        val safeActivity = activity ?: return false
        val content = safeActivity.findViewById<ViewGroup>(android.R.id.content) ?: return false

        // app tour (SchoolDashboard, BASE_APP): TourDialog shown with this tag
        val tour = safeActivity.supportFragmentManager
            .findFragmentByTag(Constant.parent_dashboard_tour) as? DialogFragment
        if (tour?.dialog?.isShowing == true) return true

        return content.findViewWithTag<View>(DashboardTour.TAG) != null ||      // guided tour
                content.findViewWithTag<View>(Constant.LOADER_TAG) != null ||   // loader
                content.findViewById<View>(R.id.festivalRoot) != null ||       // festival_popup.xml
                content.findViewById<View>(R.id.lottieBirthday) != null ||     // birthday_popup.xml
                content.findViewById<View>(R.id.lblSave) != null               // save_contact_popup.xml
    }

    override fun onClick(data: MenuDetail) {

        val activityClass = when (data.id) {
            Constant.M_COMMUNICATION -> CommunicationSchool::class.java
            Constant.M_ASSIGNMENT -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    AssignmentCreate::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        AssignmentCreate::class.java
                    }
                }
            }

            Constant.M_HOMEWORK -> {

                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    HomeWorkCreate::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        HomeWorkCreate::class.java
                    }
                }
            }

            Constant.M_QUIZ_EXAM -> {
                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    ExamQuiz::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        ExamQuiz::class.java
                    }
                }
            }

            Constant.M_ATTENDANCE_MARKING -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    AttendanceMark::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        AttendanceMark::class.java
                    }
                }
            }

            Constant.M_ABSENTEES_REPORT -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    AbsenteesReport::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        AbsenteesReport::class.java
                    }
                }
            }

            Constant.M_SCHOOL_STRENGTH -> {
                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    SchoolStrength::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        SchoolStrength::class.java
                    }
                }
            }

            Constant.M_NOTICEBOARD -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    NoticeBoardReport::class.java
                } else {
                    CreateNoticeBoard::class.java
                }
            }

            Constant.M_SCHOOL_CLASS_EVENTS -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    CreateEvent::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        CreateEvent::class.java
                    }
                }
            }

            Constant.M_MESSAGES_FROM_MANAGEMENT -> {
                MessageFromManagement::class.java
            }

            Constant.M_INTERACTION_WITH_STUDENT -> {
                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    InteractionWithStudent::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        InteractionWithStudent::class.java
                    }
                }
            }


            Constant.M_DAILY_COLLECTION -> {
                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    DailyCollection::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        DailyCollection::class.java
                    }
                }
            }

            Constant.M_STUDENT_REPORT -> {
                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    StudentReport::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        StudentReport::class.java
                    }
                }
            }

            Constant.M_LESSON_PLAN -> {

                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    LessonPlan::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        LessonPlan::class.java
                    }
                }
            }

            Constant.M_FEE_PENDING_REPORT -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    //go to fee pending report
                    FeePendingReport::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        //go to fee pending report
                        FeePendingReport::class.java
                    }
                }
            }

            Constant.M_MARK_YOUR_ATTENDANCE -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    //go to geometric mark attendance page
                    MarkYourAttendance::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        //go to geometric mark attendance page
                        MarkYourAttendance::class.java
                    }
                }
            }

            Constant.M_STAFF_WISE_ATTENDANCE_REPORT -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    AttendanceReportFromStaff::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        AttendanceReportFromStaff::class.java
                    }
                }
            }

            Constant.M_PTM -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    //go to ptm page
                    PTM::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        //go to ptm page
                        PTM::class.java
                    }
                }
            }

            Constant.M_ATTACHMENTS -> {
                Attachment::class.java
            }

            Constant.M_LEAVE_REQUEST -> {
                if (userDetails!!.staff_role.equals(Constant.isStaffRole)) {
                    LeaveRequests::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        LeaveRequests::class.java
                    }
                }
            }

            Constant.M_VERY_IMPORTANT_INFO -> ImportantInfo::class.java
            Constant.M_ONLINE_TEXT_BOOK -> Ebooks::class.java

            Constant.M_FEEDBACK -> ImportantInfo::class.java
            Constant.M_SCHOOL_NEEDS -> SchoolNeeds::class.java

            Constant.M_LSRW -> {
                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    LsrwMain::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        LsrwMain::class.java
                    }
                }
            }

            Constant.M_UPLOAD_MARKS -> {
                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    ClassList::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        ClassList::class.java
                    }
                }
            }

            Constant.M_COUPON_PACKET -> {
                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    CouponDashboardActivity::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        CouponDashboardActivity::class.java
                    }
                }
            }

            Constant.M_STAFF_LEAVE_REQUEST -> {
                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    StaffLeaveRequest::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        StaffLeaveRequest::class.java
                    }
                }
            }

            Constant.M_APPROVE_STAFF_LEAVE_REQUEST -> {

                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    ApproveStaffLeaveRequest::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        ApproveStaffLeaveRequest::class.java
                    }
                }
            }

            Constant.M_HOSTEL-> {

                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    HostelList::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        HostelList::class.java
                    }
                }
            }

            Constant.M_LIVE_BUS_TRACKING-> {

                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    BusList::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        BusList::class.java
                    }
                }
            }

            Constant.M_CLASSTEST-> {

                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    StandardActivity::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        StandardActivity::class.java
                    }
                }
            }


            Constant.M_RAISECONCERN-> {

                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    SchoolRaiseConcernActivity::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        SchoolRaiseConcernActivity::class.java
                    }
                }
            }

            Constant.M_LIBRARY-> {

                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    LibraryActivity::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        LibraryActivity::class.java
                    }
                }
            }

            Constant.M_PRINCIPAL_DISCOUNT-> {

                if (userDetails!!.staff_role == Constant.isStaffRole) {
                    FeeDiscount::class.java
                } else {
                    if (userDetails!!.staff_details.size > 1) {
                        SchoolList::class.java
                    } else {
                        FeeDiscount::class.java
                    }
                }
            }




            else -> null
        }
        activityClass?.let {
            startActivity(Intent(requireActivity(), it))
        }
    }
}