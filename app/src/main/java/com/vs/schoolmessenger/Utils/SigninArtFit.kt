package com.vs.schoolmessenger.Utils

import android.view.View
import android.view.ViewGroup
import com.vs.schoolmessenger.R

/**
 * Redesign sign-in screens: the decorative illustration sits in the flexible gap above the button.
 * Scales it down to fit that gap (anchored at its bottom) and hides it when there is too little room.
 */
fun ViewGroup.fitSigninArt() {
    addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
        val art = getChildAt(0) ?: return@addOnLayoutChangeListener
        val room = (bottom - top) - (resources.getDimension(R.dimen.sixteen))
        val needH = art.height.toFloat()
        val needW = art.width.toFloat()
        if (needH <= 0f || needW <= 0f) return@addOnLayoutChangeListener
        val scale = minOf(1f, room / needH, width / needW)
        art.pivotX = needW / 2f
        art.pivotY = needH
        art.scaleX = scale
        art.scaleY = scale
        art.visibility = if (scale < 0.55f) View.INVISIBLE else View.VISIBLE
    }
}
