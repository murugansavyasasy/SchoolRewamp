package com.vs.schoolmessenger.Auth.Splash

import android.view.animation.PathInterpolator
import android.animation.ValueAnimator
import android.animation.TimeInterpolator
import android.animation.PropertyValuesHolder
import android.animation.Keyframe
import androidx.core.view.WindowCompat
import android.Manifest
import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.app.TaskStackBuilder
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.airbnb.lottie.LottieAnimationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.Country.CountryScreen
import com.vs.schoolmessenger.Auth.Introduction.Introduction
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.Login
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.MobileNumber
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.UserDetails
import com.vs.schoolmessenger.Auth.OTP.OTP
import com.vs.schoolmessenger.BuildConfig
import com.vs.schoolmessenger.Dashboard.Combination.PrioritySelection
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.Dashboard.Settings.RateUs.Model.RateUsListener
import com.vs.schoolmessenger.Dashboard.Settings.RateUs.RateUsDialog
import com.vs.schoolmessenger.Parent.Assignment.Assignment
import com.vs.schoolmessenger.Parent.Attachment.Attachment
import com.vs.schoolmessenger.Parent.BusTracking.BusList
import com.vs.schoolmessenger.Parent.BusTracking.LiveBusTracking
import com.vs.schoolmessenger.Parent.ClassTestMark.Activity.ClassTest
import com.vs.schoolmessenger.Parent.Communication.CommunicationParent
import com.vs.schoolmessenger.Parent.EventsHolidays.EventActivty.Event
import com.vs.schoolmessenger.Parent.FeeDetails.FeeDetails
import com.vs.schoolmessenger.Parent.Homework.HomeWork
import com.vs.schoolmessenger.Parent.InteractionWithStaff.InteractionWithStaff
import com.vs.schoolmessenger.Parent.LSRW.LSRW
import com.vs.schoolmessenger.Parent.Noticeboard.NoticeBoard
import com.vs.schoolmessenger.Parent.PTM.PTM
import com.vs.schoolmessenger.Parent.QuizExam.Quiz
import com.vs.schoolmessenger.Parent.RaiseConcern.RaiseConcernActivity
import com.vs.schoolmessenger.Parent.RequestLeave.LeaveRequest
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Repository.Auth
import com.vs.schoolmessenger.School.Assignment.AssignmentReport
import com.vs.schoolmessenger.School.InteractionWithStudent.InteractionWithStudent
import com.vs.schoolmessenger.School.LeaveRequests.LeaveRequests
import com.vs.schoolmessenger.School.MessageFromManagement.MessageFromManagement
import com.vs.schoolmessenger.School.SchoolRaiseConcern.SchoolRaiseConcernActivity
import com.vs.schoolmessenger.Utils.AppSignatureHelper
import com.vs.schoolmessenger.Utils.ChangeLanguage
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.fingerPrintAunthenticateListener
import com.vs.schoolmessenger.databinding.ActivitySplashBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


