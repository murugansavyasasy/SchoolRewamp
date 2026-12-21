package com.vs.schoolmessenger.Utils

import android.widget.ImageView
import android.widget.RatingBar
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** Redesign star row driving a (hidden) RatingBar: tapping star N sets the bar's rating to N, which runs the
 *  screen's existing rating listener; [render] paints stars 1..rating yellow, the rest grey. */
object RatingStars {
    fun attach(stars: List<ImageView>, ratingBar: RatingBar) {
        stars.forEachIndexed { index, star ->
            star.setOnClickListener {
                ratingBar.rating = (index + 1).toFloat()
                render(stars, index + 1)
            }
        }
        render(stars, ratingBar.rating.toInt())
    }

    fun render(stars: List<ImageView>, rating: Int) {
        stars.forEachIndexed { index, star ->
            star.imageTintList = ContextCompat.getColorStateList(
                star.context, if (index < rating) R.color.sc_yellow else R.color.sc_star_empty
            )
            star.isSelected = index < rating
        }
    }
}
