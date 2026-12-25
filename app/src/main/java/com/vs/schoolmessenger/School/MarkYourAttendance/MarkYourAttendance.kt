package com.vs.schoolmessenger.School.MarkYourAttendance

import android.Manifest
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Repository.StatusMessageModel
import com.vs.schoolmessenger.School.AttendanceReportFromStaff.PunchHistorySheet
import com.vs.schoolmessenger.School.AttendanceReportFromStaff.PunchOwner
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.PunchHistoryResponse
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.StaffAttendanceReportData
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.StaffAttendanceReportResponse
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.StaffLocationResponse
import com.vs.schoolmessenger.School.MarkYourAttendance.Interface.GPSStatusListener
import com.vs.schoolmessenger.School.MarkYourAttendance.Interface.LocationLatLongListener
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GPSStatusReceiver
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.LocationHelper
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.MarkYourAttendanceBinding

/** Punch attendance: a punch inside the school boundary, and the staff member's own attendance by month. */
class MarkYourAttendance : BaseActivity<MarkYourAttendanceBinding>(), GPSStatusListener, LocationLatLongListener {

    private lateinit var tabs: PunchTabs
    private lateinit var punchPage: PunchPage
    private lateinit var myAttendance: MyAttendancePage
    private lateinit var authenticator: PunchAuthenticator
    private val gpsStatusReceiver = GPSStatusReceiver(this)
    private var appViewModel: App? = null
    private var accessToken = ""
    private var schoolName = ""
    private var canAddLocation = false
    private var hasAskedPermission = false
    private var latitude: Double? = null
    private var longitude: Double? = null
    private var openedDay: StaffAttendanceReportData? = null
    private val latestMonth = LatestRequest<String> { appViewModel?.getStaffAttendanceReport(accessToken, it, this) }

    override fun getViewBinding() = MarkYourAttendanceBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        schoolName = staff?.school_name.orEmpty()
        canAddLocation = staff?.biometric_enable == true
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = schoolName
        binding.toolbarLayout.lblSchoolName.typeface = ResourcesCompat.getFont(this, R.font.app_font_semibold)

        authenticator = PunchAuthenticator(this, ::punch)
        tabs = PunchTabs(binding.lnrTabs, ::showTab)
        punchPage = PunchPage(binding.pagePunch, ::onPunchAction)
        myAttendance = MyAttendancePage(
            binding.pageMyAttendance, Constant.isAcademicYearList.orEmpty(), ::loadMonth, ::loadPunches
        )
        showMonthInTab()
        binding.btnAddLocation.setOnClickListener {
            startActivity(Intent(this, AddLocationActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        }
        showPages(PunchTab.PUNCH)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel?.init()
        appViewModel?.isStaffLocations?.observe(this) { onLocationsLoaded(it) }
        appViewModel?.isPunchAttendance?.observe(this) { onPunched(it) }
        appViewModel?.isStaffAttendanceReport?.observe(this) { onMonthLoaded(it) }
        appViewModel?.isPunchHistory?.observe(this) { onPunchesLoaded(it) }
    }

    override fun onResume() {
        super.onResume()
        ContextCompat.registerReceiver(
            this, gpsStatusReceiver, IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        checkLocation()
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(gpsStatusReceiver)
    }

    private fun showTab(tab: PunchTab) {
        showPages(tab)
        if (tab == PunchTab.PUNCH) checkLocation() else loadMonth()
    }

    private fun showPages(tab: PunchTab) {
        binding.pagePunch.root.isVisible = tab == PunchTab.PUNCH
        binding.pageMyAttendance.root.isVisible = tab == PunchTab.MY_ATTENDANCE
        binding.btnAddLocation.isVisible = tab == PunchTab.PUNCH && canAddLocation
    }

    // ----- Punch -----

    private fun showPunch(state: PunchState, message: String? = null) {
        punchPage.show(state, message)
        tabs.showStatus(PunchTab.PUNCH, getString(state.status), state.look.strong)
    }

    /** The boundary is only a few meters wide, so the exact location is needed. */
    private fun hasPermission() = ContextCompat.checkSelfPermission(
        this, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    /** Also runs after the permission question and after the settings, because the screen is resumed then. */
    private fun checkLocation() {
        if (!hasPermission()) {
            showPunch(PunchState.LOCATION_OFF)
            // only once: a permission that is refused for good would otherwise resume and ask again without end
            if (!hasAskedPermission) askPermission()
        } else if (!Constant.isGPSEnabled(this)) {
            showPunch(PunchState.LOCATION_OFF)
        } else {
            showPunch(PunchState.FINDING)
            LocationHelper(this, this, Constant.current).getFreshLocation()
        }
    }

    private fun askPermission() {
        hasAskedPermission = true
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            LOCATION_REQUEST
        )
    }

    private fun onPunchAction(state: PunchState) {
        when (state) {
            PunchState.INSIDE -> authenticator.start()
            PunchState.LOCATION_OFF -> enableLocation()
            else -> checkLocation()
        }
    }

    private fun enableLocation() {
        val canAsk = ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)
        when {
            hasPermission() -> startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            canAsk -> askPermission()
            else -> startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            )
        }
    }

