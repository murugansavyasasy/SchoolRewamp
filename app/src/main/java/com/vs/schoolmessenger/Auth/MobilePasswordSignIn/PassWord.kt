package com.vs.schoolmessenger.Auth.MobilePasswordSignIn

import com.vs.schoolmessenger.Utils.fitSigninArt
import com.bumptech.glide.Glide
import androidx.core.view.WindowCompat
import android.content.Intent
import android.graphics.Paint
import android.text.InputType
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.OTP.OTP
import com.vs.schoolmessenger.Dashboard.Combination.PrioritySelection
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Repository.Auth
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.PassWordNewBinding
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard

class PassWord : BaseActivity<PassWordNewBinding>(), View.OnClickListener {

    private var isPasswordVisible = false

    override fun getViewBinding(): PassWordNewBinding {
        return PassWordNewBinding.inflate(layoutInflater)
    }

    var authViewModel: Auth? = null
    private var appViewModel: App? = null

    override fun setupViews() {
        super.setupViews()
        keepContentAboveKeyboard() // keyboard: content stays above it (edge-to-edge)
        binding.imgHide.setOnClickListener(this)
        binding.btnLoginContinue.setOnClickListener(this)
        binding.lblForgetPassword.setOnClickListener(this)
        binding.rytHeader.setOnClickListener(this)
        isToolBarPrimaryThemePassword(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )

        binding.lblForgetPassword.paintFlags =
            binding.lblForgetPassword.paintFlags or Paint.UNDERLINE_TEXT_FLAG
        // Redesign: white header (dark status-bar icons) and the number being signed in, tap = change it
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
        binding.frmSigninArt.fitSigninArt()
        showAccountOnCard()
        if (!Constant.isMobileNumber.isNullOrEmpty()) {
            binding.lblMobilePill.text = Constant.isMobileNumber
            Glide.with(this).load(Constant.country_details?.flag_url)
                .placeholder(R.drawable.school_sample).error(R.drawable.school_sample)
                .into(binding.imgPillFlag)
            binding.lnrMobilePill.visibility = View.VISIBLE
            // "Change": back to the mobile number screen (Back alone would land on OTP when that came first)
            binding.lnrMobilePill.setOnClickListener {
                val intent = Intent(this, MobileNumber::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                startActivity(intent)
                finish()
            }
        }
        appViewModel = ViewModelProvider(this)[App::class.java].apply { init() }

        authViewModel = ViewModelProvider(this).get(Auth::class.java)
        authViewModel!!.init()


        authViewModel!!.isUserValidation?.observe(this) { response ->
            Constant.hideLoading(this@PassWord)
            if (response != null) {
                val status = response.status
                val message = response.message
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

                    SharedPreference.putUserDetails(this@PassWord, Constant.user_details!!)
                    SharedPreference.putMobileNumberPassWord(
                        this@PassWord,
                        Constant.isMobileNumber,
                        binding.txtPassword.text.toString()
                    )
                    if (isValidateUser[0].is_password_updated) {

                        SharedPreference.putMobileNumberPassWord(
                            this@PassWord,
                            Constant.isMobileNumber,
                            binding.txtPassword.text.toString()
                        )

                        if (isValidateUser[0].otp_sent) {
                            val intent = Intent(this@PassWord, OTP::class.java)
                            Constant.pageType = Constant.PasswordScreen
                            startActivity(intent)
                        } else {
                            SharedPreference.setLoggedIn(this, true)
                            if (Constant.user_data!![0].user_details.is_staff && Constant.user_data!![0].user_details.is_parent) {
                                val intent = Intent(this@PassWord, PrioritySelection::class.java)
                                startActivity(intent)

                            } else if (Constant.user_data!![0].user_details.is_staff) {

                                if (Constant.user_data!![0].user_details.staff_details.size > 1) {
                                    val intent =
                                        Intent(this@PassWord, PrioritySelection::class.java)
                                    startActivity(intent)
                                } else {
                                    val intent = Intent(
                                        this@PassWord,
                                        SchoolDashboard::class.java
                                    )
                                    SharedPreference.putStaffDetails(
                                        this,
                                        Constant.user_data!![0].user_details.staff_details[0]
                                    )
                                    startActivity(intent)
                                }

                            } else if (Constant.user_data!![0].user_details.is_parent) {
                                if (Constant.user_data!![0].user_details.child_details.size > 1) {
                                    val intent =
                                        Intent(this@PassWord, PrioritySelection::class.java)
                                    startActivity(intent)
                                } else {

                                    if(!Constant.user_data!![0].user_details.child_details!![0].is_not_allow) {
                                        Constant.isParentChoose = true
                                        val intent = Intent(
                                            this@PassWord,
                                            com.vs.schoolmessenger.Dashboard.Parent.ParentDashboard::class.java
                                        )
                                        SharedPreference.putChildDetails(
                                            this,
                                            Constant.user_data!![0].user_details.child_details[0]
                                        )
                                        startActivity(intent)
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
                    }
                } else {
                    Constant.errorAlert(this@PassWord, "", message)
                }
            }
        }
        authViewModel!!.isForgetPassword?.observe(this) { response ->
            Constant.hideLoading(this@PassWord)
            if (response != null) {
                val status = response.status
                val message = response.message
                Constant.forgotData = response.data

                if (status) {
                    val intent = Intent(this@PassWord, OTP::class.java)
                    Constant.isForgotPassword = true
                    startActivity(intent)
                } else {
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }


    private fun isForgetPassword() {
        Constant.showLoading(this@PassWord)
        val jsonObject = JsonObject()
        jsonObject.addProperty(APIKeyNames.Req_mobile_number, Constant.isMobileNumber)
        authViewModel!!.isForgetPassword(jsonObject, this)
    }


    private fun isPasswordViewAndHide() {
        if (isPasswordVisible) {
            binding.txtPassword.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            binding.imgHide.setImageResource(R.drawable.password_hide)
            binding.imgHide.contentDescription = getString(R.string.sc_show_password)
        } else {
            binding.txtPassword.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            binding.imgHide.setImageResource(R.drawable.password_view)
            binding.imgHide.contentDescription = getString(R.string.sc_hide_password)
        }
        binding.txtPassword.setSelection(binding.txtPassword.text?.length ?: 0)
        isPasswordVisible = !isPasswordVisible
    }

    private fun isValidateUser() {
        Constant.showLoading(this@PassWord)
        val jsonObject = JsonObject()
        val isSecureId = Constant.getAndroidSecureId(this@PassWord)
        jsonObject.addProperty(APIKeyNames.Req_mobile_number, Constant.isMobileNumber)
        jsonObject.addProperty(APIKeyNames.Req_device_type, Constant.isDeviceType)
        jsonObject.addProperty(APIKeyNames.Req_secure_id, isSecureId)
        jsonObject.addProperty(APIKeyNames.Req_password, binding.txtPassword.text.toString())

        authViewModel!!.isValidateUser(jsonObject, this)
    }


    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imgHide -> {
                isPasswordViewAndHide()
            }

            R.id.btnLoginContinue -> {
                binding.btnLoginContinue.isEnabled = false
                if (binding.txtPassword.text.toString() != "") {
                    isValidateUser()
                } else {
                    Toast.makeText(
                        this, resources.getString(R.string.EnterThePassWord), Toast.LENGTH_SHORT
                    ).show()
                }

                binding.btnLoginContinue.postDelayed({
                    binding.btnLoginContinue.isEnabled = true
                }, 500)
            }

            R.id.lblForgetPassword -> {
                isForgetPassword()
            }

            R.id.rytHeader -> {
                onBackPressed()
            }
        }
    }

    override fun onPause() {
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
    }

    // Account card in the illustration: first name, role and school from the validate-user response that the
    // mobile number step kept in Constant.user_details (the staff record first, else the first child's school).
    // A value the API leaves empty keeps its placeholder bar.
    private fun showAccountOnCard() {
        val details = Constant.user_details ?: return
        val staffList: List<StaffDetails>? = details.staff_details // Gson can leave a missing list null
        val childList: List<ChildDetails>? = details.child_details
        val staff = staffList?.firstOrNull()
        val child = childList?.firstOrNull()
        val firstName = staff?.name?.trim()?.substringBefore(' ')
        val role = staff?.role?.takeIf { it.isNotBlank() } ?: details.role_name
        val school = staff?.school_name?.takeIf { it.isNotBlank() } ?: child?.school_name
        val logo = staff?.school_logo?.takeIf { it.isNotBlank() } ?: child?.school_logo_url
        with(binding.incSigninArt) {
            showOnCard(lblArtName, barArtName, firstName)
            showOnCard(lblArtRole, barArtRole, role)
            showOnCard(lblArtSchool, barArtSchool, school)
            if (!logo.isNullOrBlank()) {
                Glide.with(this@PassWord).load(logo)
                    .placeholder(R.drawable.school_sample).error(R.drawable.school_sample)
                    .into(imgArtSchoolLogo)
            }
        }
    }

    private fun showOnCard(label: TextView, bar: View, value: String?) {
        val text = value?.trim().orEmpty()
        label.text = text
        label.visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
        bar.visibility = if (text.isEmpty()) View.VISIBLE else View.GONE
    }
}