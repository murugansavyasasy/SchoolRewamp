package com.vs.schoolmessenger.School.Assignment.Utils

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/**
 * Tasks & Projects colours. The API sends no colour, so a subject (or a student) always gets the same
 * pair from the design palette, picked by its name / id.
 */
object TpPalette {

    private val SUBJECT = intArrayOf(
        R.color.sc_tp_sub0, R.color.sc_tp_sub1, R.color.sc_tp_sub2, R.color.sc_tp_sub3,
        R.color.sc_tp_sub4, R.color.sc_tp_sub5, R.color.sc_tp_sub6
    )
    private val SUBJECT_BG = intArrayOf(
        R.color.sc_tp_sub0_bg, R.color.sc_tp_sub1_bg, R.color.sc_tp_sub2_bg, R.color.sc_tp_sub3_bg,
        R.color.sc_tp_sub4_bg, R.color.sc_tp_sub5_bg, R.color.sc_tp_sub6_bg
    )
    private val AVATAR = intArrayOf(
        R.color.sc_tp_av0, R.color.sc_tp_av1, R.color.sc_tp_av2, R.color.sc_tp_av3,
        R.color.sc_tp_av4, R.color.sc_tp_av5, R.color.sc_tp_av6
    )
    private val AVATAR_BG = intArrayOf(
        R.color.sc_tp_av0_bg, R.color.sc_tp_av1_bg, R.color.sc_tp_av2_bg, R.color.sc_tp_av3_bg,
        R.color.sc_tp_av4_bg, R.color.sc_tp_av5_bg, R.color.sc_tp_av6_bg
    )

    private fun slot(key: String?): Int = Math.floorMod((key ?: "").hashCode(), SUBJECT.size)

    /** (text colour, background colour) for a subject name from the report API. */
    fun subject(context: Context, subject: String?): Pair<Int, Int> = slot(subject).let {
        ContextCompat.getColor(context, SUBJECT[it]) to ContextCompat.getColor(context, SUBJECT_BG[it])
    }

    /** (text colour, background colour) for a student at [index] in the API's student list (design: AV[i % 7]). */
    fun avatarAt(context: Context, index: Int): Pair<Int, Int> = Math.floorMod(index, AVATAR.size).let {
        ContextCompat.getColor(context, AVATAR[it]) to ContextCompat.getColor(context, AVATAR_BG[it])
    }

    private fun Context.px(dp: Float) = dp * resources.displayMetrics.density

    /** Subject tab: rounded top corners only. */
    fun tab(context: Context, color: Int): Drawable = GradientDrawable().apply {
        val r = context.px(14f)
        cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        setColor(color)
    }

    /** History card: 4dp subject-coloured top edge, white body with a hairline, square top-start corner. */
    fun card(context: Context, color: Int): Drawable {
        val r = context.px(22f)
        val top = context.px(4f)
        val outer = GradientDrawable().apply {
            cornerRadii = floatArrayOf(0f, 0f, r, r, r, r, r, r)
            setColor(color)
        }
        val inner = GradientDrawable().apply {
            cornerRadii = floatArrayOf(0f, 0f, r, r - top, r, r, r, r)
            setColor(ContextCompat.getColor(context, R.color.white))
            setStroke(context.px(1f).toInt().coerceAtLeast(1), ContextCompat.getColor(context, R.color.sc_tp_card_stroke))
        }
        return LayerDrawable(arrayOf(outer, inner)).apply {
            setLayerInsetTop(1, top.toInt())
            // keep the 4dp top edge only (no side/bottom coloured rim)
        }
    }
}
