package com.vs.schoolmessenger.Utils

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** Configures the reusable illustration (layout_sc_spot_art): front-card icon and well colour, badge
 *  icon, and an optional title shown in place of the placeholder bar. */
object SpotArt {
    fun bind(
        art: View,
        @DrawableRes cardIcon: Int,
        @ColorRes wellColor: Int,
        @DrawableRes badgeIcon: Int,
        title: String? = null
    ) {
        art.findViewById<ImageView>(R.id.imgSpotIcon).apply {
            setImageResource(cardIcon)
            backgroundTintList = ContextCompat.getColorStateList(context, wellColor)
        }
        art.findViewById<ImageView>(R.id.imgSpotBadge).setImageResource(badgeIcon)
        val lblTitle = art.findViewById<TextView>(R.id.lblSpotTitle)
        val bar = art.findViewById<View>(R.id.viewSpotTitleBar)
        if (title.isNullOrBlank()) {
            lblTitle.visibility = View.GONE
            bar.visibility = View.VISIBLE
        } else {
            lblTitle.text = title
            lblTitle.visibility = View.VISIBLE
            bar.visibility = View.GONE
        }
    }
}
