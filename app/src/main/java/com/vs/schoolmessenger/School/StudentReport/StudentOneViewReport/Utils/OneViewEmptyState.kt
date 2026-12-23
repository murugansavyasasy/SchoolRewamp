package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.view.View
import androidx.annotation.DrawableRes
import com.vs.schoolmessenger.databinding.LayoutOneViewEmptyPageBinding
import com.vs.schoolmessenger.databinding.LayoutOneViewEmptyStateBinding

/**
 * "No data" UI for every Student One View screen:
 *  - Whole page (layout_one_view_empty_page): illustration + message, used when the screen has
 *    nothing to show (or its API failed). The screen name is already in the header.
 *  - One group/section inside a page (layout_one_view_empty_state): horizontal card with icon
 *    tile + title + message. Title = section name.
 */
object OneViewEmptyState {

    // ---- whole page

    fun show(view: LayoutOneViewEmptyPageBinding, @DrawableRes art: Int, message: String) {
        view.imgEmptyArt.setImageResource(art)
        view.imgEmptyIcon.visibility = View.GONE
        view.lblEmptyMessage.text = message
        view.lytEmptyMessage2.visibility = View.GONE
        view.root.visibility = View.VISIBLE
    }

    /** Whole page for a screen with two lists: each message with its own icon. */
    fun showTwo(
        view: LayoutOneViewEmptyPageBinding, @DrawableRes art: Int,
        @DrawableRes firstIcon: Int, firstMessage: String,
        @DrawableRes secondIcon: Int, secondMessage: String
    ) {
        show(view, art, firstMessage)
        if (firstMessage == secondMessage) return   // same text for both: say it once
        // smaller than a single message, so each one stays on its own line
        view.lblEmptyMessage.textSize = 16.5f
        view.lblEmptyMessage.maxWidth = view.lblEmptyMessage2.maxWidth
        view.imgEmptyIcon.setImageResource(firstIcon)
        view.imgEmptyIcon.visibility = View.VISIBLE
        view.imgEmptyIcon2.setImageResource(secondIcon)
        view.imgEmptyIcon2.visibility = View.VISIBLE
        view.lblEmptyMessage2.text = secondMessage
        view.lytEmptyMessage2.visibility = View.VISIBLE
    }

    // ---- one section inside a page

    fun show(view: LayoutOneViewEmptyStateBinding, @DrawableRes icon: Int, title: String, message: String) {
        view.imgEmptyIcon.setImageResource(icon)
        view.lblEmptyTitle.text = title
        view.lblEmptyTitle.visibility = if (title.isBlank()) View.GONE else View.VISIBLE
        view.lblEmptyMessage.text = message
        view.root.visibility = View.VISIBLE
    }

    fun hide(view: LayoutOneViewEmptyStateBinding) {
        view.root.visibility = View.GONE
    }

    /** Shows the section card when [isEmpty], hides it otherwise. */
    fun toggle(
        view: LayoutOneViewEmptyStateBinding, isEmpty: Boolean,
        @DrawableRes icon: Int, title: String, message: String
    ) {
        if (isEmpty) show(view, icon, title, message) else hide(view)
    }
}
