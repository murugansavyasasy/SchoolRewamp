package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.vs.schoolmessenger.databinding.LayoutOneViewEmptyPageBinding
import com.vs.schoolmessenger.databinding.LayoutOneViewEmptyStateBinding

/**
 * "No data" UI for every Student One View screen:
 *  - Whole page (layout_one_view_empty_page): centred icon tile + title + message, used when the
 *    screen has nothing to show (or its API failed). Title = screen name.
 *  - One group/section inside a page (layout_one_view_empty_state): horizontal card with icon
 *    tile + title + message. Title = section name.
 * Every call passes its own [icon] (matching the screen / section); the layouts tint it.
 */
object OneViewEmptyState {

    // ---- whole page

    fun show(view: LayoutOneViewEmptyPageBinding, @DrawableRes icon: Int, title: String, message: String) {
        fill(view.imgEmptyIcon, view.lblEmptyTitle, view.lblEmptyMessage, icon, title, message)
        view.root.visibility = View.VISIBLE
    }

    // ---- one section inside a page

    fun show(view: LayoutOneViewEmptyStateBinding, @DrawableRes icon: Int, title: String, message: String) {
        fill(view.imgEmptyIcon, view.lblEmptyTitle, view.lblEmptyMessage, icon, title, message)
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

    private fun fill(
        iconView: ImageView, titleView: TextView, messageView: TextView,
        @DrawableRes icon: Int, title: String, message: String
    ) {
        iconView.setImageResource(icon)
        titleView.text = title
        titleView.visibility = if (title.isBlank()) View.GONE else View.VISIBLE
        messageView.text = message
    }
}
