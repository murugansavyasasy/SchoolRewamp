package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.content.Intent
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFileType
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewOptionalParams
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Certificates.OneViewCertificateYearAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Certificates.OneViewCertificateItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Certificates.OneViewCertificateYearGroup
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Certificates.OneViewCertificatesData
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.StudentOneViewCertificatesBinding

/**
 * Student One View → Certificates. One API (reporting URL, access token, required params only):
 * GET api/student-one-view-report/certificates → summary card + certificates grouped by year.
 *
 * The eye icon opens the certificate in the common FilesViewActivity (one file, index 0).
 * Nothing in the existing CertificateRequest flow is used or changed.
 */
class StudentOneViewCertificates : BaseActivity<StudentOneViewCertificatesBinding>() {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_SUBTITLE = "student_subtitle"   // "Name · Class – Section"
    }

    override fun getViewBinding(): StudentOneViewCertificatesBinding {
        return StudentOneViewCertificatesBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""
    private var studentId = -1
    private var academicYearId = -1
    private var optionalParams = OneViewOptionalParams.NONE   // is_older_details from One View / StudentReport

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        isAccessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
        studentId = intent.getIntExtra(EXTRA_STUDENT_ID, -1)
        academicYearId = intent.getIntExtra(EXTRA_ACADEMIC_YEAR_ID, -1)
        optionalParams = OneViewOptionalParams.fromIntent(intent)

        // Toolbar: "Certificates" + "Name · Class – Section"
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.one_view_certificates)
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        binding.toolbarLayout.lblSchoolName.text = subtitle
        binding.toolbarLayout.lblSchoolName.visibility =
            if (subtitle.isBlank()) View.GONE else View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.rcyCertificateYears.layoutManager = LinearLayoutManager(this)

        appViewModel!!.oneViewCertificates?.observe(this) { response ->
            Constant.hideLoading(this)
            val data = response?.data?.firstOrNull()
            when {
                response == null ->
                    showError(getString(R.string.something_went_wrong_please_try_again_later))

                !response.status || data == null ->
                    showError(response.message ?: getString(R.string.no_data_found))

                data.certificates.isNullOrEmpty() ->
                    showError(response.message ?: getString(R.string.no_data_found))

                else -> bindCertificates(data)
            }
        }

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        Constant.showLoading(this)
        appViewModel!!.getOneViewCertificates(isAccessToken, studentId, academicYearId, optionalParams.isOlderDetails, this)
    }

    private fun bindCertificates(data: OneViewCertificatesData) {
        val certificates = data.certificates.orEmpty()
        binding.lytNoData.visibility = View.GONE
        binding.svContent.visibility = View.VISIBLE

        // Summary: total + "certificate(s) issued" + one chip per certificate name
        val total = data.count?.trim()?.takeIf { it.isNotEmpty() } ?: certificates.size.toString()
        binding.lblTotalCount.text = total
        binding.lblTotalLabel.text = getString(
            if (total == "1") R.string.one_view_cert_issued_one else R.string.one_view_cert_issued_many
        )

        binding.flexCertificateTypes.removeAllViews()
        val inflater = LayoutInflater.from(this)
        certificates.mapNotNull { it.certificate_name?.trim()?.takeIf { name -> name.isNotEmpty() } }
            .groupingBy { it }.eachCount()
            .forEach { (name, count) ->
                val chip = inflater.inflate(
                    R.layout.item_one_view_type_chip, binding.flexCertificateTypes, false
                ) as TextView
                chip.text = "$name × $count"
                binding.flexCertificateTypes.addView(chip)
            }
        binding.flexCertificateTypes.visibility =
            if (binding.flexCertificateTypes.childCount == 0) View.GONE else View.VISIBLE

        // Groups by the year in created_date (DD/MM/YYYY), keeping API order.
        val noDate = getString(R.string.one_view_cert_no_date)
        val groups = certificates
            .groupBy { cert ->
                cert.created_date?.trim()?.split("/")?.getOrNull(2)?.takeIf { it.isNotBlank() } ?: noDate
            }
            .map { (year, items) -> OneViewCertificateYearGroup(year, items) }

        binding.rcyCertificateYears.adapter =
            OneViewCertificateYearAdapter(groups) { certificate -> openCertificate(certificate) }
    }

    /**
     * Eye icon → common FilesViewActivity with this one certificate (index 0).
     *  - path ← certificate_url
     *  - type ← certificate_format_type via OneViewFileType (not sent / unknown → PDF).
     */
    private fun openCertificate(certificate: OneViewCertificateItem) {
        val url = certificate.certificate_url?.trim().orEmpty()
        if (url.isEmpty()) return

        val type = OneViewFileType.resolve(certificate.certificate_format_type)

        Constant.commonFileList.clear()
        Constant.commonFileList.add(CommonFileData(type = type, path = url))
        Constant.selectedFileIndex = 0
        Log.d("OneViewCertificate", "Opening $type: $url")
        startActivity(Intent(this, FilesViewActivity::class.java))
    }

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        OneViewEmptyState.show(binding.emptyState, R.drawable.art_sr_certificates, message)
    }
}
