package com.vs.schoolmessenger.School.Attachment

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import androidx.core.view.animation.PathInterpolatorCompat
import com.vs.schoolmessenger.R

/**
 * A school corridor with one classroom door for each standard; a chosen standard has the file in its letter slot.
 * All sizes are in dp, from the design (358 x 200). It gets wider than the page when there are many doors.
 */
class FilesCorridorView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private class Door(val name: String, var isChosen: Boolean, val plateWidth: Float) {
        val space = maxOf(DOOR_GAP, plateWidth + PLATE_GAP)
        var from = if (isChosen) 1f else 0f
        var shown = from // 0 = no file in the slot, 1 = file in the slot
    }

    private val dp = resources.displayMetrics.density
    private val box = RectF()
    private val filePath = Path().apply {
        moveTo(-14f, 96f); lineTo(3f, 96f); lineTo(10f, 103f); lineTo(10f, 136f); lineTo(-14f, 136f); close()
    }
    private val fileFold = Path().apply { moveTo(3f, 96f); lineTo(3f, 103f); lineTo(10f, 103f); close() }
    private val tick = Path().apply { moveTo(6.6f, 96f); lineTo(9f, 98.4f); lineTo(13.4f, 93.6f) }

    private val white = fill(R.color.white)
    private val wall = fill(R.color.sc_page_soft)
    private val wallBand = fill(R.color.sc_divider)
    private val floor = fill(R.color.sc_disabled_bg)
    private val skirting = fill(R.color.sc_msg_pass_stroke)
    private val floorLine = stroke(R.color.sc_tile_stroke, 1.2f)
    private val shadow = fill(R.color.sc_ink).apply { alpha = SHADOW_ALPHA }
    private val frameLine = stroke(R.color.sc_tile_stroke, 1.5f)
    private val doorFill = fill(R.color.sc_divider)
    private val glassLine = stroke(R.color.sc_primary_stroke, 1.3f)
    private val glassLight = stroke(R.color.sc_primary_soft, 2.4f).apply { strokeCap = Paint.Cap.ROUND }
    private val handle = fill(R.color.sc_primary_strong).apply { alpha = HANDLE_ALPHA }
    private val soft = fill(R.color.sc_primary_soft)
    private val fileLine = stroke(R.color.sc_ob_light_blue, 1.2f)
    private val fileText = fill(R.color.sc_ob_light_blue)
    private val slot = fill(R.color.sc_ink)
    private val done = fill(R.color.sc_success)
    private val doneRing = stroke(R.color.white, 2f)
    private val doneTick = stroke(R.color.white, 1.8f).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val plateDot = fill(R.color.sc_ink_disabled)
    private val plateText = fill(R.color.sc_ink).apply {
        typeface = ResourcesCompat.getFont(context, R.font.app_font_bold)
        textAlign = Paint.Align.CENTER
        textSize = 12f
    }
    private val inkChosen = ContextCompat.getColor(context, R.color.sc_ink)
    private val inkOther = ContextCompat.getColor(context, R.color.sc_ink_muted)
    private val doorOther = doorFill.color
    private val doorChosen = ColorUtils.compositeColors(
        ContextCompat.getColor(context, R.color.sc_primary_soft_pressed), white.color
    )

    private var doors = emptyList<Door>()
    private val slide = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = SLIDE_MS
        interpolator = PathInterpolatorCompat.create(.2f, .8f, .2f, 1f)
        addUpdateListener { showStep(it.animatedValue as Float) }
    }

    /** @return the middle of the door that changed last, or null when nothing changed. */
    fun show(names: List<String>, chosen: List<Boolean>): Float? {
        slide.cancel()
        if (names != doors.map(Door::name)) {
            doors = names.mapIndexed { i, name ->
                Door(name, chosen[i], maxOf(PLATE_MIN, plateText.measureText(name) + PLATE_SIDE))
            }
            requestLayout()
            invalidate()
            return null
        }
        val changed = doors.indices.filter { doors[it].isChosen != chosen[it] }
        doors.forEachIndexed { i, door ->
            door.from = door.shown
            door.isChosen = chosen[i]
        }
        slide.start()
        return changed.lastOrNull()?.let { middleOf(it) * dp }
    }

    private fun showStep(step: Float) {
        doors.forEach { it.shown = it.from + ((if (it.isChosen) 1f else 0f) - it.from) * step }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        slide.end()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            resolveSize(maxOf(suggestedMinimumWidth, (spaceOf(doors) * dp).toInt()), widthMeasureSpec),
            resolveSize((HEIGHT * dp).toInt(), heightMeasureSpec)
        )
    }

    private fun spaceOf(some: List<Door>) = some.fold(0f) { all, door -> all + door.space }

    /** A few doors spread out over the whole page. */
    private fun middleOf(index: Int): Float {
        val wide = width / dp
        val extra = (wide - spaceOf(doors)) / doors.size
        val fromStart = spaceOf(doors.take(index)) + index * extra + (doors[index].space + extra) / 2
        return if (layoutDirection == LAYOUT_DIRECTION_RTL) wide - fromStart else fromStart
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.scale(dp, dp)
        drawCorridor(canvas, width / dp)
        doors.forEachIndexed { i, door -> canvas.withTranslation(middleOf(i), 0f) { drawDoor(this, door) } }
    }

    private fun drawCorridor(canvas: Canvas, wide: Float) {
        canvas.drawRect(0f, 0f, wide, HEIGHT, wall)
        canvas.drawRect(0f, 98f, wide, 105f, wallBand)
        canvas.drawRect(0f, 164f, wide, HEIGHT, floor)
        canvas.drawRect(0f, 163f, wide, 165.5f, skirting)
        var x = 40f
        while (x < wide + 16) {
            canvas.drawLine(x, 166f, x - 16, HEIGHT, floorLine)
            x += 70
        }
    }

    /** Around x = 0, the middle of the door. */
    private fun drawDoor(canvas: Canvas, door: Door) {
        canvas.drawOval(box.to(-46f, 163f, 46f, 171f), shadow)
        canvas.drawRoundRect(box.to(-41f, 33f, 41f, 164f), 3f, 3f, white)
        canvas.drawRoundRect(box, 3f, 3f, frameLine)
        doorFill.color = ColorUtils.blendARGB(doorOther, doorChosen, door.shown)
        canvas.drawRect(-36f, 38f, 36f, 164f, doorFill)
        canvas.drawRoundRect(box.to(-28f, 50f, -14f, 92f), 3f, 3f, white)
        canvas.drawRoundRect(box, 3f, 3f, glassLine)
        canvas.drawLine(-24f, 82f, -18f, 60f, glassLight)
        canvas.drawRoundRect(box.to(23f, 110f, 29f, 122f), 3f, 3f, handle)
        canvas.drawRoundRect(box.to(14f, 113f, 29f, 117.5f), 2.25f, 2.25f, handle)
        canvas.drawRect(-36f, 149f, 36f, 159f, soft)
        if (door.shown > 0f) drawFile(canvas, door.shown)
        canvas.drawRoundRect(box.to(-19f, 127f, 19f, 133f), 3f, 3f, slot)
        drawPlate(canvas, door)
    }

    /** The file slides up out of the slot, which is why the part under the slot is cut off. */
    private fun drawFile(canvas: Canvas, shown: Float) = canvas.withClip(-26f, 84f, 26f, 130f) {
        withTranslation(0f, (1 - shown) * FILE_RISE) {
            drawPath(filePath, white)
            drawPath(filePath, fileLine)
            drawPath(fileFold, soft)
            drawPath(fileFold, fileLine)
            drawRoundRect(box.to(-10f, 105f, 2f, 107f), 1f, 1f, fileText)
            drawRoundRect(box.to(-10f, 110f, 6f, 112f), 1f, 1f, fileText)
            drawRoundRect(box.to(-10f, 115f, 4f, 117f), 1f, 1f, fileText)
            drawCircle(10f, 96f, 7f, done)
            drawCircle(10f, 96f, 7f, doneRing)
            drawPath(tick, doneTick)
        }
    }

    private fun drawPlate(canvas: Canvas, door: Door) {
        val half = door.plateWidth / 2
        canvas.drawRoundRect(box.to(-half, 7f, half, 27f), 6f, 6f, white)
        canvas.drawRoundRect(box, 6f, 6f, glassLine)
        canvas.drawCircle(6 - half, 17f, 1.4f, plateDot)
        canvas.drawCircle(half - 6, 17f, 1.4f, plateDot)
        plateText.color = if (door.isChosen) inkChosen else inkOther
        canvas.drawText(door.name, 0f, 21.5f, plateText)
    }

    private fun RectF.to(left: Float, top: Float, right: Float, bottom: Float) = apply { set(left, top, right, bottom) }

    private fun fill(@ColorRes id: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, id)
    }

    private fun stroke(@ColorRes id: Int, thick: Float) = fill(id).apply {
        style = Paint.Style.STROKE
        strokeWidth = thick
    }

    private companion object {
        const val HEIGHT = 200f
        const val DOOR_GAP = 104f
        const val PLATE_MIN = 56f
        const val PLATE_SIDE = 26f // dots and space beside the name
        const val PLATE_GAP = 12f
        const val FILE_RISE = 34f
        const val SHADOW_ALPHA = 15
        const val HANDLE_ALPHA = 200
        const val SLIDE_MS = 360L
    }
}
