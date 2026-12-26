package com.vs.schoolmessenger.School.LessonPlan.LessonPlanViewSummary

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanStatus
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanViewSummaryModel.LessonPlanViewSummaryDetail
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanViewSummaryModel.LessonPlanViewSummaryItem
import com.vs.schoolmessenger.School.LessonPlan.headline
import com.vs.schoolmessenger.School.LessonPlan.status
import com.vs.schoolmessenger.School.LessonPlan.valueInWords
import com.vs.schoolmessenger.databinding.ItemLessonPlanDetailBinding
import com.vs.schoolmessenger.databinding.LessonPlanItemBinding

/** The lesson plans of a subject; each keeps its number of the whole list, also in a filter. */
class LessonPlanAdapter(
    private val onOptions: (LessonPlanViewSummaryItem, View) -> Unit
) : RecyclerView.Adapter<LessonPlanAdapter.LessonPlanHolder>() {

    private var lessonPlans = emptyList<IndexedValue<LessonPlanViewSummaryItem>>()

    @SuppressLint("NotifyDataSetChanged") // a filter changes the whole list
    fun show(lessonPlans: List<IndexedValue<LessonPlanViewSummaryItem>>) {
        this.lessonPlans = lessonPlans
        notifyDataSetChanged()
    }

    override fun getItemCount() = lessonPlans.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        LessonPlanHolder(LessonPlanItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: LessonPlanHolder, position: Int) {
        val (index, lessonPlan) = lessonPlans[position]
        holder.show(index + 1, lessonPlan, isLast = position == lessonPlans.lastIndex)
    }

    inner class LessonPlanHolder(private val view: LessonPlanItemBinding) : RecyclerView.ViewHolder(view.root) {

        private val context = view.root.context

        fun show(number: Int, lessonPlan: LessonPlanViewSummaryItem, isLast: Boolean) {
            view.lblNumber.text = number.toString()
            view.viewLine.isVisible = !isLast
            showStatus(lessonPlan.status)
            val headline = lessonPlan.headline
            view.lblTitleName.text = headline?.name
            view.lblTitle.text = valueInWords(context, headline?.value)
            view.lblTitleName.isVisible = headline != null
            view.lblTitle.isVisible = headline != null
            view.lytDetails.removeAllViews()
            lessonPlan.details.orEmpty().filter { it !== headline }.forEach(::addDetail)
            view.btnOptions.setOnClickListener { onOptions(lessonPlan, it) }
        }

        private fun showStatus(status: LessonPlanStatus?) {
            view.imgStatus.isVisible = status != null
            view.lblStatus.text = status?.let { context.getString(it.label) }
            status?.let {
                view.imgStatus.setImageResource(it.icon)
                view.imgStatus.imageTintList = tint(it.color)
                view.lblStatus.setTextColor(tint(it.color))
            }
            // Started: the number is filled in the colour of its status
            val isStarted = status == LessonPlanStatus.IN_PROGRESS || status == LessonPlanStatus.COMPLETED
            view.lblNumber.backgroundTintList = tint(if (isStarted) status.color else R.color.sc_primary_soft)
            view.lblNumber.setTextColor(tint(if (isStarted) R.color.white else R.color.sc_primary_strong))
        }

        private fun addDetail(detail: LessonPlanViewSummaryDetail) {
            val row = ItemLessonPlanDetailBinding.inflate(LayoutInflater.from(context), view.lytDetails, true)
            row.root.stackOnLargeText()
            row.lblName.text = detail.name
            row.lblValue.text = valueInWords(context, detail.value).ifEmpty { context.getString(R.string.fee_no_value) }
        }

        private fun tint(color: Int): ColorStateList? = ContextCompat.getColorStateList(context, color)
    }
}
