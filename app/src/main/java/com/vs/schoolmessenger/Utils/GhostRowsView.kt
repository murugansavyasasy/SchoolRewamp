package com.vs.schoolmessenger.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.annotation.DimenRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withRotation
import com.vs.schoolmessenger.R

/** The rows a page will have. [names] and [details] are the lengths of their two lines, as a share of the room. */
enum class GhostRows(
    @DimenRes val rowHeight: Int, val names: List<Float>, val details: List<Float> = emptyList()
) {
    /** Exams: one wide button in a row. */
    TIMETABLE(R.dimen.eighty_four, listOf(0.6f, 0.49f, 0.66f)),

    /** Exams: two small buttons in a row. */
    MARKS(R.dimen.sixty_eight, listOf(0.62f, 0.48f, 0.78f, 0.56f, 0.7f, 0.44f)),

    /** Fees: an amount and a file button. */
    RECEIPTS(R.dimen.seventy_four, listOf(0.66f, 0.78f, 0.58f, 0.72f, 0.64f), listOf(0.4f, 0.34f, 0.46f, 0.38f, 0.42f)),

    /** Fees: an amount above a tag. */
    TRANSACTIONS(R.dimen.eighty, listOf(0.7f, 0.56f, 0.8f, 0.62f, 0.74f), listOf(0.48f, 0.4f, 0.52f, 0.44f, 0.46f)),

    /** Files: a page with a folded corner before the lines. */
    FILES(R.dimen.seventy_six, listOf(0.74f, 0.58f, 0.82f, 0.64f, 0.7f), listOf(0.38f, 0.3f, 0.44f, 0.34f, 0.3f)),

    /** Homework: a box to tick before the lines. */
    TASKS(R.dimen.seventy_four, listOf(0.74f, 0.58f, 0.82f, 0.66f, 0.76f), listOf(0.34f, 0.28f, 0.4f, 0.3f, 0.36f)),

    /** Library: the spine of a book before the lines, and a tag. */
    BOOKS(R.dimen.seventy_eight, listOf(0.88f, 0.7f, 0.94f, 0.78f, 0.84f), listOf(0.46f, 0.38f, 0.52f, 0.4f, 0.44f)),

    /** Library: a book that went out or came back, and its day. */
    LOANS(R.dimen.seventy_four, listOf(0.86f, 0.66f, 0.92f, 0.74f, 0.8f), listOf(0.44f, 0.36f, 0.5f, 0.4f, 0.34f)),

    /** Bus: the time, the line of the route, and the stop. */
    STOPS(
        R.dimen.seventy_six,
        listOf(0.62f, 0.48f, 0.7f, 0.55f, 0.64f, 0.5f, 0.6f), listOf(0.4f, 0.34f, 0.46f, 0.3f, 0.42f, 0.36f, 0.4f)
    ),

    /** LSRW: the four letters of a skill before the lines. */
    SKILLS(R.dimen.eighty_eight, listOf(0.7f, 0.56f, 0.8f, 0.62f, 0.74f), listOf(0.42f, 0.34f, 0.48f, 0.38f, 0.44f)),

    /** Messages: the time, then a voice message with its play button, or the two lines of a text. */
    MESSAGES(R.dimen.eighty_two, listOf(0.62f, 0.88f, 0.54f, 0.46f, 0.76f), listOf(0f, 0.62f, 0.38f, 0f, 0.48f)),

    /** Notice board and PTM: the title of a notice or a meeting, and its text. */
    NOTICES(R.dimen.eighty_eight, listOf(0.72f, 0.56f, 0.8f, 0.62f, 0.7f), listOf(0.46f, 0.36f, 0.52f, 0.4f, 0.44f)),

    /** Fees: two rows of three pages. */
    PAGES(R.dimen.zero, emptyList()),

    /** PTM: the slots of a day, three in a row. */
    SLOTS(R.dimen.fourty_eight, emptyList()),

    /** Quiz: a blank answer sheet, two columns of numbers with the bubbles A to D. */
    ANSWERS(R.dimen.fifty_two, emptyList()),

    /** Timetable: the seven days of a week next to each other, the chosen one with a colour. */
    WEEK(R.dimen.sixty, emptyList())
}

