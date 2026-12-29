package com.vs.schoolmessenger.Parent.BusTracking

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DimenRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import com.vs.schoolmessenger.Parent.BusTracking.Model.BusList.BusListData
import com.vs.schoolmessenger.Parent.BusTracking.Model.BusList.StoppingPoint
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.FeeDetails.FeeState
import com.vs.schoolmessenger.Parent.FeeDetails.showTag
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.BusListItemBinding
import com.vs.schoolmessenger.databinding.ItemBusJourneyBinding
import com.vs.schoolmessenger.databinding.ItemRouteStopBinding
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

/** The journey_type of the API. */
object BusJourney {
    const val PICKUP = "PICKING"
    const val DROP = "DROPPING"
}

/** Parent login: the token of the child, staff login: the token of the staff member. */
fun Context.busAccessToken(): String? =
    if (Constant.isParentChoose) SharedPreference.getChildDetails(this)?.access_token
    else SharedPreference.getStaffDetails(this)?.access_token

/** Where a stop stands on the route, and whether the bus was there. */
class RouteStop(
    val isFirst: Boolean, val isLast: Boolean,
    val isReached: Boolean = false, val isBusHere: Boolean = false, val isMyStop: Boolean = false
) {
    val isNextReached: Boolean get() = isReached && !isBusHere

    companion object {
        val FIRST = RouteStop(isFirst = true, isLast = false)
    }
}

/** [hasStops] is false for a tracking company that has its own page. [onTrack] gets the journey_type. */
fun BusListItemBinding.show(route: BusListData, hasStops: Boolean, onTrack: (String) -> Unit) {
    val context = root.context
    tvRoute.showOrHide(LibUtils.clean(route.route_name))
    tvBus.showOrHide(LibUtils.clean(route.vehicle_reg_no)?.let {
        context.joinWithLine(listOf(context.getString(R.string.bus), leftToRight(it)))
    })
    val myStop = LibUtils.clean(route.stop_name)
    lytMyStop.isVisible = myStop != null
    tvMyStop.text = myStop
    tvMyStop.showStartIcon(R.drawable.ic_sc_map_pin_fill, size = R.dimen.twenty)

    val pickup = LibUtils.clean(route.tentative_pickup_time)
    val drop = LibUtils.clean(route.tentative_drop_time)
    lytTimes.stackOnLargeText()
    lytTimes.isVisible = pickup != null || drop != null
    lytPickup.isVisible = pickup != null
    lytDrop.isVisible = drop != null
    tvPickupTime.text = leftToRight(pickup)
    tvDropTime.text = leftToRight(drop)

    lytButtons.stackOnLargeText()
    btnPickup.setOnClickListener { onTrack(BusJourney.PICKUP) }
    btnDrop.setOnClickListener { onTrack(BusJourney.DROP) }

    val journeys = route.stopping_points.orEmpty().takeIf { hasStops }.orEmpty()
    fun journey(type: String) = journeys.firstOrNull { it.journey_type.equals(type, ignoreCase = true) }
    lytPickupStops.show(R.string.bus_pickup_route, journey(BusJourney.PICKUP), route.stop_id)
    lytDropStops.show(R.string.bus_drop_route, journey(BusJourney.DROP), route.stop_id)
    if (lytPickupStops.root.isVisible) lytPickupStops.open(true)
}

private fun ItemBusJourneyBinding.show(@StringRes title: Int, journey: StoppingPoint?, myStopId: String?) {
    root.isVisible = journey != null
    if (journey == null) return
    tvJourney.setText(title)
    val times = listOfNotNull(LibUtils.clean(journey.start_time), LibUtils.clean(journey.end_time))
    tvJourneyTime.showOrHide(leftToRight(times.joinToString(" – ")))
    showDays(journey.working_days.orEmpty())
    val stops = journey.stops.orEmpty()
    stops.forEachIndexed { index, stop ->
        lytStops.addStop(
            LibUtils.clean(stop.stop_time), stop.stop_name, LibUtils.clean(stop.landmark),
            RouteStop(index == 0, index == stops.lastIndex, isMyStop = stop.stop_id != null && stop.stop_id == myStopId)
        )
    }
    btnJourney.setOnClickListener { open(!lytStops.isVisible) }
    open(false)
}

private fun ItemBusJourneyBinding.open(isOpen: Boolean) {
    lytStops.isVisible = isOpen
    imgCaret.animate().rotation(if (isOpen) HALF_TURN else 0f)
}

/** [days] are English names of the API, like "MONDAY". */
private fun ItemBusJourneyBinding.showDays(days: List<String>) {
    lytDays.isVisible = days.isNotEmpty()
    val locale = ScPickerSheet.localeOf(root.context)
    days.forEach { name ->
        val day = DayOfWeek.values().firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
        val chip = LayoutInflater.from(root.context).inflate(R.layout.item_day_buslist, lytDays, false) as TextView
        chip.text = day?.getDisplayName(TextStyle.SHORT, locale) ?: name
        chip.isSelected = day == LocalDate.now().dayOfWeek
        lytDays.addView(chip)
    }
}

/** Adds a stop to the route. Returns its sign when the bus is there. */
fun LinearLayout.addStop(time: String?, name: String?, landmark: String?, stop: RouteStop): ImageView? {
    val row = ItemRouteStopBinding.inflate(LayoutInflater.from(context), this, true)
    row.showTime(time)
    row.tvStop.text = name
    row.tvLandmark.showOrHide(landmark)
    row.tvStop.setTextColor(ContextCompat.getColor(context, if (stop.isBusHere) R.color.sc_primary_strong else R.color.sc_ink))
    row.tagStop.root.showTag(
        when {
            stop.isBusHere -> context.getString(R.string.now)
            stop.isMyStop -> context.getString(R.string.your_stop)
            else -> null
        },
        if (stop.isBusHere) FeeState.GOOD else FeeState.WAITING
    )
    row.vLine.show(stop)
    row.imgStop.showStop(stop)
    return row.imgStop.takeIf { stop.isBusHere }
}

/** "07:40 AM" as "07:40" over "AM". With a large font there is no room beside the line, so it goes over the name. */
private fun ItemRouteStopBinding.showTime(time: String?) {
    val parts = time.orEmpty().trim().split(" ", limit = 2)
    tvTime.text = leftToRight(parts.first())
    tvTimeHalf.showOrHide(parts.getOrNull(1))
    val isLarge = root.context.isLargeText
    lytTime.isVisible = !isLarge
    tvTimeOverName.showOrHide(leftToRight(time).takeIf { isLarge })
}

private fun ImageView.showStop(stop: RouteStop) = when {
    stop.isBusHere -> showSign(R.drawable.ic_sc_bus_duo, R.color.white, R.dimen.six, R.drawable.sc_msg_round_primary)
    stop.isMyStop -> showSign(R.drawable.ic_sc_map_pin_fill, R.color.sc_primary_strong, R.dimen.two, R.drawable.sc_pt_dot)
    stop.isReached -> showSign(R.drawable.sc_pt_dot, R.color.sc_success, R.dimen.seven)
    else -> showSign(R.drawable.sc_timeline_ring, null, R.dimen.six)
}

private fun ImageView.showSign(
    @DrawableRes sign: Int, @ColorRes color: Int?, @DimenRes space: Int, @DrawableRes circle: Int = 0
) {
    setImageResource(sign)
    imageTintList = color?.let { ColorStateList.valueOf(ContextCompat.getColor(context, it)) }
    setPadding(resources.getDimensionPixelSize(space))
    setBackgroundResource(circle)
}

private const val HALF_TURN = 180f
