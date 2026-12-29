package com.vs.schoolmessenger.Parent.FeeDetails

import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.orDash
import com.vs.schoolmessenger.Parent.FeeDetails.Model.OnlinePaymentData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.databinding.AllPaymentItemBinding

/** The online payments of the child. The state of one that is not paid can be checked again. */
class OnlinePaymentAdapter(private val onCheckStatus: (OnlinePaymentData) -> Unit) :
    RecyclerView.Adapter<OnlinePaymentAdapter.PaymentHolder>() {

    private var payments = emptyList<OnlinePaymentData>()

    fun show(payments: List<OnlinePaymentData>) {
        this.payments = payments
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = payments.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PaymentHolder {
        val binding = AllPaymentItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.lytPayment.stackOnLargeText()
        if (parent.context.isLargeText) binding.lytAmount.gravity = Gravity.START
        binding.btnCheckStatus.showStartIcon(R.drawable.ic_sc_arrows_clockwise_bold)
        return PaymentHolder(binding)
    }

    override fun onBindViewHolder(holder: PaymentHolder, position: Int) = holder.bind(payments[position])

    inner class PaymentHolder(private val binding: AllPaymentItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(payment: OnlinePaymentData) = with(binding) {
            val context = root.context
            val isPaid = payment.order_status == PAID
            lblOrder.text = payment.order_id.orDash()
            lblAmount.text = leftToRight(payment.total_amount).orDash()
            lblCreated.text = context.dayAndTime(payment.created_on)
            tagStatus.root.showTag(payment.order_status, if (isPaid) FeeState.GOOD else FeeState.BAD)

            val updatedOn = payment.order_status_update_on
            lblUpdated.isVisible = !updatedOn.isNullOrBlank() && updatedOn != payment.created_on
            lblUpdated.text =
                TextUtils.concat(context.getString(R.string.last_updated_on), " : ", context.dayAndTime(updatedOn))
            btnCheckStatus.isVisible = !isPaid
            btnCheckStatus.setOnClickListener { onCheckStatus(payment) }
        }
    }

    private companion object {
        const val PAID = "PAID"
    }
}
