package com.vs.schoolmessenger.Parent.BusTracking

import android.Manifest
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.BusTracking.Model.BusList.BusListData
import com.vs.schoolmessenger.Parent.BusTracking.Model.LiveBus.BusStop
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.AppColors
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.LiveBusTrackingBinding
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.IconFactory
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.LocationComponentOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.OnMapReadyCallback
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.lineBlur
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

class LiveBusTracking : BaseActivity<LiveBusTrackingBinding>(), OnMapReadyCallback {

    private lateinit var map: MapLibreMap
    private lateinit var mapView: MapView

    private lateinit var sheet: BusProgressSheet
    private val icons by lazy { BusMapIcons(this) }

    private var isApiCalled = false
    private var isSettingsOpened = false
    private var isAccessToken: String? = null
    private var appViewModel: App? = null

    var isVendor: String? = ""

    private var busData: BusListData? = null

    private var journeyStatus: String? = null

    private var stops = listOf<BusStop>()
    private var isLocationComponentActive = false
    private var currentStopIndex = -1
    private val roadCoords = mutableListOf<Point>()
    private var busMarker: Marker? = null
    private var busIndex = 0
    private val handler = Handler(Looper.getMainLooper())

    private var currentBusLatLng: LatLng? = null
    private var busAnimator: ValueAnimator? = null

    private var isCameraFollowingBus = true
    private var isFirstFit = true

    private val POLL_INTERVAL_MS = 3_000L

    private val locationPollHandler = Handler(Looper.getMainLooper())
    private val locationPollRunnable = object : Runnable {
        override fun run() {
            isGetLatestGeoLocation()
            locationPollHandler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }
    private var isMapReady = false

    private val STOP_RADIUS_METERS = 150.0
    private val LAST_STOP_RADIUS_METERS = 200.0
    private var isTripCompleted = false

    private var isFirstLocationReceived = false

    private var savedInstanceStateRef: Bundle? = null

    // Road-polyline index nearest to each stop, used to floor/anchor progress
    private val stopRoadIndices = mutableListOf<Int>()

    // Driving direction, the map turns to it
    private var lastBearing = 0f
    private val MIN_MOVE_DISTANCE_M = 3.0   // meters — ignore bearing calc if bus barely moved

    override fun onCreate(savedInstanceState: Bundle?) {
        MapLibre.getInstance(this)
        savedInstanceStateRef = savedInstanceState
        super.onCreate(savedInstanceState)
    }

    override fun getViewBinding(): LiveBusTrackingBinding =
        LiveBusTrackingBinding.inflate(layoutInflater)


    override fun setupViews() {
        super.setupViews()

        busData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_BUS, BusListData::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_BUS)
        }

