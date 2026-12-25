package com.vs.schoolmessenger.School.Homework

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R
import kotlin.math.roundToInt

/**
 * The exercise book a homework goes into. It draws the book and its paper label around the rows inside it, so the
 * book grows with long names and large text. All sizes are in dp, from the design (326 x 214).
 */
class HomeworkNotebookView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {

    private val dp = resources.displayMetrics.density
    private val box = RectF()
    private val labelEdge = Path()
    private val labelLine = Path()

    private val shadow = fill(R.color.sc_ink).apply { alpha = SHADOW_ALPHA }
    private val white = fill(R.color.white)
    private val cover = fill(R.color.sc_hw_cover)
    private val spine = fill(R.color.sc_hw_spine)
    private val spineEdge = fill(R.color.sc_hw_spine_edge)
    private val pageEdge = stroke(R.color.sc_hw_page_edge, 1f)
    private val stitch = stroke(R.color.sc_hw_stitch, 1.6f).apply { strokeCap = Paint.Cap.ROUND }
    private val outerLine = stroke(R.color.sc_primary_strong, 1.6f)
    private val innerLine = stroke(R.color.sc_primary_stroke, 1f)

    init {
        orientation = VERTICAL
        setWillNotDraw(false)
        setPaddingRelative(px(LABEL_START + 22f), px(LABEL_TOP + 14f), px(LABEL_END + 22f), px(LABEL_BOTTOM + 18f))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cutCorners(labelEdge, inset = 0f, corner = 12f)
        cutCorners(labelLine, inset = 5f, corner = 9f)
    }

    /** The label with its four corners scooped out. */
    private fun cutCorners(path: Path, inset: Float, corner: Float) {
        val left = (LABEL_START + inset) * dp
        val top = (LABEL_TOP + inset) * dp
        val right = width - (LABEL_END + inset) * dp
        val bottom = height - (LABEL_BOTTOM + inset) * dp
        val r = corner * dp
        path.rewind()
        path.moveTo(left + r, top)
        scoop(path, right, top, r, from = 180f)
        scoop(path, right, bottom, r, from = 270f)
        scoop(path, left, bottom, r, from = 0f)
        scoop(path, left, top, r, from = 90f)
        path.close()
    }

    private fun scoop(path: Path, x: Float, y: Float, r: Float, from: Float) {
        box.set(x - r, y - r, x + r, y + r)
        path.arcTo(box, from, -90f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save()
        if (layoutDirection == View.LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        drawBook(canvas)
        canvas.drawPath(labelEdge, white)
        canvas.drawPath(labelEdge, outerLine)
        canvas.drawPath(labelLine, innerLine)
        canvas.restore()
    }

    private fun drawBook(canvas: Canvas) {
        val coverBottom = height - 12 * dp
        val shadowHalf = width * 0.42f
        canvas.drawOval(box.to(width / 2f - shadowHalf, height - 10 * dp, width / 2f + shadowHalf, height.toFloat()), shadow)

        val round = 8 * dp
        box.to(6 * dp, 4 * dp, width - 6 * dp, height - 8 * dp)
        canvas.drawRoundRect(box, round, round, white)
        canvas.drawRoundRect(box, round, round, pageEdge)
        canvas.drawRoundRect(box.to(2 * dp, 0f, width - 10 * dp, coverBottom), round, round, cover)
        canvas.drawRoundRect(box.to(2 * dp, 0f, 20 * dp, coverBottom), 6 * dp, 6 * dp, spine)
        canvas.drawRect(box.to(18 * dp, 0f, 20 * dp, coverBottom), spineEdge)

        val stitches = (coverBottom / (STITCH_GAP * dp)).roundToInt().coerceAtLeast(2)
        for (i in 1 until stitches) {
            val y = coverBottom * i / stitches
            canvas.drawLine(6 * dp, y, 15 * dp, y, stitch)
        }
    }

    private fun RectF.to(left: Float, top: Float, right: Float, bottom: Float) = apply { set(left, top, right, bottom) }

    private fun px(size: Float) = (size * dp).roundToInt()

    private fun fill(@ColorRes id: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, id)
    }

    private fun stroke(@ColorRes id: Int, thick: Float) = fill(id).apply {
        style = Paint.Style.STROKE
        strokeWidth = thick * dp
    }

    private companion object {
        const val LABEL_START = 54f
        const val LABEL_TOP = 22f
        const val LABEL_END = 36f
        const val LABEL_BOTTOM = 42f
        const val STITCH_GAP = 22.4f
        const val SHADOW_ALPHA = 18
    }
}
