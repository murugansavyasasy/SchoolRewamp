package com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.orDash
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofDataModel.PaymentDetails
import com.vs.schoolmessenger.Parent.FeeDetails.dayAndTime
import com.vs.schoolmessenger.Parent.FeeDetails.showProofStatus
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ItemPaymentProofBinding

/** The payment proofs that are sent for the child. */
class PaymentProofAdapter(private val onOpen: (PaymentDetails) -> Unit) :
    RecyclerView.Adapter<PaymentProofAdapter.ProofHolder>() {

    private var proofs = emptyList<PaymentDetails>()

    fun show(proofs: List<PaymentDetails>) {
        this.proofs = proofs
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = proofs.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProofHolder {
        val binding = ItemPaymentProofBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.lytTexts.stackOnLargeText()
        return ProofHolder(binding)
    }

    override fun onBindViewHolder(holder: ProofHolder, position: Int) = holder.bind(proofs[position])

    inner class ProofHolder(private val binding: ItemPaymentProofBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(proof: PaymentDetails) = with(binding) {
            val context = root.context
            val files = proof.proof_uploaded.orEmpty().size
            lblAmount.text = leftToRight(proof.user_enter_amount).orDash()
            lblCreated.text = context.dayAndTime(proof.created_on)
            lblFiles.text = "$files ${context.getString(if (files == 1) R.string.proof else R.string.proofs)}"
            tagStatus.root.showProofStatus(proof.is_payment_validated)
            root.setOnClickListener { onOpen(proof) }
        }
    }
}
