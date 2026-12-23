package com.vs.schoolmessenger.School.PTM.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** PTM times come from the API as "hh:mm AM/PM" (e.g. "02:48 PM"); returns minutes after midnight, or null. */
object PtmTime {
    fun minutes(time: String?): Int? {
        if (time.isNullOrBlank()) return null
        return try {
            val date = SimpleDateFormat("hh:mm a", Locale.ENGLISH).parse(time.trim().uppercase(Locale.ENGLISH))
                ?: return null
            val cal = Calendar.getInstance().apply { this.time = date }
            cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        } catch (e: Exception) {
            null
        }
    }

    /** Minutes between one slot's end and the next one's start; 0 when there is none. */
    fun gap(end: String?, nextStart: String?): Int {
        val a = minutes(end) ?: return 0
        val b = minutes(nextStart) ?: return 0
        return (b - a).coerceAtLeast(0)
    }
}

/**
 * The 64dp clock face on a meeting card (approved PTM-Meetings design): a 12-hour dial with the meeting's
 * start -> end drawn as a blue arc over a light sector, a knob at the start time and a centre dot.
 * Drawn in the design's 64-unit space and scaled to the view size. Times come from the meeting (API).
 */
class PtmClockDial @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var startMin: Int? = null
    private var endMin: Int? = null

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val oval = RectF()

    private fun color(id: Int) = ContextCompat.getColor(context, id)

    fun setTimes(start: String?, end: String?) {
        startMin = PtmTime.minutes(start)
        endMin = PtmTime.minutes(end)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // 1.5 units of room on every side: the knob reaches past the 64-unit face at 3, 6, 9 and 12 o'clock
        val k = minOf(width, height) / 67f
        canvas.save()
        canvas.scale(k, k)
        canvas.translate(1.5f, 1.5f)
        val c = 32f

        // face
        fill.color = color(R.color.white)
        canvas.drawCircle(c, c, 30.5f, fill)
        stroke.color = color(R.color.sc_pt_dial_ring)
        stroke.strokeWidth = 1.5f
        canvas.drawCircle(c, c, 30.5f, stroke)

        val s = startMin
        val e = endMin
        // angles in degrees clockwise from 12 o'clock; a 12-hour face, so cap the sweep at one full turn
        val startDeg = if (s != null) (s % 720) / 2f else 0f
        var sweep = if (s != null && e != null) ((e - s + 1440) % 1440) / 2f else 0f
        if (sweep > 360f) sweep = 360f

        if (s != null && sweep > 0f) {
            fill.color = color(R.color.sc_pt_soft)
            oval.set(c - 26f, c - 26f, c + 26f, c + 26f)
            canvas.drawArc(oval, startDeg - 90f, sweep, true, fill)
        }

        // 12 ticks: the quarters are longer and darker
        for (i in 0 until 12) {
            val major = i % 3 == 0
            val a = Math.toRadians(i * 30.0)
            val r1 = 20f
            val r2 = if (major) 24.5f else 22.5f
            stroke.color = color(if (major) R.color.sc_pt_dial_major else R.color.sc_pt_dial_minor)
            stroke.strokeWidth = if (major) 1.8f else 1.3f
            canvas.drawLine(
                c + r1 * sin(a).toFloat(), c - r1 * cos(a).toFloat(),
                c + r2 * sin(a).toFloat(), c - r2 * cos(a).toFloat(), stroke
            )
        }

        if (s != null && sweep > 0f) {
            stroke.color = color(R.color.sc_primary_strong)
            stroke.strokeWidth = 5f
            oval.set(c - 28f, c - 28f, c + 28f, c + 28f)
            canvas.drawArc(oval, startDeg - 90f, sweep, false, stroke)

            val a = Math.toRadians(startDeg.toDouble())
            val kx = c + 28f * sin(a).toFloat()
            val ky = c - 28f * cos(a).toFloat()
            fill.color = color(R.color.white)
            canvas.drawCircle(kx, ky, 4.2f, fill)
            stroke.strokeWidth = 2.2f
            canvas.drawCircle(kx, ky, 4.2f, stroke)
        }

        fill.color = color(R.color.sc_ink)
        canvas.drawCircle(c, c, 2.6f, fill)
        canvas.restore()
    }
}

/**
 * The "today" strip in the top card (approved PTM-Meetings design): an 8 AM - 8 PM ruler with a dashed
 * track; today's meetings (from the slot API) are filled in on the track.
 */
class PtmDayTimeline @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val fromMin = 8 * 60
    private val toMin = 20 * 60
    private var meetings: List<Pair<Int, Int>> = emptyList()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_semibold)
    }
    private val dash = DashPathEffect(floatArrayOf(4f, 4f), 0f)
    private val rect = RectF()
    private val labels: List<String> = listOf(8, 12, 16, 20).map { hour ->
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
        }
        SimpleDateFormat("h a", Locale.getDefault()).format(cal.time)
    }

    private fun color(id: Int) = ContextCompat.getColor(context, id)

    // the design draws it 326 x 50; keep that ratio so the labels are never cut
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, w * 50 / 326)
    }

    /** [list] holds (start, end) times as sent by the API ("hh:mm AM/PM"). */
    fun setMeetings(list: List<Pair<String?, String?>>) {
        meetings = list.mapNotNull { (s, e) ->
            val a = PtmTime.minutes(s) ?: return@mapNotNull null
            val b = PtmTime.minutes(e) ?: return@mapNotNull null
            if (b > a) a to b else null
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // design space: 326 x 50, scaled to the view width
        val k = width / 326f
        canvas.save()
        canvas.scale(k, k)
        val x0 = 4f
        val x1 = 322f
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 1.4f
        for (i in 0..12) {
            val x = x0 + (x1 - x0) * i / 12f
            val major = i % 4 == 0
            paint.color = color(if (major) R.color.sc_pt_tick_major else R.color.sc_pt_tick_minor)
            canvas.drawLine(x, if (major) 7f else 11f, x, 15f, paint)
        }

        rect.set(1f, 19f, 325f, 33f)
        paint.style = Paint.Style.FILL
        paint.color = color(R.color.sc_pt_track)
        canvas.drawRoundRect(rect, 7f, 7f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        paint.pathEffect = dash
        paint.color = color(R.color.sc_pt_track_line)
        canvas.drawRoundRect(rect, 7f, 7f, paint)
        paint.pathEffect = null

        paint.style = Paint.Style.FILL
        paint.color = color(R.color.sc_primary_strong)
        for ((s, e) in meetings) {
            val a = s.coerceIn(fromMin, toMin)
            val b = e.coerceIn(fromMin, toMin)
            if (b <= a) continue
            val left = 1f + 324f * (a - fromMin) / (toMin - fromMin)
            val right = 1f + 324f * (b - fromMin) / (toMin - fromMin)
            rect.set(left, 19f, maxOf(right, left + 14f), 33f)
            canvas.drawRoundRect(rect, 7f, 7f, paint)
        }

        text.textSize = 11.5f * resources.configuration.fontScale
        text.color = color(R.color.sc_ink_secondary)
        val xs = floatArrayOf(4f, 110f, 216f, 322f)
        labels.forEachIndexed { i, label ->
            text.textAlign = when (i) {
                0 -> Paint.Align.LEFT
                labels.lastIndex -> Paint.Align.RIGHT
                else -> Paint.Align.CENTER
            }
            canvas.drawText(label, xs[i], 46f, text)
        }
        canvas.restore()
    }
}
