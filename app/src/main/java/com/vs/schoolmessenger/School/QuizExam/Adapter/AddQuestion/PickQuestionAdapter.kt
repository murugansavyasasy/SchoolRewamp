package com.vs.schoolmessenger.School.QuizExam.Adapter.AddQuestion

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LessonPlan.filledIn
import com.vs.schoolmessenger.School.QuizExam.Model.PickFromQuestionBank.GetPickFromQBankData
import com.vs.schoolmessenger.School.QuizExam.optionLetter
import com.vs.schoolmessenger.databinding.ItemQuizBankQuestionBinding

/** The questions of the question bank; [chosen] starts with the ones that are already in the quiz. */
class PickQuestionAdapter(
    private val bank: List<GetPickFromQBankData>, chosen: Set<String>, private val onChanged: () -> Unit
) : RecyclerView.Adapter<PickQuestionAdapter.QuestionHolder>() {

    private val ids = bank.mapNotNull { it.id }.toSet()
    private val picked = chosen.toMutableSet()

    val chosen: Set<String> get() = picked
    val isAllChosen get() = picked.containsAll(ids)

    fun chooseAll(isChosen: Boolean) {
        if (isChosen) picked += ids else picked.clear()
        notifyItemRangeChanged(0, bank.size)
        onChanged()
    }

    override fun getItemCount() = bank.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = QuestionHolder(
        ItemQuizBankQuestionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: QuestionHolder, position: Int) = holder.bind(bank[position])

    inner class QuestionHolder(private val view: ItemQuizBankQuestionBinding) : RecyclerView.ViewHolder(view.root) {

        fun bind(question: GetPickFromQBankData) {
            view.lblChapter.text = question.chapter
            view.lblChapter.isVisible = filledIn(question.chapter) != null
            view.lblQuestion.text = question.question
            view.lblOptions.text = with(question) { listOf(a_option, b_option, c_option, d_option) }
                .mapIndexed { index, option -> "${optionLetter(index)}. ${option.orEmpty()}" }.joinToString("\n")
            view.lblMark.text = "${view.root.context.getString(R.string.mark)} : ${question.mark}"
            view.chkQuestion.isChecked = question.id in picked
            view.root.setOnClickListener { toggle(question.id) }
        }

        private fun toggle(id: String?) {
            if (id == null) return
            if (!picked.add(id)) picked.remove(id)
            view.chkQuestion.isChecked = id in picked
            onChanged()
        }
    }
}