/** Pale outlines of the rows that will stand here once the school publishes something. */
class GhostRowsView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var rows = GhostRows.TIMETABLE
    private var column = 0

    private val gutter = resources.getDimension(R.dimen.sixteen)
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = resources.getDimension(R.dimen.one_point_five)
    }
    private val fill = Paint()
    private val dashes = DashPathEffect(
        floatArrayOf(resources.getDimension(R.dimen.four), resources.getDimension(R.dimen.three)), 0f
    )
    private val page = Path()
    private val letters by lazy {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = resources.getDimension(R.dimen.twele)
            typeface = ResourcesCompat.getFont(context, R.font.app_font_medium)
        }
    }
    private val fileSign = ContextCompat.getDrawable(context, R.drawable.ic_sc_download_simple_bold)?.mutate()
    private val playSign = ContextCompat.getDrawable(context, R.drawable.ic_sc_play_fill)?.mutate()
    private val moveSign = ContextCompat.getDrawable(context, R.drawable.ic_sc_arrow_up_right)?.mutate()

    /** [column] is the chosen day of [GhostRows.WEEK]. */
    fun show(rows: GhostRows, column: Int = 0) {
        this.rows = rows
        this.column = column
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (rows == GhostRows.ANSWERS) return drawAnswerSheet(canvas) // letters cannot be mirrored
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        if (rows == GhostRows.PAGES) return drawBoxes(canvas, R.dimen.twele, PAGE_ALPHAS) { width -> width * 4 / 3 }
        if (rows == GhostRows.SLOTS) {
            return drawBoxes(canvas, R.dimen.ten, SLOT_ALPHAS) { resources.getDimension(rows.rowHeight) }
        }
        if (rows == GhostRows.STOPS) return drawRoute(canvas)
        if (rows == GhostRows.WEEK) return drawWeek(canvas)
        val rowHeight = resources.getDimension(rows.rowHeight)
        if (rows in ROWS_WITH_TOP_LINE) {
            use(R.color.sc_nav_hairline, alpha = 1f)
            canvas.drawLine(gutter, 0f, width - gutter, 0f, outline)
        }
        rows.names.indices.forEach { row ->
            drawRow(canvas, row, row * rowHeight, rowHeight, alpha = 1f - row * MOST_FADED / rows.names.lastIndex)
        }
    }

    private fun drawRow(canvas: Canvas, row: Int, top: Float, rowHeight: Float, alpha: Float) {
        val middle = top + rowHeight / 2
        val bottom = top + rowHeight
        val hasDetail = rows.details.getOrElse(row) { 0f } > 0f
        use(R.color.sc_radio_ring, alpha)
        val start = when (rows) {
            GhostRows.FILES -> drawFoldedPage(canvas, middle)
            GhostRows.TASKS -> drawTickBox(canvas, middle)
            GhostRows.BOOKS -> drawSpine(canvas, middle)
            GhostRows.LOANS -> drawMove(canvas, middle, isBack = row % 2 == 1)
            GhostRows.SKILLS -> drawLetterTiles(canvas, middle)
            GhostRows.MESSAGES -> drawTime(canvas, middle, alpha, isVoice = !hasDetail)
            else -> gutter
        }
        val room = drawEnd(canvas, middle, end = width - gutter) - start
        val name = start + room * rows.names[row]
        if (!hasDetail) {
            canvas.drawLine(start, middle, name, middle, outline)
        } else {
            val half = resources.getDimension(R.dimen.eight)
            canvas.drawLine(start, middle - half, name, middle - half, outline)
            use(R.color.sc_nav_hairline, alpha)
            canvas.drawLine(start, middle + half, start + room * rows.details[row], middle + half, outline)
        }
        use(R.color.sc_nav_hairline, alpha)
        canvas.drawLine(gutter, bottom, width - gutter, bottom, outline)
    }

    /** The buttons, amount or tag of a row that ends at [end]. Returns where the room for its lines ends. */
    private fun drawEnd(canvas: Canvas, middle: Float, end: Float): Float {
        val gap = resources.getDimension(R.dimen.twele)
        return when (rows) {
            GhostRows.TIMETABLE -> {
                val start = end - resources.getDimension(R.dimen.one_twenty)
                drawBox(canvas, start, middle, end, R.dimen.fourty_eight, R.dimen.eight, isDashed = true)
                start - gap
            }

            GhostRows.MARKS -> {
                val button = resources.getDimension(R.dimen.fifty_two)
                val second = end - button - gap
                drawBox(canvas, end - button, middle, end, R.dimen.thirty_eight, R.dimen.six)
                drawBox(canvas, second - button, middle, second, R.dimen.thirty_eight, R.dimen.six)
                second - button - gap
            }

            GhostRows.RECEIPTS -> {
                val button = end - resources.getDimension(R.dimen.thirty_six)
                val amountEnd = button - resources.getDimension(R.dimen.eighteen)
                val amountStart = amountEnd - resources.getDimension(R.dimen.fifty_eight)
                drawBox(canvas, button, middle, end, R.dimen.thirty_six, R.dimen.eight)
                drawSign(canvas, fileSign, (button + end) / 2, middle)
                canvas.drawLine(amountStart, middle, amountEnd, middle, outline)
                amountStart - gap
            }

            GhostRows.TRANSACTIONS -> {
                val start = end - resources.getDimension(R.dimen.seventy_two)
                val amount = middle - resources.getDimension(R.dimen.fourteen)
                val tag = middle + resources.getDimension(R.dimen.five)
                canvas.drawLine(start, amount, end, amount, outline)
                drawBox(
                    canvas, end - resources.getDimension(R.dimen.fifty_eight), tag, end,
                    R.dimen.eighteen, R.dimen.four, isDashed = true
                )
                start - gap
            }

            GhostRows.BOOKS -> {
                val start = end - resources.getDimension(R.dimen.seventy_six)
                drawBox(canvas, start, middle, end, R.dimen.twenty_four, R.dimen.twele, isDashed = true)
                start - gap
            }

            GhostRows.LOANS -> {
                val start = end - resources.getDimension(R.dimen.fourty_six)
                canvas.drawLine(start, middle, end, middle, outline)
                start - gap
            }

            GhostRows.FILES, GhostRows.TASKS, GhostRows.SKILLS, GhostRows.MESSAGES, GhostRows.NOTICES,
            GhostRows.STOPS, GhostRows.PAGES, GhostRows.SLOTS, GhostRows.ANSWERS, GhostRows.WEEK -> end
        }
    }

    /** A page with one round corner. Returns where the lines after it start. */
    private fun drawFoldedPage(canvas: Canvas, middle: Float): Float {
        val end = gutter + resources.getDimension(R.dimen.thirty_two)
        val half = resources.getDimension(R.dimen.twenty)
        val small = resources.getDimension(R.dimen.four)
        val fold = resources.getDimension(R.dimen.eleven)
        val corners = floatArrayOf(small, small, fold, fold, small, small, small, small)
        page.rewind()
        page.addRoundRect(gutter, middle - half, end, middle + half, corners, Path.Direction.CW)
        canvas.drawPath(page, outline)
        return end + resources.getDimension(R.dimen.sixteen)
    }

    /** Returns where the lines after it start. */
    private fun drawTickBox(canvas: Canvas, middle: Float): Float {
        val end = gutter + resources.getDimension(R.dimen.twenty_two)
        drawBox(canvas, gutter, middle, end, R.dimen.twenty_two, R.dimen.six)
        return end + resources.getDimension(R.dimen.fourteen)
    }

    /** Returns where the lines after it start. */
    private fun drawSpine(canvas: Canvas, middle: Float): Float {
        val end = gutter + resources.getDimension(R.dimen.ten)
        drawBox(canvas, gutter, middle, end, R.dimen.fourty_six, R.dimen.three)
        return end + resources.getDimension(R.dimen.fourteen)
    }

    /** Returns where the lines after it start. */
    private fun drawMove(canvas: Canvas, middle: Float, isBack: Boolean): Float {
        val radius = resources.getDimension(R.dimen.nineteen)
        val center = gutter + radius
        canvas.drawCircle(center, middle, radius, outline)
        canvas.withRotation(if (isBack) HALF_TURN else 0f, center, middle) { drawSign(this, moveSign, center, middle) }
        return center + radius + resources.getDimension(R.dimen.fourteen)
    }

    /** Four small boxes, two by two. Returns where the lines after them start. */
    private fun drawLetterTiles(canvas: Canvas, middle: Float): Float {
        val tile = resources.getDimension(R.dimen.twenty)
        val step = resources.getDimension(R.dimen.twenty_four)
        for (start in listOf(gutter, gutter + step)) {
            drawBox(canvas, start, middle - step / 2, start + tile, R.dimen.twenty, R.dimen.four)
            drawBox(canvas, start, middle + step / 2, start + tile, R.dimen.twenty, R.dimen.four)
        }
        return gutter + step + tile + resources.getDimension(R.dimen.fourteen)
    }

    /** The time in two lines, and the play button of a voice message. Returns where the lines after them start. */
    private fun drawTime(canvas: Canvas, middle: Float, alpha: Float, isVoice: Boolean): Float {
        val half = resources.getDimension(R.dimen.eight)
        val start = gutter + resources.getDimension(R.dimen.fifty_eight)
        canvas.drawLine(gutter, middle - half, gutter + resources.getDimension(R.dimen.thirty_eight), middle - half, outline)
        use(R.color.sc_nav_hairline, alpha)
        canvas.drawLine(gutter, middle + half, gutter + resources.getDimension(R.dimen.twenty_two), middle + half, outline)
        use(R.color.sc_radio_ring, alpha)
        if (!isVoice) return start
        val radius = resources.getDimension(R.dimen.nineteen)
        canvas.drawCircle(start + radius, middle, radius, outline)
        drawSign(canvas, playSign, start + radius, middle)
        return start + 2 * radius + resources.getDimension(R.dimen.twele)
    }

    private fun drawBox(
        canvas: Canvas, start: Float, middle: Float, end: Float,
        @DimenRes height: Int, @DimenRes corner: Int, isDashed: Boolean = false
    ) {
        val half = resources.getDimension(height) / 2
        val radius = resources.getDimension(corner)
        outline.pathEffect = if (isDashed) dashes else null
        canvas.drawRoundRect(start, middle - half, end, middle + half, radius, radius, outline)
        outline.pathEffect = null
    }

    private fun drawSign(canvas: Canvas, sign: Drawable?, center: Float, middle: Float) {
        val half = resources.getDimensionPixelSize(R.dimen.eight)
        val x = center.toInt()
        val y = middle.toInt()
        sign?.setBounds(x - half, y - half, x + half, y + half)
        sign?.setTint(outline.color)
        sign?.draw(canvas)
    }

    /** Dashed boxes, three in a row, one for each of [alphas]. */
    private fun drawBoxes(canvas: Canvas, @DimenRes space: Int, alphas: List<Float>, heightOf: (Float) -> Float) {
        val gap = resources.getDimension(space)
        val radius = resources.getDimension(R.dimen.eight)
        val edge = outline.strokeWidth / 2 // the outline stays inside the view
        val boxWidth = (width - 2 * gutter - (BOXES_IN_ROW - 1) * gap) / BOXES_IN_ROW
        val boxHeight = heightOf(boxWidth)
        outline.pathEffect = dashes
        alphas.forEachIndexed { box, alpha ->
            val start = gutter + box % BOXES_IN_ROW * (boxWidth + gap)
            val top = edge + box / BOXES_IN_ROW * (boxHeight + gap)
            use(R.color.sc_radio_ring, alpha)
            canvas.drawRoundRect(start, top, start + boxWidth, top + boxHeight, radius, radius, outline)
        }
        outline.pathEffect = null
    }

    private fun drawAnswerSheet(canvas: Canvas) {
        val rowHeight = resources.getDimension(rows.rowHeight)
        val space = resources.getDimension(R.dimen.thirty_six)
        val columnWidth = (width - 2 * gutter - space) / 2
        val number = resources.getDimension(R.dimen.twenty)
        val step = (columnWidth - number) / OPTIONS.length
        val radius = minOf(resources.getDimension(R.dimen.twenty_seven), step - outline.strokeWidth * 2) / 2
        val half = (letters.descent() + letters.ascent()) / 2 // from the middle of a letter to its line
        use(R.color.sc_nav_hairline, alpha = 1f)
        canvas.drawLine(gutter, 0f, width - gutter, 0f, outline)
        SHEET_ALPHAS.forEachIndexed { row, alpha ->
            val middle = row * rowHeight + rowHeight / 2
            use(R.color.sc_radio_ring, alpha)
            letters.color = ContextCompat.getColor(context, R.color.sc_ink_disabled)
            letters.alpha = (alpha * OPAQUE).toInt()
            for (column in 0..1) {
                val start = gutter + column * (columnWidth + space)
                val question = row + 1 + column * SHEET_ALPHAS.size
                canvas.drawText(question.toString(), start + number / 2, middle - half, letters)
                OPTIONS.forEachIndexed { option, letter ->
                    val center = start + columnWidth - radius - outline.strokeWidth - (OPTIONS.lastIndex - option) * step
                    canvas.drawCircle(center, middle, radius, outline)
                    canvas.drawText(letter.toString(), center, middle - half, letters)
                }
            }
            use(R.color.sc_nav_hairline, alpha)
            canvas.drawLine(gutter, (row + 1) * rowHeight, width - gutter, (row + 1) * rowHeight, outline)
        }
    }

    private fun drawRoute(canvas: Canvas) {
        val rowHeight = resources.getDimension(rows.rowHeight)
        val radius = resources.getDimension(R.dimen.seven)
        val first = resources.getDimension(R.dimen.seven)
        val second = resources.getDimension(R.dimen.twenty_two)
        val timeEnd = gutter + resources.getDimension(R.dimen.sixty_two)
        val stop = timeEnd + resources.getDimension(R.dimen.twenty_seven)
        val start = timeEnd + resources.getDimension(R.dimen.fifty_four)
        val room = width - gutter - start
        rows.names.indices.forEach { row ->
            val top = row * rowHeight
            val alpha = 1f - row * MOST_FADED_STOP / rows.names.lastIndex
            use(R.color.sc_radio_ring, alpha)
            canvas.drawLine(timeEnd - resources.getDimension(R.dimen.fourty_six), top + first, timeEnd, top + first, outline)
            canvas.drawLine(start, top + first, start + room * rows.names[row], top + first, outline)
            canvas.drawCircle(stop, top + radius + outline.strokeWidth, radius, outline)
            page.rewind()
            page.moveTo(stop, top + 2 * (radius + outline.strokeWidth))
            page.lineTo(stop, top + rowHeight)
            outline.pathEffect = dashes
            canvas.drawPath(page, outline)
            outline.pathEffect = null
            use(R.color.sc_nav_hairline, alpha)
            canvas.drawLine(timeEnd - resources.getDimension(R.dimen.twenty_eight), top + second, timeEnd, top + second, outline)
            canvas.drawLine(start, top + second, start + room * rows.details[row], top + second, outline)
        }
    }

    private fun drawWeek(canvas: Canvas) {
        val rowHeight = resources.getDimension(rows.rowHeight)
        val dayWidth = width.toFloat() / DAYS
        val tint = ContextCompat.getColor(context, R.color.sc_primary_soft)
        WEEK_ALPHAS.forEachIndexed { row, alpha ->
            val top = row * rowHeight
            val bottom = top + rowHeight
            fill.color = tint
            fill.alpha = (Color.alpha(tint) * alpha).toInt()
            canvas.drawRect(column * dayWidth, top, (column + 1) * dayWidth, bottom, fill)
            use(R.color.sc_nav_hairline, alpha)
            for (day in 1 until DAYS) canvas.drawLine(day * dayWidth, top, day * dayWidth, bottom, outline)
            canvas.drawLine(0f, bottom, width.toFloat(), bottom, outline)
        }
    }

    private fun use(color: Int, alpha: Float) {
        outline.color = ContextCompat.getColor(context, color)
        outline.alpha = (alpha * OPAQUE).toInt()
    }

    private companion object {
        const val OPAQUE = 255
        const val MOST_FADED = 0.75f // of the last row
        const val MOST_FADED_STOP = 0.87f
        const val BOXES_IN_ROW = 3
        const val HALF_TURN = 180f
        val ROWS_WITH_TOP_LINE = setOf(
            GhostRows.FILES, GhostRows.TASKS, GhostRows.BOOKS, GhostRows.LOANS, GhostRows.MESSAGES,
            GhostRows.NOTICES
        )
        const val DAYS = 7
        val WEEK_ALPHAS = listOf(1f, 0.9f, 0.76f, 0.6f, 0.43f, 0.27f, 0.13f) // one for each row
        const val OPTIONS = "ABCD"
        val SHEET_ALPHAS = listOf(1f, 0.88f, 0.74f, 0.6f, 0.45f, 0.3f, 0.16f) // one for each row
        val PAGE_ALPHAS = listOf(1f, 0.9f, 0.8f, 0.55f, 0.42f, 0.3f)
        val SLOT_ALPHAS = listOf(1f, 0.8f, 0.58f, 0.36f, 0.17f).flatMap { listOf(it, it, it) } // one for each row
    }
}
