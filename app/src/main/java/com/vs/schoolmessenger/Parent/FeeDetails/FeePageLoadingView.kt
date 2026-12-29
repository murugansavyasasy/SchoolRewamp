package com.vs.schoolmessenger.Parent.FeeDetails

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.annotation.DimenRes
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** Grey blocks in the shape of the school's fee page, for as long as that page is on its way. */
class FeePageLoadingView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    /** [width] is a share of the room, [gap] the distance to the block above. */
    private class Block(val width: Float, @DimenRes val height: Int, @DimenRes val gap: Int)

    private val fee = listOf(
        Block(0.34f, R.dimen.eighteen, R.dimen.twenty_eight),
        Block(1f, R.dimen.fourteen, R.dimen.fourteen),
        Block(1f, R.dimen.fourteen, R.dimen.eight)
    )
    private val blocks = listOf(
        Block(0.22f, R.dimen.thirteen, R.dimen.twenty_two),
        Block(0.48f, R.dimen.twenty, R.dimen.eight),
        Block(1f, R.dimen.sixty_two, R.dimen.twenty),
        Block(1f, R.dimen.one, R.dimen.fourty)
    ) + fee + fee + fee + fee

    private val gutter = resources.getDimension(R.dimen.sixteen)
    private val corner = resources.getDimension(R.dimen.four)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.sc_nb_skel_back)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        val room = width - 2 * gutter
        var top = 0f
        blocks.forEach { block ->
            top += resources.getDimension(block.gap)
            val bottom = top + resources.getDimension(block.height)
            canvas.drawRoundRect(gutter, top, gutter + room * block.width, bottom, corner, corner, paint)
            top = bottom
        }
    }
}
