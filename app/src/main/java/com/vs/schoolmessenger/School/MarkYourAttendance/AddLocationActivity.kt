package com.vs.schoolmessenger.School.MarkYourAttendance

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationServices
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Repository.StatusMessageModel
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.LocationHistoryData
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.LocationHistoryResponse
import com.vs.schoolmessenger.School.MarkYourAttendance.Interface.LocationLatLongListener
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LocationHelper
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.AddLocationActivityBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

/** Saves the place where the phone is now as a punch location, and shows the saved ones. */
class AddLocationActivity : BaseActivity<AddLocationActivityBinding>(), LocationLatLongListener {

    private var appViewModel: App? = null
    private var accessToken = ""
    private var latitude: Double? = null
    private var longitude: Double? = null
    private var hasAskedPermission = false
    private var doneMessage: String? = null

    override fun getViewBinding() = AddLocationActivityBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }
        binding.toolbarLayout.lblParentToolBar.setText(R.string.add_location)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name
        binding.toolbarLayout.lblSchoolName.typeface = ResourcesCompat.getFont(this, R.font.app_font_semibold)

        binding.edtDistance.doAfterTextChanged { showDistance(it.toString().trim()) }
        binding.edtDistance.setText(DISTANCES.first())
        binding.imgDistances.setOnClickListener { chooseDistance() }
        binding.map.setOnClickListener { openInGoogleMaps() }
        binding.lnrAddress.setOnClickListener { openInGoogleMaps() }
        binding.btnAddLocation.setOnClickListener { addLocation() }
        binding.btnViewLocations.setOnClickListener { loadLocations(done = null) }

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel?.init()
        appViewModel?.isAddLocation?.observe(this) { onAdded(it) }
        appViewModel?.isLocationHistory?.observe(this) { onLocationsLoaded(it) }
        appViewModel?.isUpdateLocation?.observe(this) { onChanged(it) }
        appViewModel?.isRemoveLocation?.observe(this) { onChanged(it) }
    }

    /** Also runs after the permission question, because the screen is resumed then. */
    override fun onResume() {
        super.onResume()
        if (latitude == null) findLocation()
    }

    @SuppressLint("MissingPermission") // checked in the first lines
    private fun findLocation() {
        val permission = Manifest.permission.ACCESS_FINE_LOCATION
        if (ActivityCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            if (!hasAskedPermission) ActivityCompat.requestPermissions(this, arrayOf(permission), LOCATION_REQUEST)
            hasAskedPermission = true
            binding.lblAddress.setText(R.string.Location_unavailable)
            return
        }
        binding.lblAddress.setText(if (Constant.isGPSEnabled(this)) R.string.sc_pa_finding else R.string.Location_unavailable)
        LocationServices.getFusedLocationProviderClient(this).lastLocation.addOnSuccessListener(this) { last ->
            if (last != null) onLocationReturn(last.latitude, last.longitude, Constant.current)
            else LocationHelper(this, this, Constant.current).getFreshLocation()
        }
    }

    override fun onLocationReturn(latitude: Double, longitude: Double, type: String?) {
        this.latitude = latitude
        this.longitude = longitude
        binding.lblLatLong.text = LocationSheets.latLong(this, latitude.toString(), longitude.toString())
        binding.lblLatLong.isVisible = true
        lifecycleScope.launch {
            val address = withContext(Dispatchers.IO) { addressOf(latitude, longitude) }
            binding.lblAddress.text = address ?: getString(R.string.address_not_found)
        }
    }

    @Suppress("DEPRECATION") // its replacement only exists from Android 13
    private fun addressOf(latitude: Double, longitude: Double): String? = try {
        Geocoder(this, Locale.getDefault()).getFromLocation(latitude, longitude, 1)?.firstOrNull()?.getAddressLine(0)
    } catch (_: IOException) {
        null // no network, or no address service on this phone
    }

    private fun openInGoogleMaps() {
        val place = "${latitude ?: return},${longitude ?: return}"
        val name = Uri.encode(binding.lblAddress.text.toString())
        val map = Intent(Intent.ACTION_VIEW, Uri.parse("${Constant.geo_}$place?q=$place($name)"))
        try {
            startActivity(map.setPackage(Constant.googleMap))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.Something_went_wrong_Please_try_again, Toast.LENGTH_SHORT).show()
        }
    }

    private fun chooseDistance() {
        val chosen = DISTANCES.indexOf(binding.edtDistance.text.toString().trim())
        ScDropdown.show(binding.lnrDistance, DISTANCES, chosen) {
            binding.edtDistance.setText(DISTANCES[it])
            binding.edtDistance.setSelection(DISTANCES[it].length)
        }
    }

    private fun showDistance(meters: String) {
        binding.map.boundaryLabel =
            if (meters.isEmpty()) getString(R.string.sc_pa_boundary) else getString(R.string.sc_pa_within, meters)
    }

    private fun addLocation() {
        val latitude = latitude
        val longitude = longitude
        val name = binding.edtLocationName.text.toString().trim()
        val meters = binding.edtDistance.text.toString().trim()
        when {
            latitude == null || longitude == null -> showProblem(R.string.Location_Error, getString(R.string.Location_unavailable))
            name.isEmpty() -> showProblem(R.string.alert, getString(R.string.EnterLocation))
            meters.isEmpty() -> showProblem(R.string.alert, getString(R.string.Choose_enter_distance))
            else -> {
                Constant.showLoading(this)
                val request = JsonObject().apply {
                    addProperty(APIKeyNames.location, name)
                    addProperty(APIKeyNames.longitude, longitude.toString())
                    addProperty(APIKeyNames.latitude, latitude.toString())
                    addProperty(APIKeyNames.distance, meters)
                }
                appViewModel?.addLocation(accessToken, request, this)
            }
        }
    }

    private fun onAdded(response: StatusMessageModel?) {
        Constant.hideLoading(this)
        if (response == null) showProblem(R.string.fail, getString(R.string.Something_went_wrong_Please_try_again))
        else showSuccessPopup(response.message, response.status)
    }

    private fun showProblem(title: Int, message: String) =
        Constant.showDataValidationNoDashboardRedirect(getString(title), message, this)

    // ----- Saved locations -----

    /** [done] is the answer to a change, shown on top of the new list. */
    private fun loadLocations(done: String?) {
        doneMessage = done
        Constant.showLoading(this)
        appViewModel?.getLocationHistory(accessToken, this)
    }

    private fun onLocationsLoaded(response: LocationHistoryResponse?) {
        Constant.hideLoading(this)
        if (response == null) {
            showProblem(R.string.fail, getString(R.string.Something_went_wrong_Please_try_again))
            return
        }
        LocationSheets.list(
            this, if (response.status) response.data.orEmpty() else emptyList(), response.message.orEmpty(), doneMessage,
            onEdit = { location -> LocationSheets.edit(this, location) { name, meters -> update(location, name, meters) } },
            onDelete = { location ->
                PtmPopups.confirm(this, getString(R.string.delete), getString(R.string.Are_to_location).trim()) {
                    remove(location)
                }
            }
        )
    }

    private fun update(location: LocationHistoryData, name: String, meters: Int) {
        Constant.showLoading(this)
        val request = JsonObject().apply {
            addProperty(APIKeyNames.id, location.id.toString())
            addProperty(APIKeyNames.location, name)
            addProperty(APIKeyNames.distance, meters)
        }
        appViewModel?.updateLocation(accessToken, request, this)
    }

    private fun remove(location: LocationHistoryData) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty(APIKeyNames.location_id, location.id) }
        appViewModel?.removeLocation(accessToken, request, this)
    }

    private fun onChanged(response: StatusMessageModel?) {
        Constant.hideLoading(this)
        if (response?.status == true) loadLocations(done = response.message)
        else showProblem(R.string.fail, response?.message ?: getString(R.string.Something_went_wrong_Please_try_again))
    }

    private companion object {
        const val LOCATION_REQUEST = 1001

        /** Usual distances in meters; any other one can be typed. */
        val DISTANCES = listOf("10", "15", "20", "25", "30", "35", "40", "45", "50", "55", "60", "75")
    }
}
