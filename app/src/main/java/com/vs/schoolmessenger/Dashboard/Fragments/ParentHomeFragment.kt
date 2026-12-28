package com.vs.schoolmessenger.Dashboard.Fragments

import com.vs.schoolmessenger.Utils.AppColors

import com.vs.schoolmessenger.Dashboard.School.DashboardTour
import com.vs.schoolmessenger.Dashboard.School.DashboardMenuAdapter
import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.animation.PathInterpolator
import androidx.core.view.isInvisible
import com.bumptech.glide.request.target.DrawableImageViewTarget
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.className
import com.vs.schoolmessenger.Dashboard.School.DashboardMenuIcons
import com.vs.schoolmessenger.School.QuizExam.showSign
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
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import com.airbnb.lottie.LottieAnimationView
import com.bumptech.glide.Glide
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.ChildDetails
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.UserDetails
import com.vs.schoolmessenger.CommonScreens.Ads.AdSlider
import com.vs.schoolmessenger.CommonScreens.Ads.MenuAds
import com.vs.schoolmessenger.CommonScreens.Ads.AdsDisplayOptions
import com.vs.schoolmessenger.CommonScreens.MenuDetails.DashboardCountData
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuClickListener
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuDetail
import com.vs.schoolmessenger.Dashboard.Combination.PrioritySelection
import com.vs.schoolmessenger.Dashboard.Parent.ChildMenuAdapter
import com.vs.schoolmessenger.Dashboard.Parent.ExamMark
import com.vs.schoolmessenger.Dashboard.Parent.ParentDashboard
import com.vs.schoolmessenger.Dashboard.School.AutoScrollAdapterWithDots
import com.vs.schoolmessenger.Dashboard.School.WhatsNewShowcase
import com.vs.schoolmessenger.Dashboard.Settings.Notification.Notification
import com.vs.schoolmessenger.Dashboard.Settings.WhatsNew.WhatsNewActivity
import com.vs.schoolmessenger.Parent.Assignment.Assignment
import com.vs.schoolmessenger.Parent.Attachment.Attachment
import com.vs.schoolmessenger.Parent.Attendance.Attendance
import com.vs.schoolmessenger.Parent.BusTracking.BusList
import com.vs.schoolmessenger.Parent.CertificateRequest.CertificateRequest
import com.vs.schoolmessenger.Parent.ClassTestMark.Activity.ClassTest
import com.vs.schoolmessenger.Parent.Communication.CommunicationParent
import com.vs.schoolmessenger.Parent.Coupon.CouponView.CouponDashboardActivity
import com.vs.schoolmessenger.Parent.EBooks.Ebooks
import com.vs.schoolmessenger.Parent.EventsHolidays.EventActivty.Event
import com.vs.schoolmessenger.Parent.FeeDetails.FeeDetails
import com.vs.schoolmessenger.Parent.Homework.HomeWork
import com.vs.schoolmessenger.Parent.Hostel.ParentHostelDashboard
import com.vs.schoolmessenger.Parent.InteractionWithStaff.InteractionWithStaff
import com.vs.schoolmessenger.Parent.LSRW.LSRW
import com.vs.schoolmessenger.Parent.Noticeboard.NoticeBoard
import com.vs.schoolmessenger.Parent.PTM.PTM
import com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamselection.ParentSelectExamActivity
import com.vs.schoolmessenger.Parent.QuizExam.Quiz
import com.vs.schoolmessenger.Parent.RaiseConcern.RaiseConcernActivity
import com.vs.schoolmessenger.Parent.StudentLibrary.StudentLibrary
import com.vs.schoolmessenger.Parent.Timetable.TimeTable
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.LibraryActivity
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FestivalPopup
import com.vs.schoolmessenger.Utils.Constant.FrequentParentlyUsedMenuItems
import com.vs.schoolmessenger.Utils.Constant.isParentAdItem
import com.vs.schoolmessenger.Utils.Constant.isParentContactDetails
import com.vs.schoolmessenger.Utils.Constant.isParentDashBoardData
import com.vs.schoolmessenger.Utils.Constant.isParentMenuCountDetails
import com.vs.schoolmessenger.Utils.Constant.isParentMenuDetails
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.ParentHomeFragmentBinding
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ParentHomeFragment : Fragment(), View.OnClickListener, MenuClickListener {

    private lateinit var binding: ParentHomeFragmentBinding
    private var isMenuAdapter: ChildMenuAdapter? = null
    var childDetails: ChildDetails? = null
    var userDetails: UserDetails? = null
    private var appViewModel: App? = null
    var isDashBoardCountData: List<DashboardCountData>? = null
    var access_token = ""

    var isAdsDisplayOptions: AdsDisplayOptions? = null
    private lateinit var allMenuItems: List<MenuDetail>
    private val isMenuItems = mutableListOf<MenuDetail>()
    private val snapHelper = PagerSnapHelper()
    private lateinit var adapter: AutoScrollAdapterWithDots
    private lateinit var layoutManager: LinearLayoutManager

    private var currentPosition = 0
    private var mobile_number = ""
    private val REQUEST_CONTACT_PERMISSION = 1001

    private var originalMenuList = ArrayList<MenuDetail>()
    private var filteredMenuList = ArrayList<MenuDetail>()
    private var adSlider: AdSlider? = null

    // What's New sparkle button + showcase bubble (once per new home screen, nothing saved)
    private var whatsNewShowcase: WhatsNewShowcase? = null


    @SuppressLint("ClickableViewAccessibility", "SetTextI18n")
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {

        binding = ParentHomeFragmentBinding.inflate(layoutInflater)
        requireActivity().window?.let { window ->
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = true // Redesign: white header, dark icons
            }
        }
        binding.imgNotification.setOnClickListener(this)
        binding.imgSearch.setOnClickListener(this)
        binding.imgSearchClose.setOnClickListener(this)
        childDetails = SharedPreference.getChildDetails(requireActivity())
        userDetails = SharedPreference.getUserDetails(requireActivity())
        mobile_number = SharedPreference.getMobileNumber(requireActivity()).toString()
        access_token = childDetails!!.access_token
        showChild()
        Constant.checkBiometricSupport(requireActivity())
        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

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


        if (isParentDashBoardData == null || isParentDashBoardData!!.isEmpty()) {
            isDashBoardData()
        } else {
            isLoadData()
            setupRecyclerView()
            appViewModel!!.isDashBoardCountData(
                access_token, Constant.parent, requireActivity()
            )
        }
        binding.imgBurgerMenu.setOnClickListener {
            (activity as? ParentDashboard)?.openDrawer()
        }

        // What's New: sparkle button opens the same screen as Settings -> What's New
        // NEW icon: checked on every dashboard init; shown only while
        // Constant.currentParentVersion > saved parent version (SharedPreference, default 0)
        binding.lottieWhatsNew.visibility =
            if (isNewFeatureAvailable()) View.VISIBLE else View.GONE
        binding.lottieWhatsNew.setOnClickListener { onNewFeatureClicked() }
        // The What's New button is always shown; only the sparkle marks something new
        binding.lnrWhatsNew.setOnClickListener { onNewFeatureClicked() }
        // dimBackground: grey out the rest of the screen so the focus is on the button + bubble
        whatsNewShowcase = WhatsNewShowcase(
            requireActivity(), binding.lottieWhatsNew, dimBackground = true
        ) {
            // sparkle tapped inside the showcase / "Explore Now" -> same as tapping the NEW icon
            onNewFeatureClicked()
        }

        appViewModel!!.isDashBoardData?.observe(requireActivity()) { response ->
            val safeActivity = activity ?: return@observe
            val dashboard = response?.takeIf { it.status }?.data?.firstOrNull()
            if (dashboard == null) {
                onMenusFailed(response?.message)
                return@observe
            }
            isParentDashBoardData = response.data

            // festival first, so a birthday popup (if any) sits on top of it
            if (dashboard.is_festival) FestivalPopup.show(safeActivity, dashboard.festival_details)
            if (dashboard.is_birthday) showBirthdayPopup()

            isParentContactDetails = dashboard.contactDetails
            isParentMenuDetails = dashboard.menus
            FrequentParentlyUsedMenuItems = dashboard.frequently_used

            originalMenuList.clear()
            originalMenuList.addAll(isParentMenuDetails.orEmpty())
            // The dashboard API does not send the library yet; once it does, only its own entry is shown
            if (originalMenuList.none { it.id == Constant.M_LIBRARY }) {
                originalMenuList.add(MenuDetail(Constant.M_LIBRARY, getString(R.string.lib_title), getString(R.string.lib_subtitle)))
            }
            filteredMenuList.clear()
            filteredMenuList.addAll(originalMenuList)
            allMenuItems = filteredMenuList

            //We are saving the menu name in list to use anywhere
            Constant.setMenuNames(allMenuItems)
            binding.lytEmpty.root.isVisible = false
            binding.gridRecyclerView.isVisible = true
            isLoadData()
            setupRecyclerView()
            appViewModel!!.isDashBoardCountData(access_token, Constant.parent, safeActivity)
        }

        appViewModel!!.isDashBoardCountData?.observe(requireActivity()) { response ->
            if (activity == null) return@observe
            finishLoading()
            // screen is touchable again -> the showcase can be closed by a tap
            // (it waits while the guided tour is still to be shown)
            if (!isTourPending()) showWhatsNewShowcaseIfNeeded()
            val counts = response?.takeIf { it.status }?.data?.firstOrNull()
            if (counts != null) {
                isDashBoardCountData = response.data
                isParentMenuCountDetails = counts.menu_details
                isLoadData()
                setupRecyclerView()
            }
            startTourIfNeeded()
        }

        adSlider = AdSlider(
            binding.lytAds, binding.adViewPager, binding.adDotsIndicator, binding.imgCloseAd
        )
        // The banner sits under "From the school", inside the menu list. Take it out of the page here;
        // the menu adapter places it once the dashboard data arrives (isLoadData).
        (binding.lytAds.parent as? ViewGroup)?.removeView(binding.lytAds)

        appViewModel!!.isGetAds?.observe(viewLifecycleOwner) { response ->
            // status false / failure -> slider hidden (handled inside AdSlider.bind)
            isAdsDisplayOptions = response?.data
                ?.firstOrNull { it.ads_display_options != null }
                ?.ads_display_options
            isParentAdItem = if (response?.status == true) {
                response.data.filter { it.id != null }
            } else emptyList()

            adSlider?.bind(response)
        }
        isGetAds()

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

        return binding.root
    }

    override fun onStart() {
        super.onStart()
        Constant.showLoadingDisableScreen(requireActivity())
    }

    private fun showChild() {
        val child = childDetails ?: return
        binding.username.text = child.name
        binding.lblSchoolName.text = child.school_name
        binding.lblClass.text = child.className
        binding.lblClass.isVisible = child.className.isNotEmpty()
        binding.lblInitials.text = Constant.getFirstLetters(child.name)
        // Without a photo, or when it cannot be loaded, the child's initials stand in its place
        showPicture(child.profile, binding.profileImage) { isShown ->
            binding.profileImage.isInvisible = !isShown
            binding.lblInitials.isVisible = !isShown
        }
        showPicture(child.school_logo_url, binding.imgSchoolLogo) { binding.imgSchoolLogo.isVisible = it }
        binding.lblFrequentlyUsed.lblSectionTitle.setText(R.string.sc_frequently_used)
        if (requireContext().isLargeText) makeRoomForLargeText()
    }

    /** The name goes below the buttons, and the header scrolls with the page so that the menus stay reachable. */
    private fun makeRoomForLargeText() {
        binding.lnrName.updateLayoutParams<RelativeLayout.LayoutParams> {
            removeRule(RelativeLayout.START_OF)
            removeRule(RelativeLayout.END_OF)
            removeRule(RelativeLayout.CENTER_VERTICAL)
            addRule(RelativeLayout.BELOW, R.id.imgBurgerMenu)
            marginStart = resources.getDimensionPixelSize(R.dimen.six)
            marginEnd = resources.getDimensionPixelSize(R.dimen.twele)
        }
        binding.lnrSearchBar.stackOnLargeText()

        val header = binding.lnrHeaderBlock
        binding.main.removeView(header)
        (binding.frmSchool.parent as ViewGroup).addView(header, 0)
        header.isFocusableInTouchMode = true // first focus, so the page opens at its top
    }

    /** Loads [url] into [view], a tap enlarges it. [onResult] gets false when there is no picture to show. */
    private fun showPicture(url: String?, view: ImageView, onResult: (isShown: Boolean) -> Unit) {
        onResult(!url.isNullOrBlank())
        if (url.isNullOrBlank()) return
        view.setOnClickListener { Constant.showImagePreview(requireContext(), url) }
        Glide.with(this).load(url).into(object : DrawableImageViewTarget(view) {
            override fun onLoadFailed(errorDrawable: Drawable?) {
                super.onLoadFailed(errorDrawable)
                onResult(false)
            }
        })
    }

    private fun onMenusFailed(message: String?) {
        finishLoading()
        if (originalMenuList.isNotEmpty()) {
            isLoadData()
            return
        }
        binding.gridRecyclerView.isVisible = false
        binding.lytEmpty.showSign(
            message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.something_went_wrong_please_try_again_later),
            icon = R.drawable.ic_sc_squares_four_duo
        ) {
            activity?.let { Constant.showLoadingDisableScreen(it) }
            binding.lytEmpty.root.isVisible = false
            binding.gridRecyclerView.isVisible = true
            isDashBoardData()
        }
    }

    private fun finishLoading() {
        activity?.let { Constant.hideLoadingEnable(it) }
        if (!binding.imgBus.isVisible) driveBusIn()
    }

    /** Design: the bus drives up to the school once, when the page is ready. */
    private fun driveBusIn() = with(binding.imgBus) {
        translationX = -resources.getDimension(R.dimen.one_fifty)
        isVisible = true
        animate().translationX(0f).setStartDelay(BUS_DELAY).setDuration(BUS_DURATION)
            .setInterpolator(PathInterpolator(0.2f, 0.7f, 0.2f, 1f)).start()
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
            binding.lytEmpty.showSign(getString(R.string.sc_no_menu_found))
        } else {
            binding.gridRecyclerView.visibility = View.VISIBLE
            binding.lytEmpty.root.isVisible = false
        }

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
        txtName.text = childDetails!!.name
        txtSchoolName.text = " - " + childDetails!!.school_name
        val currentDate = SimpleDateFormat("dd, MMM yyyy", Locale.ENGLISH).format(Date())
        txtDate.text = currentDate
        Glide.with(this)
            .load(childDetails!!.profile)
            .error(R.drawable.default_profile)
            .into(imgProfile)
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

        if (!FrequentParentlyUsedMenuItems.isNullOrEmpty()) {
            binding.autoScrollRecyclerView.visibility = View.VISIBLE
            binding.lblFrequentlyUsed.root.visibility = View.VISIBLE

            layoutManager =
                LinearLayoutManager(safeActivity, LinearLayoutManager.HORIZONTAL, false)
            binding.autoScrollRecyclerView.layoutManager = layoutManager

            adapter = AutoScrollAdapterWithDots(
                FrequentParentlyUsedMenuItems!!,
                isParentMenuCountDetails,
                this,
                DashboardMenuIcons::parentIconFor
            )
            binding.autoScrollRecyclerView.adapter = adapter

            if (binding.autoScrollRecyclerView.onFlingListener == null) {
                snapHelper.attachToRecyclerView(binding.autoScrollRecyclerView)
            }

            currentPosition = adapter.getMiddlePosition()
            layoutManager.scrollToPosition(currentPosition)

        } else {
            binding.autoScrollRecyclerView.visibility = View.GONE
            binding.lblFrequentlyUsed.root.visibility = View.GONE
        }

    }

    private fun handleBackPress() {
        AlertDialog.Builder(requireContext()).setTitle(getString(R.string.Go_Back))
            .setMessage(getString(R.string.Do_you_want_Exit))
            .setPositiveButton(getString(R.string.Yes)) { _, _ ->
                requireActivity().finishAffinity()
            }.setNegativeButton(getString(R.string.No), null).show()
    }

    private fun isLoadData() {
        val safeActivity = activity ?: return
        // The guided tour points at the rows on the screen; a late answer must not replace them
        if (dashboardTour?.isShowing == true) return

        isMenuAdapter = ChildMenuAdapter(
            safeActivity,
            this,
            filteredMenuList,
            isParentMenuCountDetails,
            Constant.isShimmerViewDisable
        )

        binding.gridRecyclerView.layoutManager =
            DashboardMenuAdapter.gridLayoutManager(safeActivity, isMenuAdapter!!)
        binding.gridRecyclerView.adapter = isMenuAdapter
        isMenuAdapter!!.showAdsAfterCommunication(binding.lytAds)
    }

    private fun isDashBoardData() {

        val adapter =
            ChildMenuAdapter(requireActivity(), this, null, null, Constant.isShimmerViewShow)
        binding.gridRecyclerView.layoutManager =
            DashboardMenuAdapter.gridLayoutManager(requireContext(), adapter)
        binding.gridRecyclerView.adapter = adapter

        Log.d("isToken", childDetails!!.access_token)
        val language_Code=SharedPreference.getLanguage(requireActivity())?:"en"
        appViewModel!!.isDashBoardData(
            childDetails!!.access_token, Constant.parent, mobile_number,language_Code, requireActivity()
        )
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun filter(text: String) {
        val query = text.lowercase(Locale.ROOT)
        val filtered = if (query.isEmpty()) {
            allMenuItems
        } else {
            allMenuItems.filter {
                it.name.lowercase(Locale.ROOT).contains(query) == true
            }
        }
        isMenuItems.clear()
        isMenuItems.addAll(filtered)
        isMenuAdapter!!.updateList(isMenuItems.toList())
    }


    override fun onClick(p0: View?) {
        when (p0?.id) {
            R.id.imgNotification -> {
                Constant.isParentChoose = true
                val intent = Intent(requireActivity(), Notification::class.java)
                startActivity(intent)
            }

            // One search field: it takes the place of the button row, and X brings the row back
            R.id.imgSearch -> {
                binding.lnrSearchBar.visibility = View.GONE
                binding.rytsearch.visibility = View.VISIBLE
                binding.frmSchool.isVisible = false
                binding.edtSearch.requestFocus()
            }

            R.id.imgSearchClose -> {
                hideKeyboard(binding.edtSearch)
                binding.edtSearch.text.clear()
                binding.rytsearch.visibility = View.GONE
                binding.lnrSearchBar.visibility = View.VISIBLE
                binding.frmSchool.isVisible = true
            }
        }
    }

    private fun hideKeyboard(view: View) {
        val imm = requireContext()
            .getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(view.windowToken, 0)
        view.clearFocus()
    }

    private fun isGetAds() {
        activity?.let { safeActivity ->
            appViewModel?.isGetAds(childDetails!!.access_token, MenuAds.DASHBOARD_MENU_ID, safeActivity)
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d("Loading", "Dashboard Data is Loading")
        isDashBoardData()
        // Design (dashboard): "nothing moves on its own" -> the dashboard ad banner is swipe-only,
        // so its auto-advance timer is not started here. AdSlider itself (shared) is unchanged.
    }

    override fun onPause() {
        super.onPause()
        Log.d("Status", "onPause")
        adSlider?.stop()
        // left without closing it -> shown again when this screen comes back
        stopWatchingPopups()
        whatsNewShowcase?.remove()
        // The home reloads its menus in onResume (targets are replaced): close the tour, start it again then
        dashboardTour?.dismiss()
        dashboardTour = null
        isTourStarted = false
    }

    // Redesign guided tour: shown once per side (school / parent) after the menus load; skipping,
    // finishing or backing out marks it as seen for good (SharedPreference.KEY_PARENT_DASHBOARD_TOUR)
    private var dashboardTour: DashboardTour? = null
    private var isTourStarted = false

    private fun isTourPending(): Boolean {
        val safeActivity = activity ?: return false
        return !SharedPreference.isTourShown(safeActivity, SharedPreference.KEY_PARENT_DASHBOARD_TOUR)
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
                SharedPreference.setTourShown(safeActivity, SharedPreference.KEY_PARENT_DASHBOARD_TOUR)
                dashboardTour = null
                binding.scrollHome.scrollTo(0, 0)
                showWhatsNewShowcaseIfNeeded()
            }.also { it.show() }
        }
    }

    override fun onDestroyView() {
        binding.imgBus.animate().cancel()
        adSlider?.stop()
        adSlider = null
        stopWatchingPopups()
        whatsNewShowcase?.remove()
        whatsNewShowcase = null
        super.onDestroyView()
    }

    private fun openWhatsNew() {
        // parent side -> WhatsNewActivity uses the child access token (same as the bell)
        Constant.isParentChoose = true
        startActivity(Intent(requireActivity(), WhatsNewActivity::class.java))
    }

    /** NEW icon: parent feature version (Constant) newer than the saved one (SharedPreference). */
    private fun isNewFeatureAvailable(): Boolean {
        val safeActivity = activity ?: return false
        return Constant.currentParentVersion > SharedPreference.getSavedParentFeatureVersion(safeActivity)
    }

    /** NEW icon clicked: save the current parent version, hide the icon now, then the existing navigation. */
    private fun onNewFeatureClicked() {
        val safeActivity = activity ?: return
        SharedPreference.setSavedParentFeatureVersion(safeActivity, Constant.currentParentVersion)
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

    /** Show when nothing else is on screen; step aside (not counted as closed) if another popup comes up. */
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

        // app tour (ParentDashboard.showTourIfNeeded): TourDialog shown with this tag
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
        val intent = when (data.id) {

            Constant.M_COMMUNICATION -> Intent(requireActivity(), CommunicationParent::class.java)
            Constant.M_HOMEWORK -> Intent(requireActivity(), HomeWork::class.java)
            Constant.M_NOTICEBOARD -> Intent(requireActivity(), NoticeBoard::class.java)
            Constant.M_PARENT_CLASS_EVENTS -> Intent(requireActivity(), Event::class.java)
            Constant.M_ATTENDANCE_REPORT -> Intent(requireActivity(), Attendance::class.java)
            Constant.M_FEE_DETAILS -> Intent(requireActivity(), FeeDetails::class.java)
            Constant.M_ATTACHMENTS -> Intent(requireActivity(), Attachment::class.java)
            Constant.M_INTERACTION_WITH_STAFF -> Intent(
                requireActivity(),
                InteractionWithStaff::class.java
            )

            Constant.M_ASSIGNMENT -> Intent(requireActivity(), Assignment::class.java)
            Constant.M_QUIZ_EXAM -> Intent(requireActivity(), Quiz::class.java)
            Constant.M_LSRW -> Intent(requireActivity(), LSRW::class.java)
            Constant.M_CLASS_TIME_TABLE -> Intent(requireActivity(), TimeTable::class.java)
            Constant.M_CERTIFICATE_REQUEST -> Intent(
                requireActivity(),
                CertificateRequest::class.java
            )

            Constant.M_COUPON_PACKET -> Intent(
                requireActivity(),
                CouponDashboardActivity::class.java
            )

            Constant.M_EXAM -> Intent(
                requireActivity(),
                ExamMark::class.java
            )

            Constant.M_PTM -> Intent(
                requireActivity(),
                PTM::class.java
            )

            Constant.M_ONLINE_TEXT_BOOK -> Intent(
                requireActivity(),
                Ebooks::class.java
            )

            Constant.M_HOSTEL -> Intent(
                requireActivity(),
                ParentHostelDashboard::class.java
            )

            Constant.M_LIVE_BUS_TRACKING -> Intent(
                requireActivity(),
                BusList::class.java
            )

            Constant.M_CLASSTEST -> Intent(
                requireActivity(),
                ClassTest::class.java
            )


            Constant.M_RAISECONCERN -> Intent(
                requireActivity(),
                RaiseConcernActivity::class.java
            )

            Constant.M_LIBRARY -> Intent(
                requireActivity(),
                StudentLibrary::class.java
            )




            else -> null
        }
        // menu id goes with the Intent -> the menu screen loads its own ads (MenuAds.kt)
        intent?.let { requireActivity().startActivity(MenuAds.putMenuId(it, data.id)) }
    }

    private companion object {
        const val BUS_DELAY = 200L
        const val BUS_DURATION = 1500L
    }
}