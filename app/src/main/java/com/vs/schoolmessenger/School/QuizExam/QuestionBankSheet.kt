package com.vs.schoolmessenger.School.QuizExam

import android.app.Activity
import android.app.Dialog
import android.widget.Toast
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.School.QuizExam.Adapter.AddQuestion.PickQuestionAdapter
import com.vs.schoolmessenger.School.QuizExam.Model.PickFromQuestionBank.GetPickFromQBankData
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.databinding.PickQuestionFromQbankBinding

/** The sheet to choose questions of the question bank. */
object QuestionBankSheet {

    /** [chosen] are the bank questions the quiz already has, [room] is how many it can hold. */
    fun show(
        activity: Activity, bank: List<GetPickFromQBankData>, chosen: Set<String>, room: Int,
        onImport: (Set<String>) -> Unit
    ) {
        val dialog = Dialog(activity, R.style.ScPickerSheet)
        val sheet = PickQuestionFromQbankBinding.inflate(activity.layoutInflater)
        lateinit var adapter: PickQuestionAdapter
        adapter = PickQuestionAdapter(bank, chosen) { sheet.chkAll.isChecked = adapter.isAllChosen }
        sheet.rcyBank.adapter = adapter
        sheet.chkAll.isChecked = adapter.isAllChosen
        sheet.chkAll.setOnClickListener {
            if (sheet.chkAll.isChecked && bank.size > room) {
                sheet.chkAll.isChecked = false
                showLimit(activity)
            } else {
                adapter.chooseAll(sheet.chkAll.isChecked)
            }
        }
        sheet.btnClose.setOnClickListener { dialog.dismiss() }
        sheet.btnImport.setOnClickListener {
            when {
                adapter.chosen.isEmpty() -> Toast.makeText(
                    activity, R.string.please_select_at_least_one_question_from_question_bank, Toast.LENGTH_SHORT
                ).show()

                adapter.chosen.size > room -> showLimit(activity)
                else -> {
                    dialog.dismiss()
                    onImport(adapter.chosen)
                }
            }
        }
        dialog.showAsScSheet(activity, sheet.root)
    }

    fun showLimit(activity: Activity) = PtmPopups.message(
        activity, activity.getString(R.string.alert), activity.getString(R.string.question_limit_reached)
    )
}
