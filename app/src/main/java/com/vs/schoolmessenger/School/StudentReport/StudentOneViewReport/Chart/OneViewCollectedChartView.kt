package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Chart

import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.AppColors

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.core.content.res.ResourcesCompat
import android.util.AttributeSet
import android.view.View
import kotlin.math.ceil
import kotlin.math.max

/**
 * Fee details → "Collected over time" (design: summary B timeline).
 * Step line of money collected (cumulative paid_details), a dot per payment, the "Payable"
 * line (total fee − discount) and an orange gap at the right edge for what is still due.
 * All labels arrive already formatted in the API's currency style; this view only draws.
 */
class OneViewCollectedChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    /** One payment: x in months since the first payment's month (day included), running total after it. */
    class Point(val monthPos: Float, val cumulative: Float)

    class Data(
        val total: Float,                 // y-axis top (total fee)
        val payable: Float,               // total fee − discount
        val collected: Float,             // money collected so far
        val points: List<Point>,          // sorted by date
        val monthLabels: List<String>,    // first payment month … current month
        val tickLabels: List<String>,     // 4 labels for 0, ⅓, ⅔, total
        val payableLabel: String,         // "Payable ₹40,500"
        val gapLabel: String              // "₹10,500 due" / "Fully paid"
    )

    private var data: Data? = null
    private val d = resources.displayMetrics.density
    private fun dp(v: Float) = v * d
    private fun sp(v: Float) = v * resources.displayMetrics.scaledDensity

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AppColors.get(R.color.one_view_divider); strokeWidth = dp(1f) }
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AppColors.get(R.color.one_view_switch_off); strokeWidth = dp(1f) }
    private val payPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AppColors.get(R.color.one_view_text_secondary); strokeWidth = dp(1f) }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AppColors.get(R.color.sc_primary_strong); style = Paint.Style.STROKE; strokeWidth = dp(2f)
        strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
    }
    private val areaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AppColors.get(R.color.color_1a377df4); style = Paint.Style.FILL }
    private val gapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AppColors.get(R.color.one_view_orange); style = Paint.Style.FILL }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AppColors.get(R.color.sc_primary_strong) }
    private val dotRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val axisText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AppColors.get(R.color.one_view_text_muted); textSize = sp(11f); typeface = ResourcesCompat.getFont(context, R.font.anek_latin_medium) }
    private val payText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AppColors.get(R.color.one_view_text_secondary); textSize = sp(11f); typeface = ResourcesCompat.getFont(context, R.font.anek_latin_bold)
    }
    private val gapText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AppColors.get(R.color.one_view_pending_text); textSize = sp(12f); typeface = ResourcesCompat.getFont(context, R.font.anek_latin_bold)
    }

    fun setData(value: Data?) {
        data = value
        contentDescription = value?.let { "${it.payableLabel}; ${it.gapLabel}" }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            MeasureSpec.getSize(widthMeasureSpec),
            resolveSize(dp(166f).toInt(), heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        val c = data ?: return
        if (c.total <= 0f) return

        // Plot starts after the widest y-axis label (at least 40dp), so labels never run off the left
        val labelWidth = c.tickLabels.maxOfOrNull { axisText.measureText(it) } ?: 0f
        val x0 = maxOf(dp(40f), labelWidth + dp(8f))
        val x1 = width - dp(6f)
        val top = dp(22f)
        val base = dp(140f)
        fun yAt(v: Float) = base - (v / c.total).coerceIn(0f, 1f) * (base - top)

        // Grid + y-axis labels (0, ⅓, ⅔, total), right-aligned just left of the plot
        listOf(0f, c.total / 3f, 2f * c.total / 3f, c.total).forEachIndexed { i, v ->
            val y = yAt(v)
            canvas.drawLine(x0, y, width.toFloat(), y, gridPaint)
            val label = c.tickLabels.getOrNull(i).orEmpty()
            canvas.drawText(label, x0 - dp(8f) - axisText.measureText(label), y + axisText.textSize / 3f, axisText)
        }
        canvas.drawLine(x0, base, width.toFloat(), base, basePaint)

        // Payable line + label (above the line; below it when the line is at the very top)
        val payY = yAt(c.payable)
        canvas.drawLine(x0, payY, width.toFloat(), payY, payPaint)
        val payLabelY = if (payY - dp(5f) - payText.textSize < 0f) payY + payText.textSize + dp(3f) else payY - dp(5f)
        canvas.drawText(c.payableLabel, width - payText.measureText(c.payableLabel), payLabelY, payText)

        // Months along the bottom (thinned out when there are many)
        val months = max(1, c.monthLabels.size)
        val mw = (x1 - x0) / months
        val every = max(1, ceil(months / 6f).toInt())
        c.monthLabels.forEachIndexed { i, name ->
            if (i % every != 0) return@forEachIndexed
            val cx = x0 + i * mw + mw / 2f
            canvas.drawText(name, cx - axisText.measureText(name) / 2f, dp(160f), axisText)
        }

        // Step line + area
        fun xAt(monthPos: Float) = x0 + monthPos * mw
        val line = Path().apply { moveTo(x0, base) }
        var cum = 0f
        c.points.forEach { p ->
            val x = xAt(p.monthPos).coerceIn(x0, x1)
            line.lineTo(x, yAt(cum))
            cum = p.cumulative
            line.lineTo(x, yAt(cum))
        }
        line.lineTo(x1, yAt(cum))
        val area = Path(line).apply { lineTo(x1, base); lineTo(x0, base); close() }
        canvas.drawPath(area, areaPaint)
        canvas.drawPath(line, linePaint)

        // Due gap at the right edge: from collected up to payable
        val paidY = yAt(c.collected)
        if (paidY > payY) {
            canvas.drawRoundRect(x1 - dp(1f), payY, x1 + dp(1f), paidY, dp(1f), dp(1f), gapPaint)
        }
        // Gap label: middle of the gap, but never on top of the payable label or below the base line
        val minLabelY = maxOf(payY, payLabelY) + gapText.textSize + dp(4f)
        val labelY = ((payY + paidY) / 2f + gapText.textSize / 3f).coerceIn(minLabelY, maxOf(minLabelY, base - dp(4f)))
        canvas.drawText(c.gapLabel, x1 - dp(12f) - gapText.measureText(c.gapLabel), labelY, gapText)

        // A dot per payment
        c.points.forEach { p ->
            val x = xAt(p.monthPos).coerceIn(x0, x1)
            val y = yAt(p.cumulative)
            canvas.drawCircle(x, y, dp(6f), dotRingPaint)
            canvas.drawCircle(x, y, dp(4f), dotPaint)
        }
    }
}
