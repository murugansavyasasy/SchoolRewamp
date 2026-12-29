package com.vs.schoolmessenger.School.Attachment

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.LinearLayout
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import com.vs.schoolmessenger.R

/** A white sheet of paper with its top end corner folded over; app:foldSize is the size of that fold. Activated, it gets a pale colour. */
class FilesSheetLayout(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {

    private var fold = 0f
    private val sheet = Path()
    private val flap = Path()

    private val paper = paint(R.color.white)
    private val pressed = paint(R.color.sc_field)
    private val marked = paint(R.color.sc_primary_soft)
    private val flapFill = paint(R.color.sc_primary_soft)
    private val sheetLine = line(R.color.sc_tile_stroke)
    private val flapLine = line(R.color.sc_primary_stroke)

    init {
        context.withStyledAttributes(attrs, R.styleable.FilesSheetLayout) {
            fold = getDimension(R.styleable.FilesSheetLayout_foldSize, 0f)
        }
        orientation = VERTICAL
        setWillNotDraw(false)
        outlineProvider = object : ViewOutlineProvider() {
            @Suppress("DEPRECATION") // older versions only accept a convex outline
            override fun getOutline(view: View, outline: Outline) {
                if (!sheet.isEmpty && sheet.isConvex) outline.setConvexPath(sheet)
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val edge = sheetLine.strokeWidth / 2
        val right = w - edge
        val bottom = h - edge
        val round = fold * ROUND
        sheet.rewind()
        sheet.moveTo(edge + round, edge)
        sheet.lineTo(right - fold, edge)
        sheet.lineTo(right, edge + fold)
        sheet.lineTo(right, bottom - round)
        sheet.quadTo(right, bottom, right - round, bottom)
        sheet.lineTo(edge + round, bottom)
        sheet.quadTo(edge, bottom, edge, bottom - round)
        sheet.lineTo(edge, edge + round)
        sheet.quadTo(edge, edge, edge + round, edge)
        sheet.close()

        val inner = fold / 4
        flap.rewind()
        flap.moveTo(right - fold, edge)
        flap.lineTo(right - fold, edge + fold - inner)
        flap.quadTo(right - fold, edge + fold, right - fold + inner, edge + fold)
        flap.lineTo(right, edge + fold)
        flap.close()

        if (layoutDirection == View.LAYOUT_DIRECTION_RTL) {
            val mirror = Matrix().apply { setScale(-1f, 1f, w / 2f, 0f) }
            sheet.transform(mirror)
            flap.transform(mirror)
        }
        invalidateOutline()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawPath(sheet, if (isPressed) pressed else paper)
        if (isActivated) canvas.drawPath(sheet, marked)
        canvas.drawPath(sheet, sheetLine)
        canvas.drawPath(flap, flapFill)
        canvas.drawPath(flap, flapLine)
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        invalidate()
    }

    private fun paint(@ColorRes id: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, id)
    }

    private fun line(@ColorRes id: Int) = paint(id).apply {
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density
    }

    private companion object {
        const val ROUND = 0.92f // corner radius, measured against the fold
    }
}