    override fun onGPSStatusChanged(isGPSEnabled: Boolean) = checkLocation()

    override fun onLocationReturn(latitude: Double, longitude: Double, type: String?) {
        this.latitude = latitude
        this.longitude = longitude
        appViewModel?.getStaffLocations(accessToken, this)
    }

    private fun onLocationsLoaded(response: StaffLocationResponse?) {
        val latitude = latitude
        val longitude = longitude
        when {
            response == null || latitude == null || longitude == null -> showPunch(PunchState.FAILED)
            !response.status -> showPunch(PunchState.NO_BOUNDARY, response.message)
            SchoolBoundary.isInside(response.data.orEmpty(), latitude, longitude) -> showPunch(PunchState.INSIDE)
            else -> showPunch(PunchState.OUTSIDE)
        }
    }

    private fun punch() {
        Constant.showLoading(this)
        val request = JsonObject().apply {
            addProperty(APIKeyNames.staff_or_student, Constant.staff)
            addProperty(APIKeyNames.device_id, Constant.getAndroidSecureId(this@MarkYourAttendance))
            addProperty(APIKeyNames.punch_type, FINGERPRINT_PUNCH)
            addProperty(APIKeyNames.device_model, Constant.getDeviceName())
        }
        appViewModel?.punchAttendance(accessToken, request, this)
    }

    private fun onPunched(response: StatusMessageModel?) {
        Constant.hideLoading(this)
        if (response?.status != true) {
            Constant.showDataValidationNoDashboardRedirect(
                getString(R.string.fail),
                response?.message ?: getString(R.string.Something_went_wrong_Please_try_again), this
            )
            return
        }
        val points = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@MarkYourAttendance))
            addProperty(APIKeyNames.activity, Constant.add_points_mark_punch_attendance)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", points, this)
        Constant.showTopAlertPopup(response.message, this)
    }

    // ----- My attendance -----

    private fun showMonthInTab() =
        tabs.showStatus(PunchTab.MY_ATTENDANCE, myAttendance.title, R.color.sc_primary_strong)

    private fun loadMonth() {
        showMonthInTab()
        myAttendance.clear()
        Constant.showLoading(this)
        latestMonth.ask(myAttendance.request)
    }

    private fun onMonthLoaded(response: StaffAttendanceReportResponse?) {
        if (!latestMonth.isAnswered()) return
        Constant.hideLoading(this)
        myAttendance.show(response)
    }

    private fun loadPunches(day: StaffAttendanceReportData) {
        openedDay = day
        Constant.showLoading(this)
        appViewModel?.getPunchHistory(accessToken, day.date.orEmpty(), day.staff_id.orEmpty(), this)
    }

    private fun onPunchesLoaded(response: PunchHistoryResponse?) {
        val day = openedDay ?: return
        openedDay = null
        Constant.hideLoading(this)
        val owner = PunchOwner(
            schoolName, day.name.orEmpty(), day.role.orEmpty(), Constant.convertDateTimeFormat(day.date.orEmpty())
        )
        PunchHistorySheet.show(this, owner, response)
    }

    private companion object {
        const val LOCATION_REQUEST = 1000

        /** punch_type the API expects from the app. */
        const val FINGERPRINT_PUNCH = 1
    }
}
