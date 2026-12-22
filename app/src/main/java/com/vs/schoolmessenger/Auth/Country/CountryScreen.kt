package com.vs.schoolmessenger.Auth.Country

import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import androidx.core.content.ContextCompat
import android.text.style.UnderlineSpan
import android.text.style.ForegroundColorSpan
import android.text.Spanned
import android.text.SpannableString
import android.util.Log
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.MobileNumber
import com.vs.schoolmessenger.Auth.TermsConditions.TermsAndConditions
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.Auth
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.ToastManager
import com.vs.schoolmessenger.databinding.CountryListScreenBinding
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard

class CountryScreen : BaseActivity<CountryListScreenBinding>(), View.OnClickListener,
    CountryClickListener {

    override fun getViewBinding(): CountryListScreenBinding {
        return CountryListScreenBinding.inflate(layoutInflater)
    }

    var authViewModel: Auth? = null
    private var isAgree = false
    var isCountrySelected: Boolean? = false

    private lateinit var mAdapter: CountryListAdapter


    override fun setupViews() {
        super.setupViews()
        // keyboard: content stays above it (edge-to-edge); while searching, the terms / Continue panel steps
        // aside so the country results keep the space on short phones
        keepContentAboveKeyboard { shown -> binding.lnrNext.visibility = if (shown) View.GONE else View.VISIBLE }
        binding.rytBack.setOnClickListener(this)
        binding.btnContinue.setOnClickListener(this)
        isToolBarPrimaryTheme1(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        binding.termsCheckbox.buttonTintList = null
        // Redesign: white header, so dark status-bar icons
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true


        Log.d("CountryScreen", "onCreate triggered")

        authViewModel = ViewModelProvider(this).get(Auth::class.java)
        authViewModel!!.init()

        colorTermsLink()
        binding.lblTermsConditions.setOnClickListener {
            val intent = Intent(this, TermsAndConditions::class.java)
            intent.putExtra("screen_name", "isTerms")
            startActivity(intent)
        }

        binding.termsCheckbox.setOnCheckedChangeListener { _, isChecked ->
            isAgree = isChecked
        }


        isCountry()

        authViewModel!!.isCountryList?.observe(this) { response ->
            Constant.hideLoading(this)
            if (response != null && response.status) {
                loadCountry(response.data)
            } else {
                // The API's own message when it sends one, otherwise the common fallback text
                Constant.showErrorAlert(
                    this,
                    getString(R.string.Oops),
                    response?.message?.takeIf { it.isNotBlank() }
                        ?: getString(R.string.something_went_wrong_please_try_again_later)
                )
            }
        }


        binding.txtCountry.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                if (::mAdapter.isInitialized) {
                    mAdapter.filter(s.toString())
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun loadCountry(countryList: List<Country>) {
        val updatedList = countryList.toMutableList()
        binding.rytSearch.visibility = if (updatedList.isNotEmpty()) View.VISIBLE else View.GONE

        if (updatedList.size >= 3) {
            updatedList.add(3.coerceAtMost(updatedList.size), CountryListAdapter.ALL_COUNTRIES_HEADER)
        }

        mAdapter = CountryListAdapter(this, updatedList, this) { selectedCountry ->
            isCountrySelected = true
            Constant.country_details = selectedCountry
        }
        // Redesign: top-country tiles 3 per row, every other row full width
        binding.recycleCountry.layoutManager = GridLayoutManager(this, 3).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int =
                    if (mAdapter.getItemViewType(position) == CountryListAdapter.VIEW_TYPE_TILE) 1 else 3
            }
        }
        binding.recycleCountry.adapter = mAdapter
        if (binding.recycleCountry.itemDecorationCount == 0) {
            binding.recycleCountry.addItemDecoration(AllCountriesCardDecoration(this) { mAdapter.isCardRow(it) })
        }

        // re-apply restored/typed search text
        val query = binding.txtCountry.text?.toString().orEmpty()
        if (query.isNotEmpty()) mAdapter.filter(query)
    }

    // Design: "I agree to the" in ink, "Terms and Conditions" (the <u> part of the string) in the strong brand shade
    private fun colorTermsLink() {
        val text = binding.lblTermsText.text as? Spanned ?: return
        val link = text.getSpans(0, text.length, UnderlineSpan::class.java).firstOrNull() ?: return
        val styled = SpannableString(text)
        styled.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color.sc_primary_strong)),
            text.getSpanStart(link), text.getSpanEnd(link), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        binding.lblTermsText.setTextColor(ContextCompat.getColor(this, R.color.sc_ink))
        binding.lblTermsText.text = styled
    }

    private fun isCountry() {
        Constant.showLoading(this)
        authViewModel!!.isCountryList()
    }


    override fun onClick(v: View?) {
        when (v?.id) {

            R.id.btnContinue -> {
                if (isCountrySelected == true) {
                    if (isAgree) {
                        ToastManager.cancelToast()
                        SharedPreference.putCountryId(
                            this,
                            Constant.country_details!!.id
                        )
                        SharedPreference.putBaseUrl(this, Constant.country_details!!.base_url)
                        SharedPreference.putReportingUrl(
                            this,
                            Constant.country_details!!.reporting_url
                        )
                        val intent = Intent(this@CountryScreen, MobileNumber::class.java)
                        startActivity(intent)
                    } else {
                        ToastManager.showToast(this, R.string.AgreeTermsConditions)
                    }
                } else {
                    ToastManager.showToast(this, R.string.lblChoosecountry)
                }
            }

            R.id.rytBack -> {
                onBackPressed()
            }

        }
    }

    override fun onItemClick(data: Country) {

    }

    override fun onEmptyStateChanged(isEmpty: Boolean) {
        if (isEmpty) {
            binding.lytList.visibility = View.VISIBLE
            binding.recycleCountry.visibility = View.GONE
            binding.lblPopular.visibility = View.GONE
            binding.txtNoData.text = getString(R.string.no_country_found)
        } else {
            binding.recycleCountry.visibility = View.VISIBLE
            binding.lblPopular.visibility = View.VISIBLE
            binding.lytList.visibility = View.GONE
        }
    }
}