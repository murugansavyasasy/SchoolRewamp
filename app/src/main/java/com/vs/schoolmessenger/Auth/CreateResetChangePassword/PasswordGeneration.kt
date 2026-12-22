package com.vs.schoolmessenger.Auth.CreateResetChangePassword

import com.vs.schoolmessenger.Utils.fitSigninArt
import androidx.core.view.WindowCompat
import android.content.Intent
import android.text.InputType
import android.view.View
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.Login
import com.vs.schoolmessenger.Dashboard.Combination.PrioritySelection
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.Auth
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.PasswordGenerationNewBinding
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard

class PasswordGeneration : BaseActivity<PasswordGenerationNewBinding>(), View.OnClickListener {

    private var isPasswordVisible = false
    private var isCreatePasswordVisible = false

    override fun getViewBinding(): PasswordGenerationNewBinding {
        return PasswordGenerationNewBinding.inflate(layoutInflater)
    }

    var authViewModel: Auth? = null
    var screen_type: String? = null

    override fun setupViews() {
        super.setupViews()
        keepContentAboveKeyboard() // keyboard: content stays above it (edge-to-edge)
        isToolBarPrimaryTheme1(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        // Redesign: white header, so dark status-bar icons
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
        binding.frmSigninArt.fitSigninArt()
        binding.imgHide.setOnClickListener(this)
        binding.imgHide1.setOnClickListener(this)
        binding.btnCreate.setOnClickListener(this)
        binding.rytBack.setOnClickListener(this)
        authViewModel = ViewModelProvider(this).get(Auth::class.java)
        authViewModel!!.init()

        screen_type = intent.getStringExtra("type")
        if (screen_type.equals("change")) {
            binding.lblHeading.text = getString(R.string.lblChangePassword)
            binding.lblCreatePassword.text = getString(R.string.lblOldPassword)
            binding.lblPassword.text = getString(R.string.lblNewPassword)
            binding.btnCreate.text = getString(R.string.lblChange)
            // Change: the first field is the current password, the second the new one
            binding.txtCreatePassword.hint = getString(R.string.sc_hint_enter_password)
            binding.txtConfirmPassword.hint = getString(R.string.sc_hint_new_password)
        } else {
            if (Constant.isPasswordCreation!!) {
                binding.lblHeading.text = getString(R.string.lblCreateNewPassword)
                binding.lblCreatePassword.text = getString(R.string.lblCreateNewPassword)
                binding.btnCreate.text = getString(R.string.lblCreate)

            } else {
                binding.lblHeading.text = getString(R.string.ResetThePassword)
                binding.lblCreatePassword.text = getString(R.string.NewPassword)
                binding.btnCreate.text = getString(R.string.lblReset)

            }
        }

        binding.txtCreatePassword.setOnFocusChangeListener { _, hasFocus ->
            binding.rytMobile.isSelected = hasFocus
        }

        binding.imgHide.setOnFocusChangeListener { _, hasFocus ->
            binding.rytMobile.isSelected = hasFocus
        }

        binding.txtConfirmPassword.setOnFocusChangeListener { _, hasFocus ->
            binding.rytPassword.isSelected = hasFocus
        }

        binding.rytPassword.setOnFocusChangeListener { _, hasFocus ->
            binding.rytPassword.isSelected = hasFocus
        }

        authViewModel!!.isCreateNewPassword?.observe(this) { response ->
            Constant.hideLoading(this@PasswordGeneration)
            if (response != null) {
                val status = response.status
                val message = response.message
                if (status) {
                    Toast.makeText(this, message, Toast.LENGTH_SHORT)
                        .show()

                    SharedPreference.putMobileNumberPassWord(
                        this@PasswordGeneration,
                        Constant.isMobileNumber,
                        binding.txtConfirmPassword.text.toString()
                    )
                    SharedPreference.setLoggedIn(this, true)
                    if (Constant.user_data!![0].user_details.is_staff && Constant.user_data!![0].user_details.is_parent) {
                        val intent = Intent(this@PasswordGeneration, PrioritySelection::class.java)
                        startActivity(intent)

                    } else if (Constant.user_data!![0].user_details.is_staff) {

                        if (Constant.user_data!![0].user_details.staff_role.equals(Constant.isStaffRole)) {

                            if (Constant.user_data!![0].user_details.staff_details.size > 1) {
                                val intent =
                                    Intent(this@PasswordGeneration, PrioritySelection::class.java)
                                startActivity(intent)
                            } else {
                                val intent = Intent(
                                    this@PasswordGeneration,
                                    SchoolDashboard::class.java
                                )
                                SharedPreference.putStaffDetails(
                                    this,
                                    Constant.user_data!![0].user_details.staff_details[0]
                                )
                                startActivity(intent)
                            }
                        } else {
                            val intent = Intent(
                                this@PasswordGeneration,
                                SchoolDashboard::class.java
                            )
                            startActivity(intent)
                        }
                    } else if (Constant.user_data!![0].user_details.is_parent) {
                        if (Constant.user_data!![0].user_details.child_details.size > 1) {
                            val intent =
                                Intent(this@PasswordGeneration, PrioritySelection::class.java)
                            startActivity(intent)
                        } else {

                            if(!Constant.user_data!![0].user_details.child_details!![0].is_not_allow) {

                                Constant.isParentChoose = true
                                val intent = Intent(
                                    this@PasswordGeneration,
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
                } else {
                    Constant.errorAlert(this@PasswordGeneration, "", message)
                }
            }
        }

        authViewModel!!.isPasswordReset?.observe(this) { response ->
            Constant.hideLoading(this@PasswordGeneration)
            if (response != null) {
                val status = response.status
                val message = response.message
                if (status) {
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    SharedPreference.putLogout(this@PasswordGeneration, true)
                    SharedPreference.putMobileNumberPassWord(
                        this@PasswordGeneration,
                        Constant.isMobileNumber,
                        binding.txtConfirmPassword.text.toString()
                    )
                    Constant.isForgotPassword = false
                    val intent = Intent(this@PasswordGeneration, Login::class.java)
                    startActivity(intent)
                } else {
                    Constant.errorAlert(this@PasswordGeneration, "", message)
                }
            }
        }

        authViewModel!!.isPasswordChange?.observe(this) { response ->
            Constant.hideLoading(this@PasswordGeneration)
            if (response != null) {
                val status = response.status
                val message = response.message
                if (status) {
                    SharedPreference.putLogout(this@PasswordGeneration, true)
                    SharedPreference.putMobileNumberPassWord(
                        this@PasswordGeneration,
                        Constant.isMobileNumber,
                        binding.txtConfirmPassword.text.toString()
                    )
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    val intent = Intent(this@PasswordGeneration, Login::class.java)
                    startActivity(intent)
                } else {
                    Constant.errorAlert(this@PasswordGeneration, "", message)
                }
            }
        }
    }

    private fun isPasswordReset() {
        Constant.showLoading(this@PasswordGeneration)

        val jsonObject = JsonObject()
        jsonObject.addProperty(APIKeyNames.Req_mobile_number, Constant.isMobileNumber)
        jsonObject.addProperty(
            APIKeyNames.Req_new_password,
            binding.txtConfirmPassword.text.toString()
        )
        authViewModel!!.isPasswordReset(jsonObject, this)
    }

    private fun isCreatePassword() {
        Constant.showLoading(this@PasswordGeneration)

        val jsonObject = JsonObject()
        jsonObject.addProperty(APIKeyNames.Req_mobile_number, Constant.isMobileNumber)
        jsonObject.addProperty(
            APIKeyNames.Req_new_password,
            binding.txtConfirmPassword.text.toString()
        )
        authViewModel!!.isCreatePassword(jsonObject, this)
    }

    private fun isPasswordChange() {
        Constant.showLoading(this@PasswordGeneration)

        val jsonObject = JsonObject()
        jsonObject.addProperty(APIKeyNames.Req_mobile_number, Constant.isMobileNumber)
        jsonObject.addProperty(
            APIKeyNames.Req_old_password,
            binding.txtCreatePassword.text.toString()
        )
        jsonObject.addProperty(
            APIKeyNames.Req_new_password,
            binding.txtConfirmPassword.text.toString()
        )
        authViewModel!!.isPasswordChange(jsonObject, this)
    }

    private fun isPasswordViewAndHide1() {
        if (isCreatePasswordVisible) {
            binding.txtConfirmPassword.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            binding.imgHide1.setImageResource(R.drawable.password_hide)
            binding.imgHide1.contentDescription = getString(R.string.sc_show_password)
        } else {
            binding.txtConfirmPassword.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            binding.imgHide1.setImageResource(R.drawable.password_view)
            binding.imgHide1.contentDescription = getString(R.string.sc_hide_password)
        }
        binding.txtConfirmPassword.setSelection(binding.txtConfirmPassword.text?.length ?: 0)
        isCreatePasswordVisible = !isCreatePasswordVisible
    }


    private fun isPasswordViewAndHide() {
        if (isPasswordVisible) {
            binding.txtCreatePassword.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            binding.imgHide.setImageResource(R.drawable.password_hide)
            binding.imgHide.contentDescription = getString(R.string.sc_show_password)
        } else {
            binding.txtCreatePassword.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            binding.imgHide.setImageResource(R.drawable.password_view)
            binding.imgHide.contentDescription = getString(R.string.sc_hide_password)
        }
        binding.txtCreatePassword.setSelection(binding.txtCreatePassword.text?.length ?: 0)
        isPasswordVisible = !isPasswordVisible
    }


    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imgHide -> {
                isPasswordViewAndHide()
            }

            R.id.imgHide1 -> {
                isPasswordViewAndHide1()
            }

            R.id.rytBack -> {
                onBackPressed()
            }

            R.id.btnCreate -> {

                if (screen_type.equals("change")) {
                    if (binding.txtCreatePassword.text.toString() != "" && binding.txtConfirmPassword.text.toString() != "") {
                        isPasswordChange()
                    }
                } else {
                    if (Constant.isPasswordCreation!!) {
                        if (isPassWordNotEmpty()) {
                            isCreatePassword()
                        }
                    } else {
                        if (isPassWordNotEmpty()) {
                            isPasswordReset()
                        }
                    }
                }
            }
        }
    }

    private fun isPassWordNotEmpty(): Boolean {
        var isPassWord: Boolean
        if (binding.txtCreatePassword.text.toString() != "") {
            isPassWord = false
            if (binding.txtConfirmPassword.text.toString() != ""
            ) {
                isPassWord = false
                if (binding.txtCreatePassword.text.toString() == binding.txtConfirmPassword.text.toString()) {
                    isPassWord = true
                } else {
                    isPassWord = false
                    Toast.makeText(this, R.string.isPasswordMisMatching, Toast.LENGTH_SHORT).show()
                }
            } else {
                isPassWord = false
                Toast.makeText(this, R.string.EnterTheConformPassword, Toast.LENGTH_SHORT).show()
            }
        } else {
            isPassWord = false
            Toast.makeText(this, R.string.EnterTheNewPassword, Toast.LENGTH_SHORT).show()
        }
        return isPassWord
    }
}