class Splash : BaseActivity<ActivitySplashBinding>(), View.OnClickListener,
    fingerPrintAunthenticateListener {

    override fun attachBaseContext(newBase: Context) {
        val savedLanguage = ChangeLanguage.getPersistedLanguage(newBase)
        val context = ChangeLanguage.setLocale(newBase, savedLanguage)
        super.attachBaseContext(context)
    }

    private var isPermissionDialogShown = false

    private var isUpdateDialogShown = false

    // Redesign splash timeline (started in setupViews, cancelled in onDestroy)
    private var splashAnimators: List<Animator> = emptyList()

    private lateinit var appUpdateManager: AppUpdateManager
    private lateinit var notificationPermissionLauncher: ActivityResultLauncher<String>

    private val updateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) {
            Snackbar.make(
                findViewById(android.R.id.content),
                resources.getString(R.string.Update_failed),
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    var isVersionData: List<VersionData>? = null
    override fun getViewBinding(): ActivitySplashBinding {
        return ActivitySplashBinding.inflate(layoutInflater)
    }

    private var authViewModel: Auth? = null
    private var appViewModel: App? = null
    private lateinit var connectivityManager: ConnectivityManager
    private lateinit var networkCallback: ConnectivityManager.NetworkCallback
    var userDetails: UserDetails? = null


    var noInternetalertDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {

        // 🚀 Android 12+ instant splash
        installSplashScreen()
        //changes by santhosh

        super.onCreate(savedInstanceState)
    }

    override fun setupViews() {
        super.setupViews()
        isToolBarNoticeCallTheme()
        binding.root.post {
            startVideoStyleAnimation()
        }

        authViewModel = ViewModelProvider(this)[Auth::class.java]
        authViewModel!!.init()

        appViewModel = ViewModelProvider(this)[App::class.java].apply { init() }

        connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager

        networkCallback = object : ConnectivityManager.NetworkCallback() {

            override fun onAvailable(network: Network) {
                runOnUiThread {

                    if (noInternetalertDialog != null && noInternetalertDialog!!.isShowing) {
                        noInternetalertDialog!!.dismiss()
                    }

                    Log.d("Network", "Internet available")

//                    if (!isPermissionDialogShown) {
//                        goToNext()
//                    }

                    val fromNotification = intent.getBooleanExtra(Constant.fromNotification, false)
                    Log.d("fromNotification", fromNotification.toString())

                    if (fromNotification) {
                        handleNotificationIntent(intent)
                    } else {
                        askNotificationPermission()
                    }
                }
            }

            override fun onLost(network: Network) {
                runOnUiThread {
                    isNoInterNet()
                }
            }
        }

        notificationPermissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->

                if (!isPermissionDialogShown) return@registerForActivityResult

                isPermissionDialogShown = false

                if (isGranted) {
                    Log.d("PermissionResult", "User clicked ALLOW")
                } else {
                    Log.d("PermissionResult", "User clicked DENY")
                }

                goToNext()
            }




        appUpdateManager = AppUpdateManagerFactory.create(this)
        val appSignatureHelper = AppSignatureHelper(this)
        val appSignatures = appSignatureHelper.getAppSignatures()

        for (signature in appSignatures) {
            Log.d("AppHash", signature)
        }

        authViewModel!!.isUserValidation?.observe(this) { response ->
            Constant.hideLoading(this@Splash)
            if (response != null) {
                val status = response.status
                response.message
                if (status) {


                    val mobileNumber = SharedPreference.getMobileNumber(this)
                    val jsonObject = JsonObject().apply {
                        addProperty(APIKeyNames.mobile_number, mobileNumber)
                        addProperty(APIKeyNames.activity, Constant.add_points_login)
                        addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
                        addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
                    }
                    appViewModel?.isAddRewardPoints("" ?: "", jsonObject, this)

                    val isValidateUser = response.data
                    Constant.user_data = isValidateUser
                    Constant.user_details = Constant.user_data!![0].user_details
                    Constant.isStaffDetails = Constant.user_data!![0].user_details.staff_details
                    Constant.isChildDetails = Constant.user_data!![0].user_details.child_details
                    SharedPreference.putUserDetails(this@Splash, Constant.user_details!!)

                    val mobile_number = SharedPreference.getMobileNumber(this)
                    val password = SharedPreference.getPassWord(this)
                    Constant.isMobileNumber = mobile_number
                    if (isValidateUser[0].is_password_updated) {
                        if (isValidateUser[0].otp_sent) {
                            val intent = Intent(this@Splash, OTP::class.java)
                            Constant.pageType = Constant.SplashScreen
                            startActivity(intent)
                            finish()
                        } else {
                            SharedPreference.setLoggedIn(this, true)
                            SharedPreference.putMobileNumberPassWord(
                                this@Splash,
                                mobile_number,
                                password
                            )
                            if (Constant.user_data!![0].user_details.is_staff && Constant.user_data!![0].user_details.is_parent) {
                                val intent = Intent(this@Splash, PrioritySelection::class.java)
                                startActivity(intent)
                                finish()
                            } else if (Constant.user_data!![0].user_details.is_staff) {


                                if (Constant.user_data!![0].user_details.staff_details.size > 1) {
                                    val intent =
                                        Intent(this@Splash, PrioritySelection::class.java)
                                    startActivity(intent)
                                    finish()
                                } else {
                                    val intent = Intent(
                                        this@Splash,
                                        SchoolDashboard::class.java
                                    )
                                    SharedPreference.putStaffDetails(
                                        this,
                                        Constant.user_data!![0].user_details.staff_details[0]
                                    )
                                    startActivity(intent)
                                    finish()
                                }

                            } else if (Constant.user_data!![0].user_details.is_parent) {
                                Constant.isParentChoose = true
                                if (Constant.user_data!![0].user_details.child_details.size > 1) {
                                    val intent = Intent(this@Splash, PrioritySelection::class.java)
                                    startActivity(intent)
                                    finish()
                                } else {

                                    if(!Constant.user_data!![0].user_details.child_details!![0].is_not_allow) {

                                        val intent = Intent(
                                            this@Splash,
                                            com.vs.schoolmessenger.Dashboard.Parent.ParentDashboard::class.java
                                        )
                                        SharedPreference.putChildDetails(
                                            this,
                                            Constant.user_data!![0].user_details.child_details[0]
                                        )
                                        startActivity(intent)
                                        finish()
                                    }
                                    else{
                                        Constant.showDataValidationNoDashboardRedirect(
                                            "Info",
                                            Constant.user_data!![0].user_details.child_details!![0].display_message,
                                        this
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val intent = Intent(this@Splash, OTP::class.java)
                        Constant.pageType = Constant.SplashScreen
                        Constant.isPasswordCreation = true
                        startActivity(intent)
                        finish()
                    }
                } else {
                    val intent = Intent(this@Splash, Login::class.java)
                    startActivity(intent)
                    finish()
                }
            }
        }

        authViewModel!!.isVersionCheck?.observe(this) { response ->
            if (response != null) {
                Constant.hideLoading(this@Splash)
                val status = response.status
                response.message
                if (status) {
                    val isVersionCheckData = response.data
                    isVersionData = isVersionCheckData
                    Constant.country_details = isVersionData!![0].country_details
                    SharedPreference.putCountryId(this, Constant.country_details!!.id)
                    SharedPreference.putBaseUrl(this, Constant.country_details!!.base_url)
                    SharedPreference.putReportingUrl(this, Constant.country_details!!.reporting_url)
                    val isRateUs = response.data[0].is_rate_as
                    val isMobileNumber = SharedPreference.getMobileNumber(this)
                    Log.d("isRateUs",isRateUs.toString())
                    if (isRateUs && isMobileNumber!!.isNotEmpty()) {
                        val dialog = RateUsDialog(
                            fromScreen = Constant.SplashScreen__,
                            listener = object : RateUsListener {
                                override fun onRateUsCompleted(isSuccess: Boolean) {
                                    if (isVersionData!![0].update_available) {
                                        isShowUpdateAvailable(isVersionData!!)
                                    } else {
                                        autoLoginFlowCheck(isVersionData!!)
                                    }
                                }
                            }
                        )
                        dialog.isCancelable = false
                        dialog.show(supportFragmentManager, "RateUsDialog")

                    } else {
                        if (isVersionData!![0].update_available) {
                            isShowUpdateAvailable(isVersionData!!)
                        } else {
                            autoLoginFlowCheck(isVersionData!!)
                        }
                    }
                }
            }
        }
    }

    // Redesign splash, same 2.8s timeline as the design: the dot grid fades in, the logo appears large
    // and settles, two rings pulse out, the bell swings and the clapper sways, the sound arcs flicker,
    // the letters slide out from behind the bell, then the tagline, footer and loader fade in.
    // Purely visual: navigation still runs from isInterNetChecking() as before.
    private fun startVideoStyleAnimation() {
        val total = 2800L
        val ease = PathInterpolator(0.25f, 0.1f, 0.25f, 1f)
        val easeOut = PathInterpolator(0f, 0f, 0.58f, 1f)
        val settle = PathInterpolator(0.7f, 0f, 0.3f, 1f)
        val glide = PathInterpolator(0.2f, 0.8f, 0.2f, 1f)

        // One property over the whole timeline; each frame is (fraction, value, easing into this frame)
        fun track(view: View, property: String, vararg frames: Triple<Float, Float, TimeInterpolator?>): Animator {
            val keyframes = frames.map { (f, v, i) ->
                Keyframe.ofFloat(f, v).apply { if (i != null) interpolator = i }
            }.toTypedArray()
            return ObjectAnimator.ofPropertyValuesHolder(
                view, PropertyValuesHolder.ofKeyframe(property, *keyframes)
            ).apply { duration = total }
        }
        fun k(f: Float, v: Float, i: TimeInterpolator? = ease) = Triple(f, v, i)
        fun scaleTrack(view: View, vararg frames: Triple<Float, Float, TimeInterpolator?>) =
            listOf(track(view, "scaleX", *frames), track(view, "scaleY", *frames))

        val animators = mutableListOf<Animator>()

        animators += track(binding.frmDotGrid, "alpha", k(0f, 0f), k(0.35f, 1f), k(1f, 1f))

        // Rings
        animators += scaleTrack(binding.wave1, k(0f, 0.5f), k(0.17f, 0.5f), k(0.62f, 2.6f), k(1f, 2.6f))
        animators += track(binding.wave1, "alpha", k(0f, 0f), k(0.17f, 0f), k(0.21f, 0.9f), k(0.62f, 0f), k(1f, 0f))
        animators += scaleTrack(binding.wave2, k(0f, 0.5f), k(0.71f, 0.5f), k(1f, 2.2f))
        animators += track(binding.wave2, "alpha", k(0f, 0f), k(0.71f, 0f), k(0.74f, 0.7f), k(1f, 0f))

        // Logo: appears at 1.5x, holds, then settles to its size
        val logo: View = if (BuildConfig.BASE_APP) binding.frmWordmark else binding.imgLogo
        if (!BuildConfig.BASE_APP) {
            // White-label builds show their own logo and welcome line
            binding.frmWordmark.visibility = View.GONE
            binding.imgLogo.visibility = View.VISIBLE
            binding.txtConnecting.text = getString(R.string.welcome_splash_message)
            // Every white-label flavor leaves "Empowering 3000+ Schools" empty; the translated School Chimes
            // line from values-ar/hi/ta/th must not appear for them in those languages
            binding.llBottomText.visibility = View.GONE
        }
        animators += scaleTrack(logo, k(0f, 1.5f), k(0.42f, 1.5f), k(0.6f, 1f, settle), k(1f, 1f))
        animators += track(logo, "alpha", k(0f, 0f), k(0.05f, 0f), k(0.14f, 1f, easeOut), k(1f, 1f))

        if (BuildConfig.BASE_APP) {
            val w = resources.getDimension(R.dimen.two_sixty_four)
            val h = resources.getDimension(R.dimen.ninety_four)
            binding.imgLogoBell.pivotX = w * 0.5108f
            binding.imgLogoBell.pivotY = h * 0.1028f
            binding.imgLogoClapper.pivotX = w * 0.5108f
            binding.imgLogoClapper.pivotY = h * 0.1402f
            binding.imgLogoArcs.pivotX = w * 0.5367f
            binding.imgLogoArcs.pivotY = h * 0.1869f

            animators += track(
                binding.imgLogoBell, "rotation",
                k(0f, 0f), k(0.16f, 0f), k(0.2f, 15f), k(0.245f, -12f), k(0.29f, 8f), k(0.335f, -5f),
                k(0.375f, 2f), k(0.41f, 0f), k(0.7f, 0f), k(0.735f, 7f), k(0.77f, -5f), k(0.805f, 2.5f),
                k(0.84f, 0f), k(1f, 0f)
            )
            animators += track(
                binding.imgLogoClapper, "rotation",
                k(0f, 0f), k(0.18f, 0f), k(0.22f, -9f), k(0.265f, 11f), k(0.31f, -7f), k(0.355f, 4f),
                k(0.395f, -1.5f), k(0.43f, 0f), k(1f, 0f)
            )
            animators += scaleTrack(binding.imgLogoArcs, k(0f, 0.6f), k(0.17f, 0.6f), k(0.2f, 1f), k(1f, 1f))
            animators += track(
                binding.imgLogoArcs, "alpha",
                k(0f, 0f), k(0.17f, 0f), k(0.2f, 1f), k(0.245f, 0.35f), k(0.29f, 1f), k(0.335f, 0.35f),
                k(0.41f, 1f), k(0.7f, 1f), k(0.735f, 0.4f), k(0.77f, 1f), k(0.805f, 0.5f), k(0.84f, 1f), k(1f, 1f)
            )

            // Letters slide out from behind the bell (each piece is clipped at its own edge)
            fun slide(view: View, fromFraction: Float, start: Float, end: Float) =
                track(view, "translationX", k(0f, w * fromFraction), k(start, w * fromFraction), k(end, 0f, glide), k(1f, 0f))
            animators += slide(binding.imgLogoSch, 0.42f, 0.518f, 0.68f)
            animators += slide(binding.imgLogoOl, -0.25f, 0.518f, 0.68f)
            animators += slide(binding.imgLogoCh, 0.27f, 0.554f, 0.714f)
            animators += slide(binding.imgLogoMes, -0.46f, 0.554f, 0.714f)
        }

        // Tagline, footer and loader
        animators += track(binding.txtConnecting, "alpha", k(0f, 0f), k(0.73f, 0f), k(0.86f, 1f, glide), k(1f, 1f))
        animators += track(binding.txtConnecting, "translationY", k(0f, resources.getDimension(R.dimen.eight)), k(0.73f, resources.getDimension(R.dimen.eight)), k(0.86f, 0f, glide), k(1f, 0f))
        animators += track(binding.llBottomText, "alpha", k(0f, 0f), k(0.8f, 0f), k(0.95f, 1f), k(1f, 1f))
        animators += track(binding.frmLoader, "alpha", k(0f, 0f), k(0.8f, 0f), k(0.95f, 1f), k(1f, 1f))

        val loaderThumb = ObjectAnimator.ofFloat(binding.viewLoaderThumb, "translationX", 0f, resources.getDimension(R.dimen.thirty)).apply {
            duration = 600
            startDelay = 2600
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }

        splashAnimators = animators + loaderThumb
        splashAnimators.forEach { it.start() }
    }

    override fun isToolBarNoticeCallTheme() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val window = this.window
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            // Redesign: white splash with dark status-bar icons
            window.statusBarColor = this.resources.getColor(R.color.white)
            window.navigationBarColor = this.resources.getColor(R.color.white)
            window.setBackgroundDrawableResource(R.color.white)
            WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true

        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val fromNotification = intent?.getBooleanExtra(Constant.fromNotification, false) ?: false
        if (fromNotification) {
            handleNotificationIntent(intent)
        }
    }

    private fun handleNotificationIntent(intent: Intent?) {
        intent ?: return
        val fromNotification = intent.getBooleanExtra(Constant.fromNotification, false)
        var menu_name: String? = null
        var menu_id: Int = 0
        var msg_id: Int = 0
        var headerId: String? = null
        var instituteId: String? = null
        var receiverType: String? = null
        var receiverId: String? = null
        if (fromNotification) {
            menu_name = intent.getStringExtra(Constant.menu_name)
            headerId = intent.getStringExtra(Constant.header_id)
            instituteId = intent.getStringExtra(Constant.institute_id)
            receiverType = intent.getStringExtra(Constant.receiver_type)
            receiverId = intent.getStringExtra(Constant.receiverid)
            menu_id = intent.getIntExtra(Constant.menu_id, 0)
            msg_id = intent.getIntExtra(Constant.msg_id, 0)

        }

        if (!SharedPreference.isLoggedIn(this)) {
            // Redirect to login
            val loginIntent = Intent(this, Login::class.java).apply {
                putExtra(Constant.menu_name, menu_name)
                putExtra(Constant.header_id, headerId)
                putExtra(Constant.receiver_type, receiverType)
                putExtra(Constant.receiverid, receiverId)
                putExtra(Constant.menu_id, menu_id)
                putExtra(Constant.msg_id, msg_id)
                putExtra(Constant.fromNotification, fromNotification)
            }
            startActivity(loginIntent)
            return
        }

        // Open the target screen only if launched from notification
        if (fromNotification) {
            userDetails = SharedPreference.getUserDetails(this)

            when (true) {

                (menu_id == Constant.M_INTERACTION_WITH_STUDENT && receiverType == Constant.Staff___) -> {
                    val detailIntent = Intent(this, InteractionWithStudent::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.institute_id, instituteId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(InteractionWithStudent::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_LEAVE_REQUEST && receiverType == Constant.Staff___) -> {
                    val detailIntent = Intent(this, LeaveRequests::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.institute_id, instituteId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(LeaveRequests::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }


                (menu_id == Constant.M_MESSAGES_FROM_MANAGEMENT && receiverType == Constant.Staff___) -> {
                    val detailIntent = Intent(this, MessageFromManagement::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.institute_id, instituteId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(MessageFromManagement::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }


                (menu_id == Constant.M_ASSIGNMENT && receiverType == Constant.Staff___) -> {
                    val detailIntent = Intent(this, AssignmentReport::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.institute_id, instituteId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(MessageFromManagement::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }


                (menu_id == Constant.M_PTM && receiverType == Constant.Staff___) -> {
                    val detailIntent = Intent(
                        this,
                        com.vs.schoolmessenger.School.PTM.Activity.PTM::class.java
                    ).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.institute_id, instituteId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(com.vs.schoolmessenger.School.PTM.Activity.PTM::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    pendingIntent?.send()
                }


                (menu_id == Constant.M_RAISECONCERN && receiverType == Constant.Staff___) -> {
                    val detailIntent = Intent(this, SchoolRaiseConcernActivity::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.institute_id, instituteId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(SchoolRaiseConcernActivity::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }


                // Student Notification Redirection



                (menu_id == Constant.M_LIVE_BUS_TRACKING && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, BusList::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(BusList::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }


                (menu_id == Constant.M_RAISECONCERN && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, RaiseConcernActivity::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(RaiseConcernActivity::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }


                (menu_id == Constant.M_COMMUNICATION && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, CommunicationParent::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(CommunicationParent::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }


                (menu_id == Constant.M_HOMEWORK && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, HomeWork::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(CommunicationParent::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_NOTICEBOARD && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, NoticeBoard::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(NoticeBoard::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_LSRW && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, LSRW::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(LSRW::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_ASSIGNMENT && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, Assignment::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(Assignment::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_ATTACHMENTS && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, Attachment::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(Attachment::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_PARENT_CLASS_EVENTS && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, Event::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }

                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(Event::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_PTM && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, PTM::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(PTM::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_ATTENDANCE_REPORT && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, LeaveRequest::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(LeaveRequest::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_FEE_DETAILS && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, FeeDetails::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(FeeDetails::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_INTERACTION_WITH_STAFF && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, InteractionWithStaff::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(InteractionWithStaff::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_QUIZ_EXAM && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, Quiz::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(Quiz::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_MESSAGES_FROM_MANAGEMENT && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, MessageFromManagement::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(MessageFromManagement::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                (menu_id == Constant.M_CLASSTEST && receiverType == Constant.Student__) -> {
                    val matchedChild = userDetails?.child_details?.find { it.child_id == receiverId }
                    SharedPreference.putChildDetails(this, matchedChild!!)

                    val detailIntent = Intent(this, ClassTest::class.java).apply {
                        putExtra(Constant.menu_name, menu_name)
                        putExtra(Constant.header_id, headerId)
                        putExtra(Constant.receiver_type, receiverType)
                        putExtra(Constant.receiverid, receiverId)
                        putExtra(Constant.menu_id, menu_id)
                        putExtra(Constant.msg_id, msg_id)
                        putExtra(Constant.fromNotification, fromNotification)
                    }
                    // Build proper back stack
                    val pendingIntent = TaskStackBuilder.create(this).apply {
                        addParentStack(ClassTest::class.java)
                        addNextIntent(detailIntent)
                    }.getPendingIntent(
                        0,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    pendingIntent?.send()
                }

                else -> {
                    askNotificationPermission()
                }
            }
        } else {
            askNotificationPermission()
        }
    }

    private fun askNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {

                goToNext()

            } else {

                isPermissionDialogShown = true
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )

            }

        } else {

            goToNext()

        }
    }
    private fun isInterNetChecking() {
        lifecycleScope.launch {
            // Design hand-off: the splash timeline is 2.8 s (startVideoStyleAnimation), so move on after it ends
            delay(2800)
            if (Constant.isInternetAvailable(this@Splash)) {

                val countryId = SharedPreference.getCountryId(this@Splash)
                if (countryId != 0) {
                    isVersionCheck()
                } else {

                    val isIntroductionSkip = SharedPreference.getIntroductionSkip(this@Splash)

                    if (isIntroductionSkip) {
                        startActivity(Intent(this@Splash, CountryScreen::class.java))
                        finish()
                    } else {
                        startActivity(Intent(this@Splash, Introduction::class.java))
                        finish()
                    }

                }

            } else {
                isNoInterNet()
            }
        }
    }

    private fun autoLoginFlowCheck(isVersionData: List<VersionData>) {
        val mobile_number = SharedPreference.getMobileNumber(this)
        val password = SharedPreference.getPassWord(this)
        Log.d("mobile_number", mobile_number.toString())
        Log.d("password", password.toString())
        if (!mobile_number.equals("") && !password.equals("")) {
            if (SharedPreference.isFingerprintEnabled(this)) {
                if (SharedPreference.isLoggedIn(this)) {
                    Constant.setupBiometricPrompt(this, this, true)
                    Constant.authenticate(this)
                } else {
                    val intent = Intent(this@Splash, Login::class.java)
                    startActivity(intent)
                    finish()
                }
            } else {
                if (SharedPreference.isLoggedIn(this)) {
                    isValidateUser()
                } else {
                    val intent = Intent(this@Splash, Login::class.java)
                    startActivity(intent)
                    finish()
                }
            }
        } else {
            val isLogout = SharedPreference.getLogout(this)
            if (isLogout!!) {
                val intent = Intent(this@Splash, Login::class.java)
                startActivity(intent)
                finish()
            } else {
                val intent = Intent(this@Splash, MobileNumber::class.java)
                startActivity(intent)
                finish()
            }
        }
    }

    fun showSecurityAlert(context: Context) {
        val dialog = BottomSheetDialog(context)
        val view = LayoutInflater.from(context).inflate(R.layout.layout_bottom_sheet, null)
        dialog.setContentView(view)
        val btnClose = view.findViewById<RelativeLayout>(R.id.btnClose)
        btnClose.setOnClickListener {
            finish()
        }
        dialog.show()
    }

    private fun isValidateUser() {

        lifecycleScope.launch {

            Constant.showLoading(this@Splash)

            val jsonObject = JsonObject()

            jsonObject.addProperty(APIKeyNames.Req_mobile_number,
                SharedPreference.getMobileNumber(this@Splash))

            jsonObject.addProperty(APIKeyNames.Req_device_type,
                Constant.isDeviceType)

            jsonObject.addProperty(APIKeyNames.Req_secure_id,
                Constant.getAndroidSecureId(this@Splash))

            jsonObject.addProperty(APIKeyNames.Req_password,
                SharedPreference.getPassWord(this@Splash))

            authViewModel!!.isValidateUser(jsonObject, this@Splash)

        }

    }

    override fun onDestroy() {
        super.onDestroy()

        splashAnimators.forEach { it.cancel() }

    }

    private fun isVersionCheck() {
        Constant.showLoading(this@Splash)
        val isMobileNumber = SharedPreference.getMobileNumber(this)
        val jsonObject = JsonObject()
        jsonObject.addProperty(APIKeyNames.Req_device_type, Constant.isDeviceType)
        jsonObject.addProperty(APIKeyNames.Req_version_code, Constant.isVersionId)
        jsonObject.addProperty(APIKeyNames.Req_mobile_number, isMobileNumber)

        var school_id="0" // Here "0" means it a default school chimes.
        if (!BuildConfig.BASE_APP) {
            school_id = BuildConfig.SCHOOL_ID
        }
        jsonObject.addProperty(APIKeyNames.school_id, school_id)

        jsonObject.addProperty(
            APIKeyNames.Req_country_id,
            SharedPreference.getCountryId(this)
        )
        authViewModel!!.isVersionCheck(jsonObject, this)
    }

    override fun onClick(v: View?) {
        TODO("Not yet implemented")
    }

    private fun isShowUpdateAvailable(versionData: List<VersionData>) {

        // Prevent dialog from showing again
        if (isUpdateDialogShown) {
            return
        }

        isUpdateDialogShown = true

        val dialogView = layoutInflater.inflate(R.layout.update_available_popup, null)

        val dialogBuilder = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)

        val alertDialog = dialogBuilder.create()

        alertDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        alertDialog.show()

        val btnUpdateButton = dialogView.findViewById<TextView>(R.id.btnUpdate)
        val btnLater = dialogView.findViewById<TextView>(R.id.btnLater)
        val lblTitle = dialogView.findViewById<TextView>(R.id.lblTitle)
        val lblContent = dialogView.findViewById<TextView>(R.id.lblContent)

        lblTitle.text = versionData[0].toaster_title

        if (!versionData[0].new_version_updates.isNullOrEmpty()) {
            val list = versionData[0].new_version_updates.split("~")
            val finalText = list.joinToString("\n") { "• $it" }
            lblContent.text = finalText
        }

        if (versionData[0].force_update) {
            btnUpdateButton.visibility = View.VISIBLE
            btnLater.visibility = View.GONE
        } else {
            btnUpdateButton.visibility = View.VISIBLE
            btnLater.visibility = View.VISIBLE
        }

        btnUpdateButton.setOnClickListener {
            isUpdateDialogShown=false
            alertDialog.dismiss()
            openPlayStore(versionData)
        }

        btnLater.setOnClickListener {
            isUpdateDialogShown=false
            alertDialog.dismiss()
            autoLoginFlowCheck(isVersionData!!)
        }
    }

    private fun openPlayStore(versionData: List<VersionData>) {
        val appPackageName = packageName
        try {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(versionData[0].play_store_market_id+appPackageName)
                )
            )
        } catch (e: Exception) {
            // Play Store not installed → open in browser
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(versionData[0].play_store_link+appPackageName)
                )
            )
        }
    }

    private fun startInAppUpdate() {
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo
        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) {

                try {
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        updateLauncher,
                        AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                    Log.d("isNotAvailable", e.toString())
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Register the callback
        val request = android.net.NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, networkCallback)

        appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                appUpdateManager.startUpdateFlowForResult(
                    appUpdateInfo,
                    updateLauncher,
                    AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                )
            }
        }
    }


    override fun onPause() {
        super.onPause()
        // Unregister callback to avoid memory leaks
        connectivityManager.unregisterNetworkCallback(networkCallback)
    }

    fun goToNext() {

        if (!isFinishing) {
            isInterNetChecking()
        }

    }



    fun isNoInterNet() {
        val dialogView =
            LayoutInflater.from(this).inflate(R.layout.no_internet_connection, null)
        dialogView.findViewById<LottieAnimationView>(R.id.lottieAnimationView)
        dialogView.findViewById<TextView>(R.id.tvMessage)
        val btnCreate = dialogView.findViewById<RelativeLayout>(R.id.btnCreate)

        noInternetalertDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        btnCreate.setOnClickListener {
            noInternetalertDialog!!.dismiss()
            finish()
        }
        noInternetalertDialog!!.window?.setBackgroundDrawableResource(android.R.color.transparent)
        noInternetalertDialog!!.show()
    }

    override fun onAuthenticate(message: String, status: Boolean) {
        Log.d("athentication_status", message)
        if (status) {
            isValidateUser()
        } else {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }
}