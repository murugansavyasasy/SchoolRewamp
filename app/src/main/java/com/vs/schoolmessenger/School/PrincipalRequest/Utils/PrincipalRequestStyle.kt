package com.vs.schoolmessenger.School.PrincipalRequest.Utils

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestKeys as K

// Colours / icons / labels of the design, keyed by the API values.
// A new request type later = one more entry in TYPES.
object PrincipalRequestStyle {

    data class TypeStyle(
        val key: String,
        @StringRes val label: Int,
        @ColorRes val tint: Int,      // light background (icon tile, avatar, chips)
        @ColorRes val ink: Int,       // icon / type label colour
        @ColorRes val text: Int,      // text on the light background
        @DrawableRes val icon: Int,
        val isLeave: Boolean
    )

    data class StatusStyle(@ColorRes val bg: Int, @ColorRes val fg: Int, @ColorRes val dot: Int)

    data class ActionStyle(
        @StringRes val label: Int,
        @ColorRes val bg: Int,
        @ColorRes val border: Int,
        @ColorRes val text: Int,
        val order: Int
    )

    // Order here = order of the type chips
    val TYPES = listOf(
        TypeStyle(
            K.TYPE_STUDENT_LEAVE, R.string.pr_type_student_leave,
            R.color.pr_student_tint, R.color.pr_student_ink, R.color.pr_student_text,
            R.drawable.ic_pr_student, isLeave = true
        ),
        TypeStyle(
            K.TYPE_STAFF_LEAVE, R.string.pr_type_staff_leave,
            R.color.pr_staff_tint, R.color.pr_staff_ink, R.color.pr_staff_text,
            R.drawable.ic_pr_staff, isLeave = true
        ),
        TypeStyle(
            K.TYPE_PARENT_CONCERN, R.string.pr_type_parent_concern,
            R.color.pr_concern_tint, R.color.pr_concern_ink, R.color.pr_concern_text,
            R.drawable.ic_pr_concern, isLeave = false
        )
    )

    // Unknown (future) type until it is added above
    private val OTHER_TYPE = TypeStyle(
        "", R.string.pr_requests, R.color.pr_other_tint, R.color.pr_other_ink, R.color.pr_other_ink,
        R.drawable.ic_pr_tag, isLeave = false
    )

    fun type(requestType: String?): TypeStyle = TYPES.firstOrNull { it.key == requestType } ?: OTHER_TYPE

    fun status(statusKey: String?): StatusStyle = when (statusKey) {
        K.KEY_PENDING -> StatusStyle(R.color.pr_pending_bg, R.color.pr_pending_fg, R.color.pr_pending_dot)
        K.KEY_APPROVED, K.KEY_ACTION_TAKEN ->
            StatusStyle(R.color.pr_approved_bg, R.color.pr_approved_fg, R.color.pr_approved_dot)
        K.KEY_REJECTED -> StatusStyle(R.color.pr_rejected_bg, R.color.pr_rejected_fg, R.color.pr_rejected_dot)
        K.KEY_ACKNOWLEDGED -> StatusStyle(R.color.pr_ack_bg, R.color.pr_ack_fg, R.color.pr_ack_dot)
        else -> StatusStyle(R.color.pr_badge_off, R.color.pr_text_sub, R.color.pr_text_hint)
    }

    // Short pill label of the design by status_key; anything else shows the API "status" as sent
    fun statusLabel(context: Context, statusKey: String?, apiStatus: String?): String = when (statusKey) {
        K.KEY_PENDING -> context.getString(R.string.pr_status_pending)
        K.KEY_APPROVED -> context.getString(R.string.pr_status_approved)
        K.KEY_REJECTED -> context.getString(R.string.pr_status_rejected)
        K.KEY_ACKNOWLEDGED -> context.getString(R.string.pr_status_acknowledged)
        K.KEY_ACTION_TAKEN -> context.getString(R.string.pr_status_action_taken)
        else -> apiStatus.orEmpty()
    }

    fun action(action: String): ActionStyle? = when (action) {
        K.ACTION_REJECT -> ActionStyle(
            R.string.pr_action_reject, R.color.white, R.color.pr_reject_border, R.color.pr_reject_text, 0
        )
        K.ACTION_ACKNOWLEDGE -> ActionStyle(
            R.string.pr_action_acknowledge, R.color.white, R.color.pr_primary_border, R.color.pr_primary_dark, 1
        )
        K.ACTION_APPROVE -> ActionStyle(
            R.string.pr_action_approve, R.color.pr_primary, R.color.pr_primary, R.color.white, 2
        )
        K.ACTION_TAKEN -> ActionStyle(
            R.string.pr_action_take_action, R.color.pr_primary, R.color.pr_primary, R.color.white, 3
        )
        else -> null   // not handled on this screen yet
    }

    // Actions from the API "actions" array that this screen can handle, in design order
    fun sortedActions(actions: List<String>?): List<String> =
        actions.orEmpty().filter { action(it) != null }.sortedBy { action(it)!!.order }

    // ---------- drawing helpers ----------

    fun dp(context: Context, value: Float): Int = (value * context.resources.displayMetrics.density).toInt()

    fun rounded(
        context: Context, @ColorRes fill: Int, radiusDp: Float,
        @ColorRes stroke: Int? = null, strokeDp: Float = 1f
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(context, radiusDp).toFloat()
        setColor(ContextCompat.getColor(context, fill))
        if (stroke != null) setStroke(dp(context, strokeDp).coerceAtLeast(1), ContextCompat.getColor(context, stroke))
    }

    fun oval(context: Context, @ColorRes fill: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(ContextCompat.getColor(context, fill))
    }

    fun tint(view: ImageView, @ColorRes color: Int) {
        view.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(view.context, color))
    }

    fun textColor(view: TextView, @ColorRes color: Int) {
        view.setTextColor(ContextCompat.getColor(view.context, color))
    }

    // Status pill: light background + dot + label
    fun bindStatusPill(pill: TextView, dot: android.view.View, statusKey: String?, label: String, radiusDp: Float) {
        val style = status(statusKey)
        val context = pill.context
        (pill.parent as? android.view.View)?.background = rounded(context, style.bg, radiusDp)
        textColor(pill, style.fg)
        pill.text = label
        dot.background = oval(context, style.dot)
    }
}
