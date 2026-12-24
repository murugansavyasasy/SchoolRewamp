package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Chart

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * "Score trend" line chart (design: OneViewExam). One column per exam; up to three lines
 * (You / Class average / Class highest) drawn on a 60–100 % axis (extended down when a value
 * is lower). Tapping a column selects that exam and calls [onExamSelected].
 */
class OneViewTrendChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Line(val values: List<Float?>, val color: Int)

    var onExamSelected: ((Int) -> Unit)? = null

    private var labels: List<String> = emptyList()
    private var lines: List<Line> = emptyList()
    private var selected = -1
    private var axisMin = 60f
    private var axisStep = 10f

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    // Geometry from the design: plot from x 34 → width-10, y 12 → height-32
    private val padLeft = dp(34f)
    private val padRight = dp(10f)
    private val padTop = dp(12f)
    private val basePadBottom = dp(32f)
    private var padBottom = basePadBottom // grows with the longest exam name, see onMeasure

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_divider); strokeWidth = dp(1f)
    }
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_switch_off); strokeWidth = dp(1f)
    }
    private val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_chart_selection); strokeWidth = dp(1f)
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = dp(2f)
        strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.white)
    }
    private val axisTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_text_muted)
        textSize = dp(11f); textAlign = Paint.Align.RIGHT
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_medium)
    }
    private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = dp(12f) }
    private val labelRegular = ResourcesCompat.getFont(context, R.font.anek_latin_semibold)
    private val labelBold = ResourcesCompat.getFont(context, R.font.anek_latin_bold)

    fun setData(labels: List<String>, lines: List<Line>, selectedIndex: Int) {
        this.labels = labels
        this.lines = lines
        selected = selectedIndex.coerceIn(-1, labels.size - 1)

        // Axis: 60–100 like the design; go lower (in 10s) if any value is below 60.
        val lowest = lines.flatMap { it.values }.filterNotNull().minOrNull() ?: 60f
        axisMin = min(60f, floor(lowest / 10f) * 10f).coerceAtLeast(0f)
        val range = 100f - axisMin
        axisStep = when {
            range <= 40f -> 10f
            range <= 80f -> 20f
            else -> 25f
        }
        requestLayout()
        invalidate()
    }

    fun setSelected(index: Int) {
        selected = index
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        // Exam names wrap under their point; extra lines make the chart taller, the plot keeps its size
        labelPaint.typeface = labelBold
        val columnWidth = labelWidth(width)
        val extra = labels.maxOfOrNull { label ->
            labelLayout(label, columnWidth).let { it.height - it.getLineBottom(0) }
        } ?: 0
        padBottom = basePadBottom + extra
        setMeasuredDimension(width, (dp(200f) + extra).toInt())
    }

    private val plotWidth get() = width - padLeft - padRight
    private val plotHeight get() = height - padTop - padBottom
    private fun xAt(i: Int) = padLeft + plotWidth * (i + 0.5f) / max(1, labels.size)
    private fun yAt(v: Float) = padTop + plotHeight * (1f - (v - axisMin) / (100f - axisMin))

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (labels.isEmpty()) return

        // Grid + y labels
        var tick = 100f
        while (tick >= axisMin - 0.01f) {
            val y = yAt(tick)
            canvas.drawLine(padLeft, y, width - padRight, y, gridPaint)
            canvas.drawText(
                tick.toInt().toString(), padLeft - dp(8f),
                y - (axisTextPaint.descent() + axisTextPaint.ascent()) / 2, axisTextPaint
            )
            tick -= axisStep
        }
        val baseY = padTop + plotHeight
        canvas.drawLine(padLeft, baseY, width - padRight, baseY, basePaint)

        // Selected column marker
        if (selected in labels.indices) {
            val x = xAt(selected)
            canvas.drawLine(x, padTop, x, baseY, selectionPaint)
        }

        // Lines (drawn back to front: highest, average, you) + dots
        lines.reversed().forEach { line ->
            val path = Path()
            var started = false
            line.values.forEachIndexed { i, v ->
                if (v == null || i >= labels.size) return@forEachIndexed
                val x = xAt(i); val y = yAt(v.coerceIn(axisMin, 100f))
                if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
            }
            linePaint.color = line.color
            canvas.drawPath(path, linePaint)
        }
        lines.reversed().forEach { line ->
            dotPaint.color = line.color
            line.values.forEachIndexed { i, v ->
                if (v == null || i >= labels.size) return@forEachIndexed
                val x = xAt(i); val y = yAt(v.coerceIn(axisMin, 100f))
                canvas.drawCircle(x, y, dp(6f), dotBorderPaint)
                canvas.drawCircle(x, y, dp(4f), dotPaint)
            }
        }

        // X labels (selected one bold + dark)
        labels.forEachIndexed { i, label ->
            val isSel = i == selected
            labelPaint.typeface = if (isSel) labelBold else labelRegular
            labelPaint.color = ContextCompat.getColor(
                context, if (isSel) R.color.one_view_text else R.color.one_view_text_muted
            )
            val layout = labelLayout(label, labelWidth(width))
            canvas.save()
            canvas.translate(xAt(i) - layout.width / 2f, baseY + dp(8f))
            layout.draw(canvas)
            canvas.restore()
        }
    }

    /** Width of one exam's column, less a small gap between neighbouring names. */
    private fun labelWidth(viewWidth: Int): Int =
        ((viewWidth - padLeft - padRight) / max(1, labels.size) - dp(4f)).toInt().coerceAtLeast(1)

    private fun labelLayout(text: String, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, labelPaint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (labels.isEmpty()) return false
        if (event.action == MotionEvent.ACTION_DOWN) return true
        if (event.action == MotionEvent.ACTION_UP) {
            val column = plotWidth / labels.size
            val index = floor((event.x - padLeft) / column).toInt()
            if (index in labels.indices && index != selected) {
                selected = index
                invalidate()
                onExamSelected?.invoke(index)
            }
            performClick()
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()
}
