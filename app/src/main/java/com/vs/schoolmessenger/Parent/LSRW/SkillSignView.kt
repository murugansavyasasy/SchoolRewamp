package com.vs.schoolmessenger.Parent.LSRW

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R

/** The sign of a skill: L, S, R and W on four small tiles, with the tile of the [skill] in the school colour. */
class SkillSignView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    var skill: Skill? = null
        set(value) {
            field = value
            invalidate()
        }

    private val gap = resources.getDimension(R.dimen.two)
    private val corner = resources.getDimension(R.dimen.four)
    private val tile = Paint(Paint.ANTI_ALIAS_FLAG)
    private val letter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = resources.getDimension(R.dimen.thirteen) // it has to stay inside its tile with every text size
        typeface = ResourcesCompat.getFont(context, R.font.app_font_semibold)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = (minOf(width, height) - gap) / 2
        val baseline = (size - letter.ascent() - letter.descent()) / 2
        Skill.entries.forEachIndexed { index, it ->
            val left = index % 2 * (size + gap)
            val top = index / 2 * (size + gap)
            tile.color = colour(if (it == skill) R.color.sc_primary_strong else R.color.sc_nb_skel_tile)
            letter.color = colour(if (it == skill) R.color.white else R.color.sc_ink_muted)
            canvas.drawRoundRect(left, top, left + size, top + size, corner, corner, tile)
            canvas.drawText(it.letter, left + size / 2, top + baseline, letter)
        }
    }

    private fun colour(id: Int) = ContextCompat.getColor(context, id)
}
