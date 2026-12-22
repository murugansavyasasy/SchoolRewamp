package com.vs.schoolmessenger.School.Assignment.Utils

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.R
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Tasks & Projects: selected-student avatars, the send confirmation and the success popup
 * (design Tasks-Students / Tasks-Confirm / Tasks-Success). Every text comes from the student list API,
 * the task the teacher typed on the form, or the send API's message.
 */
object TpSendPopups {

    private const val STACK_MAX = 3
    private const val CHIP_STACK_MAX = 1 // the 140dp chip keeps room for its text

    private fun Activity.dp(v: Float) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics
    )

    fun initial(student: NameAndIds): String =
        student.name.trim().firstOrNull()?.uppercase() ?: "?"

    /** Paints a round initial avatar (palette slot of the student) with an optional white ring. */
    fun paintAvatar(view: TextView, slot: Int, ringDp: Float) {
        val ctx = view.context
        val (fg, bg) = TpPalette.avatarAt(ctx, slot)
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(bg)
            if (ringDp > 0f) setStroke(
                TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, ringDp, ctx.resources.displayMetrics).toInt(),
                Color.WHITE
            )
        }
        view.setTextColor(fg)
    }

    /** Overlapping avatars of the first three picks and a "+n" circle for the rest. */
    fun fillStack(
        activity: Activity, container: LinearLayout, picks: List<NameAndIds>,
        slotOf: (NameAndIds) -> Int, sizeDp: Float, textSp: Float, max: Int = STACK_MAX
    ) {
        container.removeAllViews()
        val size = activity.dp(sizeDp).toInt()
        val overlap = activity.dp(6f).toInt()
        val bold = ResourcesCompat.getFont(activity, R.font.anek_latin_bold)
        fun circle(index: Int) = TextView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                if (index > 0) marginStart = -overlap
            }
            gravity = Gravity.CENTER
            typeface = bold
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp)
            includeFontPadding = false
        }
        picks.take(max).forEachIndexed { i, s ->
            container.addView(circle(i).apply {
                text = initial(s)
                paintAvatar(this, slotOf(s), 2.5f)
            })
        }
        if (picks.size > max) {
            container.addView(circle(max).apply {
                text = "+${picks.size - max}"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setTextColor(ContextCompat.getColor(activity, R.color.sc_ink))
                background = ContextCompat.getDrawable(activity, R.drawable.sc_tp_more_pill)
            })
        }
    }

    private fun dialog(activity: Activity, layout: Int): Pair<Dialog, android.view.View> {
        val view = LayoutInflater.from(activity).inflate(layout, null)
        val dialog = Dialog(activity).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(view)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            window?.setDimAmount(0.56f)
        }
        return dialog to view
    }

    /** "15 Dec" from the form's submission date (dd-MM-yyyy, as sent to the API). */
    private fun shortDate(date: String?): String {
        if (date.isNullOrBlank()) return ""
        val parsed = listOf("dd-MM-yyyy", "dd MMM yyyy").firstNotNullOfOrNull { p ->
            runCatching { SimpleDateFormat(p, Locale.ENGLISH).apply { isLenient = false }.parse(date) }.getOrNull()
        } ?: return date
        return SimpleDateFormat("d MMM", Locale.getDefault()).format(parsed)
    }

    /**
     * @param taskTitle / deadline the task typed on the form (AssignmentSendingData).
     * @param note academic-year note or "Are you sure you want to send?" (same text as before).
     */
    fun showConfirm(
        activity: Activity, picks: List<NameAndIds>, slotOf: (NameAndIds) -> Int,
        taskTitle: String?, deadline: String?, note: String, onYes: () -> Unit
    ) {
        val (dialog, v) = dialog(activity, R.layout.tp_confirm_popup)
        v.findViewById<TextView>(R.id.lblTpNoteTitle).text = taskTitle.orEmpty()
        val date = shortDate(deadline)
        v.findViewById<TextView>(R.id.lblTpNoteDate).text = date
        v.findViewById<android.view.View>(R.id.lnrTpNoteDate).visibility =
            if (date.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE

        fillStack(activity, v.findViewById(R.id.lnrTpChipStack), picks, slotOf, 32f, 13f, CHIP_STACK_MAX)
        val one = picks.size == 1
        v.findViewById<TextView>(R.id.lblTpChipName).text = if (one) picks[0].name
        else activity.resources.getQuantityString(R.plurals.sc_tp_students_count, picks.size, picks.size)
        v.findViewById<TextView>(R.id.lblTpChipSub).text =
            if (one) picks[0].admission_no else activity.getString(R.string.sc_tp_selected)

        val target = activity.getString(R.string.sc_tp_target_students, picks.size)
        v.findViewById<TextView>(R.id.lblTpConfirmBody).text = SpannableStringBuilder().apply {
            append(activity.getString(R.string.sc_tp_selected_target)).append(' ')
            val s = length
            append(target)
            setSpan(StyleSpan(Typeface.BOLD), s, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            append('\n')
            val n = length
            append(note)
            setSpan(
                ForegroundColorSpan(ContextCompat.getColor(activity, R.color.sc_ink_secondary)),
                n, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        v.findViewById<TextView>(R.id.btnTpCancel).setOnClickListener { dialog.dismiss() }
        v.findViewById<TextView>(R.id.btnTpYes).setOnClickListener {
            dialog.dismiss()
            onYes()
        }
        dialog.show()
    }

    /** @param message the send API's message. */
    fun showSuccess(
        activity: Activity, picks: List<NameAndIds>, slotOf: (NameAndIds) -> Int,
        message: String?, onOk: () -> Unit
    ) {
        val (dialog, v) = dialog(activity, R.layout.tp_success_popup)
        dialog.setCancelable(false)
        val avatar = v.findViewById<TextView>(R.id.lblTpSuccessAvatar)
        picks.firstOrNull()?.let {
            avatar.text = initial(it)
            paintAvatar(avatar, slotOf(it), 0f)
        }
        v.findViewById<TextView>(R.id.lblTpSuccessMore).apply {
            visibility = if (picks.size > 1) android.view.View.VISIBLE else android.view.View.GONE
            text = "+${picks.size - 1}"
        }
        v.findViewById<TextView>(R.id.lblTpSuccessMessage).text = message.orEmpty()
        v.findViewById<TextView>(R.id.btnTpSuccessOk).setOnClickListener {
            dialog.dismiss()
            onOk()
        }
        dialog.show()
    }
}
