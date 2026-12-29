package com.vs.schoolmessenger.Parent.BusTracking

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.vs.schoolmessenger.Parent.BusTracking.Model.BusList.BusListData
import com.vs.schoolmessenger.Parent.BusTracking.Model.LiveBus.BusStop
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.FeeDetails.FeeState
import com.vs.schoolmessenger.Parent.FeeDetails.showTag
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.databinding.LiveBusTrackingBinding

/** The sheet over the map: the bus, its next stop, and every stop of the journey. */
class BusProgressSheet(private val binding: LiveBusTrackingBinding, private val stops: List<BusStop>) {

    private val context = binding.root.context
    private val behavior = BottomSheetBehavior.from(binding.bottomSheet)
    private var pulse: ValueAnimator? = null

    fun show(bus: BusListData?, onRefresh: () -> Unit) {
        behavior.state = BottomSheetBehavior.STATE_COLLAPSED
        binding.mapCoordinatorLayout.addOnLayoutChangeListener { area, _, top, _, bottom, _, oldTop, _, oldBottom ->
            // a new size may not be set while the page is still being laid out
            if (bottom - top != oldBottom - oldTop) area.post { shareSpace(bottom - top) }
        }

        binding.tvBusNumber.text =
            listOfNotNull(context.getString(R.string.bus), LibUtils.clean(bus?.vehicle_no)).joinToString(" ")
        binding.tagLive.root.showTag(context.getString(R.string.live), FeeState.GOOD)
        binding.lytBus.stackOnLargeText()
        binding.tvRouteName.showOrHide(LibUtils.clean(bus?.route_name))
        binding.lytEnds.stackOnLargeText()
        binding.lytJourney.isVisible = stops.isNotEmpty()
        binding.tvFromStop.text = stops.firstOrNull()?.name
        binding.tvToStop.text = stops.lastOrNull()?.name
        binding.imgRefresh.setOnClickListener {
            it.animate().rotationBy(FULL_TURN).setDuration(TURN_TIME)
            onRefresh()
        }
        showProgress(NOT_STARTED)
    }

    /** Where there is little space under the header, the closed sheet leaves half of it for the map. */
    private fun shareSpace(height: Int) {
        val resources = context.resources
        behavior.peekHeight = minOf(resources.getDimensionPixelSize(R.dimen.three_twenty), height / 2)
        binding.mapView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            // the map stays visible behind the round corners of the sheet
            bottomMargin = behavior.peekHeight - resources.getDimensionPixelSize(R.dimen.twenty_eight)
        }
    }

    /** [reached] is the index of the last stop the bus was at. */
    fun showProgress(reached: Int) {
        stopPulse()
        binding.routeStopsContainer.removeAllViews()
        binding.tvNextStop.text = (stops.getOrNull(reached + 1) ?: stops.lastOrNull())?.name
        stops.forEachIndexed { index, stop ->
            val place = RouteStop(
                isFirst = index == 0, isLast = index == stops.lastIndex,
                isReached = index <= reached, isBusHere = index == reached, isMyStop = stop.isMyStop
            )
            binding.routeStopsContainer.addStop(LibUtils.clean(stop.time), stop.name, null, place)?.let(::startPulse)
        }
    }

    fun open() {
        behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }

    fun stopPulse() {
        pulse?.cancel()
        pulse = null
    }

    private fun startPulse(sign: View) {
        pulse = ObjectAnimator.ofPropertyValuesHolder(
            sign,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, LARGEST, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, LARGEST, 1f)
        ).apply {
            duration = PULSE_TIME
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private companion object {
        const val NOT_STARTED = -1
        const val FULL_TURN = 360f
        const val TURN_TIME = 600L
        const val PULSE_TIME = 900L
        const val LARGEST = 1.15f
    }
}
