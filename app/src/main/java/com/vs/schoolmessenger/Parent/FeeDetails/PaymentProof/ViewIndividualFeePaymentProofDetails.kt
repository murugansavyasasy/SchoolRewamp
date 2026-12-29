package com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof

import android.content.Intent
import android.content.res.ColorStateList
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.view.isVisible
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.orDash
import com.vs.schoolmessenger.Parent.FeeDetails.FeeState
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.Adapter.FeeAdapter
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.FeeBreakDownCustom.FeeItemMapper
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofDataModel.PaymentDetails
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.ProofDetails
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.ProofUploaded
import com.vs.schoolmessenger.Parent.FeeDetails.dayAndTime
import com.vs.schoolmessenger.Parent.FeeDetails.showProofStatus
import com.vs.schoolmessenger.Parent.FeeDetails.showTag
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.eventLook
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.addFact
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.PaymentProofFileItemBinding
import com.vs.schoolmessenger.databinding.PaymentProofTransactionReceiptItemBinding
import com.vs.schoolmessenger.databinding.ViewIndividualFeePaymentProofDetailsBinding

/** One payment proof: its amounts, the fees it pays, how the school checked it, and its files. */
class ViewIndividualFeePaymentProofDetails : BaseActivity<ViewIndividualFeePaymentProofDetailsBinding>() {

    override fun getViewBinding(): ViewIndividualFeePaymentProofDetailsBinding =
        ViewIndividualFeePaymentProofDetailsBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.payment_proof))
        val proof = IntentCompat.getParcelableExtra(intent, EXTRA_PROOF, PaymentDetails::class.java)
        binding.scrollProof.isVisible = proof != null
        if (proof == null) {
            binding.lytEmpty.showSign(getString(R.string.no_data_found))
            return
        }
        showAmounts(proof)
        showBreakdown(proof)
        showValidation(proof)
        showFiles(proof.proof_uploaded.orEmpty())
        showTransactions(proof.proof_details.orEmpty())
    }

    private fun showAmounts(proof: PaymentDetails) {
        binding.lytTotal.stackOnLargeText()
        binding.lblTotal.text = leftToRight(proof.total_amount).orDash()
        binding.tagStatus.root.showProofStatus(proof.is_payment_validated)
        binding.lytAmounts.addFact(getString(R.string.user_entered), leftToRight(proof.user_enter_amount).orDash())
        binding.lytAmounts.addFact(
            getString(R.string.proof_detected_amount), leftToRight(proof.ai_detected_amount).orDash()
        )
    }

    private fun showBreakdown(proof: PaymentDetails) {
        val sections = proof.fee_details?.let(FeeItemMapper(this)::sections).orEmpty()
        binding.lytBreakdown.isVisible = sections.isNotEmpty()
        binding.rvBreakdown.itemAnimator = null
        binding.rvBreakdown.adapter = FeeAdapter(sections)
    }

    private fun showValidation(proof: PaymentDetails) = with(binding.lytValidation) {
        addFactIfSent(R.string.validated_by, proof.validated_by)
        addFactIfSent(R.string.validated_on, dayAndTime(proof.validated_on))
        addFactIfSent(R.string.payment_id, leftToRight(proof.payment_id))
        addFactIfSent(R.string.created_on, dayAndTime(proof.created_on))
        addFactIfSent(R.string.remarks, proof.remarks)
    }

    private fun showFiles(files: List<ProofUploaded>) {
        binding.lblNoFiles.isVisible = files.isEmpty()
        files.forEachIndexed { index, file ->
            val row = PaymentProofFileItemBinding.inflate(layoutInflater, binding.lytFiles, true)
            val look = NoticeBoardUi.fileType(file.type).eventLook
            row.imgFile.setImageResource(look.icon)
            row.imgFile.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, look.tint))
            row.lblFile.text = file.original_file_name.takeUnless { it.isNullOrBlank() }
                ?: file.url.orEmpty().substringAfterLast('/')
            row.root.setOnClickListener { openFile(files, index) }
        }
    }

    private fun openFile(files: List<ProofUploaded>, index: Int) {
        Constant.commonFileList.clear()
        files.mapTo(Constant.commonFileList) {
            CommonFileData(
                type = it.type.orEmpty(), path = it.url.orEmpty(),
                file_name = it.file_name, original_file_name = it.original_file_name
            )
        }
        Constant.selectedFileIndex = index
        startActivity(Intent(this, FilesViewActivity::class.java))
    }

    /** What the server read in the files. */
    private fun showTransactions(transactions: List<ProofDetails>) {
        val title = "${getString(R.string.transaction)} ${getString(R.string.details)}"
        binding.lblTransactions.text =
            if (transactions.isEmpty()) title else getString(R.string.sc_lp_status_count, title, transactions.size)
        binding.lblNoTransactions.isVisible = transactions.isEmpty()
        transactions.forEach(::addTransaction)
    }

    private fun addTransaction(transaction: ProofDetails) {
        val card = PaymentProofTransactionReceiptItemBinding.inflate(layoutInflater, binding.lytTransactions, true)
        card.lytTitle.stackOnLargeText()
        val paidWith = joinWithLine(listOf(transaction.upi_provider, transaction.bank_name))
        card.lblPaidWith.text = paidWith.ifEmpty { transaction.payment_method.orDash() }
        card.lblMethod.showOrHide(transaction.payment_method.takeIf { paidWith.isNotEmpty() })

        val state = when (transaction.payment_status.orEmpty().lowercase()) {
            "success" -> FeeState.GOOD
            "failed", "unknown" -> FeeState.BAD
            else -> FeeState.WAITING
        }
        card.tagStatus.root.showTag(transaction.payment_status, state)
        card.lblFailure.isVisible = state != FeeState.GOOD && !transaction.failure_reason.isNullOrBlank()
        card.lblFailure.text =
            getString(R.string.sc_ex_fact, getString(R.string.failed_reason), transaction.failure_reason.orEmpty())

        with(card.lytFacts) {
            addFactIfSent(R.string.amount, leftToRight(transaction.paid_amount))
            addFactIfSent(R.string.date, leftToRight(transaction.receipt_date))
            addFactIfSent(R.string.time, leftToRight(transaction.receipt_time))
            addFactIfSent(R.string.transaction_id, leftToRight(transaction.transaction_id))
            addFactIfSent(R.string.ref_number, leftToRight(transaction.reference_number))
            addFactIfSent(R.string.payer, transaction.payer_name)
            addFactIfSent(R.string.payee, transaction.payee_name)
        }
    }

    private fun LinearLayout.addFactIfSent(name: Int, value: CharSequence?) {
        if (!value.isNullOrBlank()) addFact(context.getString(name), value)
    }

    companion object {
        const val EXTRA_PROOF = "individual_fee_payment_proof_details"
    }
}
