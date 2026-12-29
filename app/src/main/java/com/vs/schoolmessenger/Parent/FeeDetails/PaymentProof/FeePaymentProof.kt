package com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof

import android.content.Intent
import android.view.View
import androidx.annotation.StringRes
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.Adapter.PaymentProofAdapter
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofDataModel.PaymentDetails
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.FeePaymentProofBinding
import com.vs.schoolmessenger.databinding.ItemLessonPlanStatusBinding

/** The payment proofs that are sent for the child, by what the school decided about them. */
class FeePaymentProof : BaseActivity<FeePaymentProofBinding>() {

    override fun getViewBinding(): FeePaymentProofBinding = FeePaymentProofBinding.inflate(layoutInflater)

    /** [value] is how the API spells it, null for all. */
    private enum class Status(@StringRes val label: Int, val value: String?) {
        ALL(R.string.all, null),
        PENDING(R.string.pending, "pending"),
        REJECTED(R.string.rejected, "rejected"),
        APPROVED(R.string.approved, "approved")
    }

    private var appViewModel: App? = null
    private var proofs = emptyList<PaymentDetails>()
    private var status = Status.ALL
    private val proofAdapter = PaymentProofAdapter(::openProof)

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.payment_proof))
        keepContentAboveKeyboard()
        setupSearch()
        binding.rvPaymentProof.adapter = proofAdapter

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isPaymentProof?.observe(this, ::onProofsLoaded)
        }
        loadProofs()
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_fee_search_proofs)
        button.isVisible = false
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_fee_search_proofs)
        binding.search.edtSearch.doAfterTextChanged { if (proofs.isNotEmpty()) showProofs() }
    }

    private fun loadProofs() {
        showOnly(null)
        Constant.showLoading(this)
        val accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel?.isPaymentProof(accessToken, SharedPreference.getCountryId(this).toString(), this)
    }

    private fun onProofsLoaded(answer: PaymentProofResponse?) {
        Constant.hideLoading(this)
        proofs = answer?.takeIf { it.status == true }?.data?.firstOrNull()?.payment_details.orEmpty()
        binding.toolbarLayout.imgSearchToolBar.isVisible = proofs.isNotEmpty()
        binding.scrollStatus.isVisible = proofs.isNotEmpty()
        when {
            proofs.isNotEmpty() -> {
                showStatuses()
                showProofs()
            }

            answer != null -> {
                val message = answer.message.takeUnless { it.isNullOrBlank() || answer.status == true }
                showNothing(message ?: getString(R.string.no_data_found))
            }

            else -> {
                showOnly(binding.lytEmpty.root)
                binding.lytEmpty.showSign(
                    getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadProofs
                )
            }
        }
    }

    /** All and each status, with its number of proofs. */
    private fun showStatuses() {
        binding.lytStatus.removeAllViews()
        Status.values().forEach { item ->
            val chip = ItemLessonPlanStatusBinding.inflate(layoutInflater, binding.lytStatus, true).root
            chip.text = getString(R.string.sc_lp_status_count, getString(item.label), proofs.count { it.has(item) })
            chip.tag = item
            chip.isSelected = item == status
            chip.setOnClickListener { choose(item) }
        }
    }

    private fun choose(chosen: Status) {
        status = chosen
        binding.lytStatus.children.forEach { it.isSelected = it.tag == chosen }
        showProofs()
        binding.rvPaymentProof.scrollToPosition(0)
    }

    /** A proof the school has not looked at yet is pending. */
    private fun PaymentDetails.has(status: Status): Boolean {
        val own = is_payment_validated.orEmpty().trim().ifEmpty { Status.PENDING.value }
        return status.value == null || status.value.equals(own, ignoreCase = true)
    }

    /** The proofs with the chosen status that fit the search. */
    private fun showProofs() {
        val query = binding.search.edtSearch.text.trim()
        val found = proofs.filter { proof ->
            val texts = listOf(
                proof.user_enter_amount, proof.ai_detected_amount, proof.total_amount,
                proof.created_on, proof.is_payment_validated
            )
            proof.has(status) && (query.isEmpty() || texts.any { it.orEmpty().contains(query, ignoreCase = true) })
        }
        proofAdapter.show(found)
        if (found.isNotEmpty()) showOnly(binding.rvPaymentProof) else showNothing(getString(R.string.no_data_found))
    }

    private fun showNothing(message: String) {
        binding.lytNothing.lblNothing.text = message
        binding.lytNothing.ghostRows.show(GhostRows.PAGES)
        showOnly(binding.lytNothing.root)
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvPaymentProof, binding.lytNothing.root, binding.lytEmpty.root)
            .forEach { it.isVisible = it === part }
    }

    private fun openProof(proof: PaymentDetails) {
        startActivity(
            Intent(this, ViewIndividualFeePaymentProofDetails::class.java)
                .putExtra(ViewIndividualFeePaymentProofDetails.EXTRA_PROOF, proof)
        )
    }
}
