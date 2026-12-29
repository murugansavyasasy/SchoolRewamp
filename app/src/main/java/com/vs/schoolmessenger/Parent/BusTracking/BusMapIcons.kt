package com.vs.schoolmessenger.Parent.BusTracking

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.vs.schoolmessenger.R

/** The pictures on the map: a pin with a name for each stop, and the bus. */
class BusMapIcons(private val context: Context) {

    /** The map puts the middle of a picture on the place, so the lower half stays empty and the pin points at it. */
    fun stop(name: String, isMyStop: Boolean): Bitmap {
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = color(if (isMyStop) R.color.white else R.color.sc_ink)
            textSize = size(R.dimen.thirteen_sp)
            textAlign = Paint.Align.CENTER
            typeface = ResourcesCompat.getFont(context, R.font.app_font_semibold)
        }
        val edge = size(R.dimen.one_point_five)
        val pin = size(R.dimen.thirty_two)
        val labelWidth = text.measureText(name) + 2 * size(R.dimen.twele)
        val labelHeight = text.fontSpacing + 2 * size(R.dimen.six)
        val width = maxOf(labelWidth, pin) + 2 * edge
        val height = labelHeight + pin + 2 * edge

        val picture = createBitmap(width.toInt(), (2 * height).toInt())
        val canvas = Canvas(picture)
        val radius = size(R.dimen.eight)
        val start = (width - labelWidth) / 2
        val label = Paint(Paint.ANTI_ALIAS_FLAG)
        fun drawLabel() =
            canvas.drawRoundRect(start, edge, start + labelWidth, edge + labelHeight, radius, radius, label)
        label.color = color(if (isMyStop) R.color.sc_primary_strong else R.color.white)
        drawLabel()
        label.style = Paint.Style.STROKE
        label.strokeWidth = edge
        label.color = color(if (isMyStop) R.color.sc_primary_strong else R.color.sc_radio_ring)
        drawLabel()
        canvas.drawText(name, width / 2, edge + labelHeight / 2 - (text.ascent() + text.descent()) / 2, text)

        ContextCompat.getDrawable(context, R.drawable.ic_sc_map_pin_fill)?.mutate()?.run {
            val left = ((width - pin) / 2).toInt()
            setTint(color(R.color.sc_primary_strong))
            setBounds(left, (height - pin).toInt(), left + pin.toInt(), height.toInt())
            draw(canvas)
        }
        return picture
    }

    /** Always upright: the picture is a bus seen from its side, and the map itself turns to the driving direction. */
    fun bus(): Bitmap {
        val side = context.resources.getDimensionPixelSize(R.dimen.fifty)
        val picture = createBitmap(side, side)
        val bus = ContextCompat.getDrawable(context, R.drawable.ic_bus_svg_maker) ?: return picture
        bus.setBounds(0, 0, side, side)
        bus.draw(Canvas(picture))
        return picture
    }

    private fun size(dimen: Int) = context.resources.getDimension(dimen)

    private fun color(id: Int) = ContextCompat.getColor(context, id)
}
