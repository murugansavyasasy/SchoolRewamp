package com.vs.schoolmessenger.Auth.Country

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R

/**
 * Design (Signin-Country): the "All countries" rows sit in one card with a 1dp #E1E7EF border and 16dp corners.
 * The rows are separate list items, so the border is drawn over them here. While the first or last row is
 * scrolled off-screen, that edge of the card is off-screen too, so only the sides show.
 */
class AllCountriesCardDecoration(
    context: Context,
    private val isCardRow: (position: Int) -> Boolean
) : RecyclerView.ItemDecoration() {

    private val stroke = context.resources.getDimension(R.dimen.one)
    private val radius = context.resources.getDimension(R.dimen.sixteen)
    private val sideInset = context.resources.getDimension(R.dimen.four) // rows have 4dp side padding
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = ContextCompat.getColor(context, R.color.sc_field_stroke)
    }
    private val rect = RectF()

    override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val count = parent.adapter?.itemCount ?: return
        val firstRow = (0 until count).firstOrNull(isCardRow) ?: return
        val lastRow = (count - 1 downTo 0).first(isCardRow)

        var top = Float.MAX_VALUE
        var bottom = -Float.MAX_VALUE
        var left = 0f
        var right = 0f
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION || !isCardRow(position)) continue
            top = minOf(top, child.top + child.translationY)
            bottom = maxOf(bottom, child.bottom + child.translationY)
            left = child.left + sideInset
            right = child.right - sideInset
        }
        if (top == Float.MAX_VALUE) return // no card row on screen

        if (parent.findViewHolderForAdapterPosition(firstRow) == null) top -= radius * 2
        if (parent.findViewHolderForAdapterPosition(lastRow) == null) bottom += radius * 2
        val half = stroke / 2f
        rect.set(left + half, top + half, right - half, bottom - half)
        canvas.drawRoundRect(rect, radius, radius, paint)
    }
}