        journeyStatus = intent.getStringExtra(EXTRA_JOURNEY)?.uppercase()
        buildStopsFromBusData()

        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, getString(R.string.live_bus_tracking),
            isParent = Constant.isParentChoose
        )
        isVendor = SharedPreference.getChildDetails(this)?.gps_type
        isAccessToken = busAccessToken()

        mapView = binding.mapView
        appViewModel = ViewModelProvider(this)[App::class.java].apply { init() }

        sheet = BusProgressSheet(binding, stops)
        sheet.show(busData, onRefresh = ::isGetLatestGeoLocation)
        setupMapGestureListeners()
        setupScreen()

        appViewModel?.isgetgeolocation?.observe(this) { response ->
            if (response?.status == true && !response.data.isNullOrEmpty()) {
                val loc = response.data[0]
                val lat = loc.latitude.toDoubleOrNull() ?: return@observe
                val lng = loc.longitude.toDoubleOrNull() ?: return@observe


                if (isMapReady) {
                    val newLatLng = LatLng(lat, lng)
                    syncInitialStopProgress(newLatLng)
                    smoothMoveBusToLocation(newLatLng)
                    checkStopReached(Point.fromLngLat(lng, lat))
                }
            }
        }
    }


    private fun syncInitialStopProgress(busLatLng: LatLng) {
        if (isFirstLocationReceived) return
        isFirstLocationReceived = true

        if (stops.isEmpty()) return

        var closestIndex = 0
        var minDist = Double.MAX_VALUE

        stops.forEachIndexed { index, stop ->
            val dist = busLatLng.distanceTo(LatLng(stop.lat, stop.lng))
            if (dist < minDist) {
                minDist = dist
                closestIndex = index
            }
        }

        val myStopIndex = stops.indexOfFirst { it.isMyStop }

        // Never mark past myStop unless the bus is genuinely within range of it —
        // prevents the "closest point on whole route" heuristic from silently
        // marking the user's stop as already-reached when it's actually far away.
        val cappedClosestIndex = if (myStopIndex != -1 && closestIndex >= myStopIndex) {
            val distToMyStop = busLatLng.distanceTo(LatLng(stops[myStopIndex].lat, stops[myStopIndex].lng))
            if (distToMyStop <= LAST_STOP_RADIUS_METERS) closestIndex
            else (myStopIndex - 1).coerceAtLeast(0)
        } else closestIndex

        val alreadyCompletedIndex = (cappedClosestIndex - 1).coerceAtLeast(-1)

        if (alreadyCompletedIndex >= 0) {
            currentStopIndex = alreadyCompletedIndex
            sheet.showProgress(currentStopIndex)

            // Snap polyline floor too, so the route line isn't stuck at 0
            // until roadCoords + the first poll settle.
            if (currentStopIndex in stopRoadIndices.indices) {
                busIndex = busIndex.coerceAtLeast(stopRoadIndices[currentStopIndex])
            }
        }
    }

    private fun parseCoordinate(raw: String?): Double? {
        if (raw.isNullOrBlank() || raw.trim() == "--") return null
        val numericPart = Regex("[-+]?[0-9]*\\.?[0-9]+").find(raw)?.value ?: return null
        val value = numericPart.toDoubleOrNull() ?: return null
        return if (raw.contains("S", ignoreCase = true) || raw.contains("W", ignoreCase = true)) -value else value
    }
    private fun buildStopsFromBusData() {
        val points = busData?.stopping_points
        if (points.isNullOrEmpty()) return
        val matchedPoint = points.firstOrNull { it.journey_type.equals(journeyStatus, ignoreCase = true) }
            ?: points.first()
        val journeyStops = matchedPoint.stops.orEmpty()

        stops = journeyStops.mapIndexed { idx, s ->
            BusStop(
                id = s.stop_id.orEmpty(),
                name = s.stop_name.orEmpty(),
                time = s.stop_time.orEmpty(),
                lat = parseCoordinate(s.latitude) ?: 0.0,
                lng = parseCoordinate(s.longitude) ?: 0.0,
                isFirst = idx == 0,
                isLast = idx == journeyStops.lastIndex,
                isMyStop = s.is_my_stop
            )
        }

    }


    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val granted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (granted) {
                proceedAfterPermission()
                if (isMapReady && !isLocationComponentActive) enableUserLocationDisplay()
            } else {
                if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION))
                    showPermissionSettingsDialog()
                else
                    showRetryPermissionDialog()
            }
        }


    private fun isGetLatestGeoLocation() {
        appViewModel?.isgetgeolocation(
            isAccessToken.orEmpty(),
            Constant.getAndroidSecureId(this),
            busData?.vehicle_reg_no.toString(),
            busData?.route_id.toString(),
            this
        )
    }

    private fun startLocationPolling() {
        locationPollHandler.removeCallbacks(locationPollRunnable)
        locationPollHandler.post(locationPollRunnable)
    }

    private fun stopLocationPolling() = locationPollHandler.removeCallbacks(locationPollRunnable)


    private fun setupMapGestureListeners() {
        binding.fabRecenter.setOnClickListener {
            isCameraFollowingBus = true
            isFirstFit = false
            binding.fabRecenter.visibility = View.GONE
            currentBusLatLng?.let { latLng ->
                map.animateCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder()
                            .target(latLng)
                            .zoom(15.0)
                            .tilt(30.0)
                            .build()
                    ), 800
                )
            }
        }
    }


    private fun setupScreen() {
        if (isVendor == "dhundhoo") {
            binding.WVLiveBus.visibility = View.VISIBLE
            binding.mapCoordinatorLayout.visibility = View.GONE
            binding.fabRecenter.visibility = View.GONE
            observeLiveBusResponse()
            checkAndRequestLocation()
        } else {
            binding.WVLiveBus.visibility = View.GONE
            binding.mapCoordinatorLayout.visibility = View.VISIBLE
            mapView.onCreate(savedInstanceStateRef)
            mapView.getMapAsync(this)
        }
    }

    private fun checkAndRequestLocation() {
        if (!hasLocationPermission()) requestLocationPermission()
        else proceedAfterPermission()
    }

    private fun hasLocationPermission() =
        ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    this, Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

    private fun requestLocationPermission() {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }
    private fun proceedAfterPermission() {
        if (!isLocationEnabled()) {
            showGpsEnableDialog(); return
        }
        if (!isApiCalled) {
            isApiCalled = true; isLiveBus()
        }
        if (isMapReady && !isLocationComponentActive) enableUserLocationDisplay()
    }

    private fun isLocationEnabled(): Boolean {
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    private fun showGpsEnableDialog() = askForLocation(
        R.string.enable_location, R.string.location_services_must_be_enabled_to_track_the_bus, R.string.enable
    ) {
        isSettingsOpened = true
        startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }

    private fun showRetryPermissionDialog() = askForLocation(
        R.string.permission_required, R.string.location_permission_is_required_for_live_bus_tracking, R.string.retry,
        ::requestLocationPermission
    )

    private fun showPermissionSettingsDialog() = askForLocation(
        R.string.permission_required, R.string.location_permission_is_permanently_denied_allow_it_in_settings,
        R.string.open_settings
    ) {
        isSettingsOpened = true
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.fromParts("package", packageName, null))
        )
    }

    private fun askForLocation(
        @StringRes title: Int, @StringRes text: Int, @StringRes button: Int, onButton: () -> Unit
    ) = HomeworkPopups.show(this) { popup, dialog ->
        dialog.setCancelable(false)
        EventPopups.showSign(popup, R.drawable.ic_sc_map_pin_fill)
        popup.lblPopupTitle.setText(title)
        popup.lblPopupText.setText(text)
        popup.btnPopupCancel.isVisible = false
        popup.btnPopupYes.setText(button)
        popup.btnPopupYes.setOnClickListener {
            dialog.dismiss()
            onButton()
        }
    }


    private fun observeLiveBusResponse() {
        appViewModel?.isGetLiveBusData?.observe(this) { response ->
            Constant.hideLoading(this)
            if (response?.status == true && !response.data.isNullOrEmpty()) {
                binding.lytEmpty.root.isVisible = false
                binding.WVLiveBus.visibility = View.VISIBLE
                response.data[0].thing_id?.let { binding.toolbarLayout.lblSchoolName.showOrHide(it) }
                setupWebView(response.data[0].tracking_url ?: "")
            } else if (response == null) {
                showError(getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::isLiveBus)
            } else {
                showError(response.message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_found))
            }
        }
    }

    private fun setupWebView(trackingUrl: String) {

        binding.WVLiveBus.apply {

            settings.apply {
                databaseEnabled=true
                javaScriptEnabled = true
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                setGeolocationEnabled(true)
                mediaPlaybackRequiresUserGesture = false
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = true
                cacheMode = android.webkit.WebSettings.LOAD_DEFAULT

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                }

                userAgentString =
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                            "AppleWebKit/537.36 (KHTML, like Gecko) " +
                            "Chrome/124.0.0.0 Safari/537.36"
            }

            setLayerType(View.LAYER_TYPE_HARDWARE, null)
        }

        binding.WVLiveBus.webChromeClient = object : WebChromeClient() {

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                callback?.invoke(origin, true, false)
            }

            override fun onConsoleMessage(
                consoleMessage: android.webkit.ConsoleMessage?
            ): Boolean {
                return true
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message?
            ): Boolean {
                val newWebView = WebView(this@LiveBusTracking).apply {
                    settings.javaScriptEnabled = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        settings.mixedContentMode =
                            android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }
                }
                newWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        request?.url?.toString()?.let { newUrl ->
                            binding.WVLiveBus.loadUrl(newUrl)
                        }
                        return true
                    }
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport
                transport?.webView = newWebView
                resultMsg?.sendToTarget()
                return true
            }
        }

        binding.WVLiveBus.webViewClient = object : WebViewClient() {

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): android.webkit.WebResourceResponse? {
                val url = request?.url?.toString() ?: return null

                if (url.startsWith("http://mt0.google.com") ||
                    url.startsWith("http://mt1.google.com") ||
                    url.startsWith("http://mt2.google.com") ||
                    url.startsWith("http://mt3.google.com") ||
                    url.startsWith("http://maps.googleapis.com") ||
                    url.startsWith("http://")
                ) {
                    val httpsUrl = url.replace("http://", "https://")

                    return try {
                        val connection =
                            java.net.URL(httpsUrl).openConnection() as java.net.HttpURLConnection
                        connection.apply {
                            requestMethod = "GET"
                            setRequestProperty(
                                "User-Agent",
                                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                                        "AppleWebKit/537.36 (KHTML, like Gecko) " +
                                        "Chrome/124.0.0.0 Safari/537.36"
                            )
                            request.requestHeaders?.forEach { (key, value) ->
                                setRequestProperty(key, value)
                            }
                            connectTimeout = 10_000
                            readTimeout = 10_000
                        }

                        val responseCode = connection.responseCode
                        val mimeType = connection.contentType
                            ?.split(";")?.firstOrNull()?.trim()
                            ?: "image/png"
                        val encoding = connection.contentEncoding ?: "utf-8"

                        if (responseCode == java.net.HttpURLConnection.HTTP_OK) {
                            android.webkit.WebResourceResponse(
                                mimeType,
                                encoding,
                                connection.inputStream
                            )
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        null
                    }
                }

                return null
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false

                return when {
                    url.startsWith("intent://") -> {
                        try {
                            val intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                            if (intent.resolveActivity(packageManager) != null) {
                                startActivity(intent)
                            }
                        } catch (e: Exception) {
                        }
                        true
                    }
                    url.contains("dhundhoo.com") -> {
                        view?.loadUrl(url)
                        true
                    }
                    url.startsWith("geo:") ||
                            url.contains("maps.google.com") ||
                            url.contains("maps.app.goo.gl") -> {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        true
                    }
                    url.startsWith("http") || url.startsWith("https") -> {
                        view?.loadUrl(url)
                        true
                    }
                    else -> false
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                Constant.showLoading(this@LiveBusTracking)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                Constant.hideLoading(this@LiveBusTracking)

                view?.postDelayed({
                    view.evaluateJavascript(
                        """
        (function() {
            try {
                var allClickable = document.querySelectorAll('button, a, [role="button"], [onclick], input[type="button"]');
                allClickable.forEach(function(el, i) {
                    console.log('ELEMENT[' + i + '] tag=' + el.tagName 
                        + ' text="' + (el.innerText || el.textContent || '').trim() + '"'
                        + ' href="' + (el.href || '') + '"'
                        + ' onclick="' + (el.getAttribute('onclick') || '') + '"'
                        + ' class="' + (el.className || '') + '"'
                        + ' id="' + (el.id || '') + '"'
                        + ' outerHTML=' + el.outerHTML.substring(0, 200)
                    );
                });

                console.log('PAGE_URL=' + window.location.href);
                console.log('PAGE_TITLE=' + document.title);

                var originalOpen = window.open;
                window.open = function(url, target, features) {
                    console.log('window.open INTERCEPTED url=' + url 
                        + ' target=' + target);
                    if (url) window.location.href = url;
                    return null;
                };

                var originalAssign = window.location.assign.bind(window.location);
                var originalReplace = window.location.replace.bind(window.location);
                
                Object.defineProperty(window, 'location', {
                    get: function() { return window._location || location; }
                });

                var observer = new MutationObserver(function(mutations) {
                    mutations.forEach(function(m) {
                        m.addedNodes.forEach(function(node) {
                            if (node.nodeType === 1) {
                                var text = (node.innerText || node.textContent || '').toLowerCase();
                                if (text.includes('track') || text.includes('browser')) {
                                    console.log('DYNAMIC_BUTTON_FOUND: ' + node.outerHTML);
                                }
                            }
                        });
                    });
                });
                observer.observe(document.body, { childList: true, subtree: true });
                console.log('MutationObserver watching for dynamic buttons');

            } catch(e) {
                console.log('inject error: ' + e);
            }
        })();
        """.trimIndent(), null
                    )
                }, 1000)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    Constant.hideLoading(this@LiveBusTracking)
                    showError(getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::isLiveBus)
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: android.webkit.WebResourceResponse?
            ) {
            }
        }

        binding.WVLiveBus.loadUrl(trackingUrl)
    }


    private fun showError(message: String, onTryAgain: (() -> Unit)? = null) {
        binding.WVLiveBus.visibility = View.GONE
        binding.lytEmpty.showSign(message, icon = R.drawable.ic_sc_bus_duo, onTryAgain = onTryAgain)
    }

    private fun isLiveBus() {
        Constant.showLoading(this)
        appViewModel?.isLiveBus(isAccessToken.orEmpty(), journeyStatus.toString(), this)
    }

    override fun onMapReady(mapLibreMap: MapLibreMap) {
        map = mapLibreMap
        map.uiSettings.isLogoEnabled = false
        map.uiSettings.isAttributionEnabled = false
        map.uiSettings.isCompassEnabled = true


        map.addOnCameraMoveStartedListener { reason ->
            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                isCameraFollowingBus = false
                binding.fabRecenter.visibility = View.VISIBLE
            }
        }

        map.setStyle(
            Style.Builder().fromUri("https://tiles.openfreemap.org/styles/bright"),
            Style.OnStyleLoaded { style ->
                isMapReady = true
                addStopPins()
                setupRouteLayers()
                fitToStops()
                isFirstFit = true
                startLocationPolling()
                enableUserLocationDisplay()
            }
        )
    }

    private fun addStopPins() {
        if (stops.isEmpty()) return

        stops.forEach { stop ->
            val icon = IconFactory.getInstance(this)
                .fromBitmap(icons.stop(stop.name, stop.isMyStop))

            map.addMarker(
                MarkerOptions()
                    .position(LatLng(stop.lat, stop.lng))
                    .title(stop.name)
                    .snippet("Time : ${stop.time}")
                    .icon(icon)
            )
        }

        map.setOnMarkerClickListener { marker ->
            marker.showInfoWindow(map, mapView)
            true
        }
    }


    @SuppressLint("MissingPermission")
    private fun enableUserLocationDisplay() {
        val style = map.style ?: return

        if (!hasLocationPermission()) {
            return
        }

        if (isLocationComponentActive) {
            return
        }

        try {
            val options = LocationComponentOptions.builder(this)
                .accuracyAlpha(0.15f)
                .accuracyColor(AppColors.get(R.color.notification_accent))
                .foregroundTintColor(AppColors.get(R.color.notification_accent))
                .backgroundTintColor(Color.WHITE)
                .bearingTintColor(AppColors.get(R.color.color_1565c0))
                .elevation(5f)
                .pulseEnabled(true)
                .pulseColor(AppColors.get(R.color.notification_accent))
                .build()

            val activationOptions = LocationComponentActivationOptions
                .builder(this, style)
                .locationComponentOptions(options)
                .useDefaultLocationEngine(true)
                .build()

            map.locationComponent.apply {
                activateLocationComponent(activationOptions)
                isLocationComponentEnabled = true
                cameraMode = CameraMode.NONE
                renderMode = RenderMode.NORMAL
            }

            isLocationComponentActive = true

        } catch (e: Exception) {
            isLocationComponentActive = false
        }
    }


    private fun fitToStops() {
        if (stops.isEmpty()) return
        val builder = LatLngBounds.Builder()
        stops.forEach { builder.include(LatLng(it.lat, it.lng)) }

        if (stops.size == 1) {
            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(LatLng(stops[0].lat, stops[0].lng))
                        .zoom(15.0)
                        .build()
                ), 1800
            )
        } else {
            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(builder.build(), 250), 1800
            )
        }

        map.setMinZoomPreference(10.0)
        map.setMaxZoomPreference(20.0)
    }

    /** The pins and the bus stay readable on top of the route line. */
    private fun Style.addBelowPins(layer: LineLayer) =
        if (getLayer(PINS_LAYER) != null) addLayerBelow(layer, PINS_LAYER) else addLayer(layer)

    private fun setupRouteLayers() {
        val style = map.style ?: return

        style.addSource(GeoJsonSource("shadow-src"))
        style.addBelowPins(
            LineLayer("shadow-layer", "shadow-src").withProperties(
                lineColor(AppColors.get(R.color.black)),
                lineWidth(10f),
                lineOpacity(0.15f),
                lineBlur(4f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )

        style.addSource(GeoJsonSource("completed-src"))
        style.addBelowPins(
            LineLayer("completed-layer", "completed-src").withProperties(
                lineColor(AppColors.get(R.color.sc_radio_ring)),
                lineWidth(6f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )

        style.addSource(GeoJsonSource("remaining-src"))
        style.addBelowPins(
            LineLayer("remaining-layer", "remaining-src").withProperties(
                lineColor(AppColors.get(R.color.sc_primary_strong)),
                lineWidth(6f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )

        fetchRoute()
    }

    private fun computeStopRoadIndices() {
        stopRoadIndices.clear()
        if (roadCoords.isEmpty() || stops.isEmpty()) return

        stops.forEach { stop ->
            val stopPoint = LatLng(stop.lat, stop.lng)
            var minDist = Double.MAX_VALUE
            var closest = 0
            roadCoords.forEachIndexed { idx, point ->
                val d = LatLng(point.latitude(), point.longitude()).distanceTo(stopPoint)
                if (d < minDist) { minDist = d; closest = idx }
            }
            stopRoadIndices.add(closest)
        }
    }

    private fun fetchRoute() {
        if (stops.size < 2) {
            return
        }
        val path = stops.joinToString(";") { "${it.lng},${it.lat}" }
        val url = "${busData?.map_url_schoolchimes}$path?overview=full&geometries=geojson"

        thread {
            try {
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "Mozilla/5.0")
                connection.connectTimeout = 15_000
                connection.readTimeout = 15_000

                val responseCode = connection.responseCode
                val stream = if (responseCode == HttpURLConnection.HTTP_OK)
                    connection.inputStream
                else
                    connection.errorStream
                val response = stream.bufferedReader().use { it.readText() }

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    return@thread
                }

                val json = JSONObject(response)
                val code = json.optString("code", "")
                if (code != "Ok") {
                    return@thread
                }

                val routesArray = json.optJSONArray("routes")
                if (routesArray == null || routesArray.length() == 0) {
                    return@thread
                }

                val coords = routesArray
                    .getJSONObject(0)
                    .getJSONObject("geometry")
                    .getJSONArray("coordinates")

                val fetchedCoords = ArrayList<Point>(coords.length())
                for (i in 0 until coords.length()) {
                    val c = coords.getJSONArray(i)
                    fetchedCoords.add(Point.fromLngLat(c.getDouble(0), c.getDouble(1)))
                }

                runOnUiThread {

                    roadCoords.clear()
                    roadCoords.addAll(fetchedCoords)

                    computeStopRoadIndices()

                    map.style?.getSourceAs<GeoJsonSource>("shadow-src")
                        ?.setGeoJson(LineString.fromLngLats(roadCoords))
                    map.style?.getSourceAs<GeoJsonSource>("remaining-src")
                        ?.setGeoJson(LineString.fromLngLats(roadCoords))

                    // If stops were already confirmed reached before the route
                    // finished loading, sync the polyline split now.
                    updatePolylineSplit()
                }

            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, R.string.Something_went_wrong_Please_try_again, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }


    private fun smoothMoveBusToLocation(target: LatLng) {
        val from = currentBusLatLng ?: target
        currentBusLatLng = target

        updateBusIndexForLocation(target)

        // Compute heading once per location update, not per animation frame
        val movedDistance = from.distanceTo(target)
        val bearing = if (movedDistance >= MIN_MOVE_DISTANCE_M) {
            bearingBetween(from, target).toFloat()
        } else {
            lastBearing
        }

        lastBearing = bearing

        busAnimator?.cancel()
        busAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 900
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                val lat = from.latitude + (target.latitude - from.latitude) * f
                val lng = from.longitude + (target.longitude - from.longitude) * f
                val interpolated = LatLng(lat, lng)

                if (busMarker == null) {
                    busMarker = map.addMarker(
                        MarkerOptions()
                            .position(interpolated)
                            .title(LibUtils.clean(busData?.vehicle_no) ?: getString(R.string.bus))
                            .snippet("${getString(R.string.Route)}: ${busData?.route_name ?: "—"}")
                            .icon(IconFactory.getInstance(this@LiveBusTracking).fromBitmap(icons.bus()))
                    )
                } else {
                    busMarker!!.position = interpolated
                }

                if (isCameraFollowingBus) {
                    map.moveCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder()
                                .target(interpolated)
                                .zoom(15.5)
                                .tilt(30.0)
                                .bearing(bearing.toDouble())
                                .build()
                        )
                    )
                }
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    updatePolylineSplit()
                }
            })
        }
        busAnimator!!.start()
    }

    private fun updateBusIndexForLocation(busLatLng: LatLng) {
        if (roadCoords.isEmpty()) return
        var minDist = Double.MAX_VALUE
        var closest = 0
        roadCoords.forEachIndexed { idx, point ->
            val d = LatLng(point.latitude(), point.longitude()).distanceTo(busLatLng)
            if (d < minDist) {
                minDist = d; closest = idx
            }
        }

        // Never let raw GPS jitter regress the progress behind the last
        // confirmed stop — floors busIndex at the last reached stop's road index.
        val floorIndex = if (currentStopIndex in stopRoadIndices.indices) {
            stopRoadIndices[currentStopIndex]
        } else 0

        busIndex = closest.coerceAtLeast(floorIndex)
    }

    private fun updatePolylineSplit() {
        if (roadCoords.isEmpty()) return
        val snapshot = roadCoords.toList()
        val safeIndex = busIndex.coerceIn(0, snapshot.size - 1)
        val completed = snapshot.subList(0, safeIndex + 1)
        val remaining = snapshot.subList(safeIndex, snapshot.size)
        map.style?.getSourceAs<GeoJsonSource>("completed-src")
            ?.setGeoJson(LineString.fromLngLats(completed))
        map.style?.getSourceAs<GeoJsonSource>("remaining-src")
            ?.setGeoJson(LineString.fromLngLats(remaining))
    }


    private fun checkStopReached(busPoint: Point) {
        if (isTripCompleted) return
        if (stops.isEmpty()) return

        val busLatLng = LatLng(busPoint.latitude(), busPoint.longitude())
        val nextIndex = currentStopIndex + 1

        if (nextIndex >= stops.size) return

        val nextStop = stops[nextIndex]
        val nextStopLatLng = LatLng(nextStop.lat, nextStop.lng)
        val isLastStop = nextIndex == stops.lastIndex
        val radius = if (isLastStop || nextStop.isMyStop) LAST_STOP_RADIUS_METERS else STOP_RADIUS_METERS

        val distance = busLatLng.distanceTo(nextStopLatLng)

        if (distance <= radius) {
            currentStopIndex = nextIndex
            sheet.showProgress(currentStopIndex)

            // Snap the route line to this stop right away, instead of waiting
            // for the next animation frame / next poll to catch up.
            if (currentStopIndex in stopRoadIndices.indices) {
                busIndex = busIndex.coerceAtLeast(stopRoadIndices[currentStopIndex])
            }
            updatePolylineSplit()

            if (currentStopIndex == 1) {
                sheet.open()
            }

            // Unified completion check for BOTH PICKING and DROPPING
            if (nextStop.isMyStop || isLastStop) {
                isTripCompleted = true
                showTripCompletedDialog()
            }
        }
    }

    private fun showTripCompletedDialog() {
        if (isFinishing || isDestroyed) return
        stopLocationPolling()

        binding.mapCoordinatorLayout.visibility = View.GONE
        val message = if (journeyStatus == BusJourney.DROP) {
            getString(R.string.successfully_completed_thank_you_for_traveling_with_us_this_trip_has_been_completed_and_no_further_tracking_updates_are_available)
        } else {
            "${getString(R.string.Successfully_completed)} ${stops.size} ${getString(R.string.stops)}\n${getString(R.string.Thank_you_for_traveling_with_us)}"
        }
        HomeworkPopups.success(this, message, decorate = { popup ->
            EventPopups.showSign(popup, R.drawable.ic_sc_bus_duo)
            popup.lblPopupTitle.setText(R.string.bus_trip_completed)
        }, onOk = ::finish)
    }

    private fun bearingBetween(from: LatLng, to: LatLng): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val dLng = Math.toRadians(to.longitude - from.longitude)
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }


    override fun onStart() {
        super.onStart()
        if (isVendor != "dhundhoo") mapView.onStart()
    }

    override fun onResume() {
        super.onResume()
        if (isVendor == "dhundhoo") {
            binding.WVLiveBus.onResume()
            binding.WVLiveBus.resumeTimers()
            if (isSettingsOpened) {
                isSettingsOpened = false; checkAndRequestLocation()
            }
        } else {
            mapView.onResume()
            if (isMapReady && !isTripCompleted) startLocationPolling()
        }
    }

    override fun onPause() {
        if (isVendor == "dhundhoo") {
            binding.WVLiveBus.onPause()
            binding.WVLiveBus.pauseTimers()
        } else {
            mapView.onPause()
        }
        stopLocationPolling()
        busAnimator?.cancel()
        super.onPause()
    }

    override fun onStop() {
        if (isVendor != "dhundhoo") mapView.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        stopLocationPolling()
        sheet.stopPulse()
        busAnimator?.cancel()
        if (isVendor == "dhundhoo") {
            binding.WVLiveBus.apply {
                clearHistory()
                clearCache(true)
                loadUrl("about:blank")
                removeAllViews()
                destroy()
            }
        } else {
            mapView.onDestroy()
        }
        super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (isVendor != "dhundhoo") mapView.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (isVendor != "dhundhoo") mapView.onSaveInstanceState(outState)
    }

    companion object {
        const val EXTRA_BUS = "bus_data"
        const val EXTRA_JOURNEY = "status" // journey_type of the API
        private const val PINS_LAYER = "org.maplibre.annotations.points" // the marker layer of the map library
    }
}