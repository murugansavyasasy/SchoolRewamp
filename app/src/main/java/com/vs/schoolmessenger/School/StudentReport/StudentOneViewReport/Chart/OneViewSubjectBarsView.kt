package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Chart

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R

/**
 * "Subjects across exams" (design: OneViewExamSubjects). For each subject: name, a bar for the
 * older exam and a bar for the latest exam (labelled), on a 0–50–100 % axis.
 * older may be null when there is only one exam.
 */
class OneViewSubjectBarsView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Row(val name: String, val older: Float?, val latest: Float?, val latestLabel: String)

    private var rows: List<Row> = emptyList()
    private var showOlder = true

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val nameGap = dp(6f)
    private val barHeight = dp(10f)
    private val barGap = dp(2f)
    private val rowGap = dp(14f)
    private val axisSpace = dp(22f)
    private val valueSpace = dp(40f)     // room right of the 100 % line for the value label

    private val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = dp(12f)
        color = ContextCompat.getColor(context, R.color.one_view_text_secondary)
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_semibold)
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = dp(12f)
        color = ContextCompat.getColor(context, R.color.one_view_text)
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_bold)
    }
    private val axisTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = dp(11f)
        color = ContextCompat.getColor(context, R.color.one_view_text_muted)
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_medium)
    }
    private val olderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_bar_older)
    }
    private val latestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.sc_primary_strong)
    }
    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_switch_off); strokeWidth = dp(1f)
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_divider); strokeWidth = dp(1f)
    }

    fun setData(rows: List<Row>, showOlder: Boolean) {
        this.rows = rows
        this.showOlder = showOlder
        requestLayout()
        invalidate()
    }

    private val nameHeight get() = namePaint.descent() - namePaint.ascent()
    private val rowHeight get() =
        nameHeight + nameGap + (if (showOlder) barHeight + barGap else 0f) + barHeight

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = if (rows.isEmpty()) 0f
        else rows.size * rowHeight + (rows.size - 1) * rowGap + axisSpace
        setMeasuredDimension(width, height.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (rows.isEmpty()) return
        val track = width - valueSpace
        val chartBottom = height - axisSpace

        // Axis lines at 0 / 50 / 100 and labels underneath
        canvas.drawLine(track * 0.5f, 0f, track * 0.5f, chartBottom, gridPaint)
        canvas.drawLine(track, 0f, track, chartBottom, gridPaint)
        canvas.drawLine(dp(0.5f), 0f, dp(0.5f), chartBottom, axisPaint)
        val labelY = height - axisTextPaint.descent()
        axisTextPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("0", 0f, labelY, axisTextPaint)
        axisTextPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("50", track * 0.5f, labelY, axisTextPaint)
        canvas.drawText("100", track, labelY, axisTextPaint)

        var top = 0f
        rows.forEach { row ->
            canvas.drawText(row.name, dp(8f), top - namePaint.ascent(), namePaint)
            var barTop = top + nameHeight + nameGap
            if (showOlder) {
                drawBar(canvas, barTop, widthFor(row.older, track), olderPaint)
                barTop += barHeight + barGap
            }
            val latestWidth = widthFor(row.latest, track)
            drawBar(canvas, barTop, latestWidth, latestPaint)
            canvas.drawText(
                row.latestLabel, latestWidth + dp(6f),
                barTop + barHeight / 2 - (valuePaint.descent() + valuePaint.ascent()) / 2, valuePaint
            )
            top += rowHeight + rowGap
        }
    }

    // Empty value → no bar; otherwise at least 2dp so a tiny mark is still visible.
    private fun widthFor(value: Float?, track: Float): Float =
        if (value == null) 0f else maxOf(dp(2f), track * value.coerceIn(0f, 100f) / 100f)

    // Square left edge, rounded right edge (design: border-radius 0 4px 4px 0).
    private fun drawBar(canvas: Canvas, top: Float, w: Float, paint: Paint) {
        if (w <= 0f) return
        val r = minOf(dp(4f), w / 2)
        val rect = RectF(0f, top, w, top + barHeight)
        val path = Path().apply {
            addRoundRect(rect, floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f), Path.Direction.CW)
        }
        canvas.drawPath(path, paint)
    }
}
