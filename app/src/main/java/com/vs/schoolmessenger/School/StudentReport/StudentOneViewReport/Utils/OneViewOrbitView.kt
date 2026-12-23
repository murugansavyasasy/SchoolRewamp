package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Listener.OneViewSectionClickListener
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView.OneViewSection
import com.vs.schoolmessenger.databinding.ItemOneViewSectionBinding
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * One View overview: the student photo in the middle and the report sections on a circle around it
 * (first one on top, then clockwise), joined by dotted spokes. The circle shrinks on narrow screens.
 */
class OneViewOrbitView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    ViewGroup(context, attrs) {

    private val density = resources.displayMetrics.density
    private val maxRadius = 130 * density
    private val photoSize = (121 * density).toInt()      // 108 photo + white and grey rings
    private val buttonHalf = 30 * density
    private var radius = maxRadius
    private var centerX = 0f
    private var centerY = 0f

    private val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.sr_spoke)
    }

    private val initialView = TextView(context).apply {
        gravity = Gravity.CENTER
        textAlignment = View.TEXT_ALIGNMENT_CENTER
        includeFontPadding = false
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_bold)
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 42f)
        setTextColor(ContextCompat.getColor(context, R.color.sr_photo_initial))
        setBackgroundResource(R.drawable.bg_sr_photo_circle)
    }
    private val photoView = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val photoFrame = FrameLayout(context).apply {
        setBackgroundResource(R.drawable.bg_sr_photo_ring)
        elevation = 8 * density
        val pad = (6.5f * density).toInt()
        setPadding(pad, pad, pad, pad)
        addView(initialView)
        addView(photoView)
    }
    private val sectionViews = mutableListOf<View>()

    init {
        setWillNotDraw(false)
        clipChildren = false
        clipToPadding = false
        addView(photoFrame)
    }

    fun setSections(sections: List<OneViewSection>, listener: OneViewSectionClickListener) {
        sectionViews.forEach { removeView(it) }
        sectionViews.clear()
        val inflater = LayoutInflater.from(context)
        sections.forEach { section ->
            val item = ItemOneViewSectionBinding.inflate(inflater, this, false)
            item.imgSectionIcon.setImageResource(section.iconRes)
            item.lblSectionName.setText(section.titleRes)
            item.root.setOnClickListener { listener.onSectionClick(section) }
            sectionViews.add(item.root)
            addView(item.root)
        }
    }

    /** Photo when there is one; the first letter of the name stays visible behind it. */
    fun setStudent(name: String, photoUrl: String?) {
        initialView.text = name.trim().firstOrNull()?.uppercase().orEmpty()
        photoView.visibility = if (photoUrl.isNullOrBlank()) View.GONE else View.VISIBLE
        if (!photoUrl.isNullOrBlank()) Glide.with(photoView).load(photoUrl).circleCrop().into(photoView)
    }

    /** The sections open out one after the other, once, when the page is ready. */
    fun playOpen() {
        sectionViews.forEachIndexed { index, view ->
            view.alpha = 0f
            view.scaleX = 0.7f
            view.scaleY = 0.7f
            view.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setStartDelay(120L + index * 45L).setDuration(280L)
                .setInterpolator(DecelerateInterpolator()).start()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        sectionViews.forEach {
            it.measure(
                MeasureSpec.makeMeasureSpec(it.layoutParams.width, MeasureSpec.EXACTLY), unspecified
            )
        }
        val photoSpec = MeasureSpec.makeMeasureSpec(photoSize, MeasureSpec.EXACTLY)
        photoFrame.measure(photoSpec, photoSpec)

        val itemWidth = sectionViews.maxOfOrNull { it.measuredWidth } ?: 0
        val itemHeight = sectionViews.maxOfOrNull { it.measuredHeight } ?: 0
        radius = min(maxRadius, (width - itemWidth) / 2f)
        centerX = width / 2f
        centerY = 12 * density + buttonHalf + radius
        setMeasuredDimension(width, (centerY + radius - buttonHalf + itemHeight).toInt())
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val half = photoSize / 2
        val cx = centerX.toInt()
        val cy = centerY.toInt()
        photoFrame.layout(cx - half, cy - half, cx - half + photoSize, cy - half + photoSize)
        sectionViews.forEachIndexed { index, view ->
            val angle = angleOf(index)
            val x = centerX + radius * cos(angle) - view.measuredWidth / 2f
            val y = centerY + radius * sin(angle) - buttonHalf
            view.layout(x.toInt(), y.toInt(), x.toInt() + view.measuredWidth, y.toInt() + view.measuredHeight)
        }
    }

    // Clockwise from the top; mirrored in right-to-left languages
    private fun angleOf(index: Int): Float {
        val step = 2 * PI / sectionViews.size.coerceAtLeast(1) * index
        return (-PI / 2 + if (layoutDirection == LAYOUT_DIRECTION_RTL) -step else step).toFloat()
    }

    override fun onDraw(canvas: Canvas) {
        val dot = 0.8f * density
        for (index in sectionViews.indices) {
            val angle = angleOf(index)
            var distance = 62.5f * density
            while (distance <= radius - 32 * density) {
                canvas.drawCircle(
                    centerX + distance * cos(angle), centerY + distance * sin(angle), dot, spokePaint
                )
                distance += 6 * density
            }
        }
    }
}
