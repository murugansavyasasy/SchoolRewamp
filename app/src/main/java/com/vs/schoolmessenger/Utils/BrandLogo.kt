package com.vs.schoolmessenger.Utils

import android.view.ViewGroup
import android.widget.ImageView
import com.vs.schoolmessenger.BuildConfig

/**
 * Header logo on the sign-in screens. The default build's square logo file is cropped (centerCrop, in XML) to
 * its wordmark band; a white-label school's logo is a full crest, so it is shown whole at the same height.
 * Same flavor switch as the Splash (`BuildConfig.BASE_APP`).
 */
fun ImageView.showWholeLogoForWhiteLabel() {
    if (BuildConfig.BASE_APP) return
    scaleType = ImageView.ScaleType.FIT_CENTER
    adjustViewBounds = true
    (layoutParams as? ViewGroup.MarginLayoutParams)?.let { params ->
        params.width = ViewGroup.LayoutParams.WRAP_CONTENT
        params.marginStart = 0 // the negative margin only offsets the default file's empty side band
        layoutParams = params
    }
}
