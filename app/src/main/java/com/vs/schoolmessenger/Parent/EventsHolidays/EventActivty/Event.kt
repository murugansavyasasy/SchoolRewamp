package com.vs.schoolmessenger.Parent.EventsHolidays.EventActivty

import android.util.TypedValue
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventBoard
import com.vs.schoolmessenger.School.Event.EventDetail
import com.vs.schoolmessenger.School.Event.Model.SchoolEventResponse
import com.vs.schoolmessenger.School.Event.inWords
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.backToParentDashboard
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.EventRewampBinding
import com.vs.schoolmessenger.databinding.ItemEventFreeDayBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/** The events of the school for the chosen child. */
class Event : BaseActivity<EventRewampBinding>() {

    override fun getViewBinding(): EventRewampBinding = EventRewampBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private lateinit var board: EventBoard

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        keepContentAboveKeyboard()
        onBackPressedDispatcher.addCallback(this) { backToParentDashboard() }
        board = EventBoard(
            binding.board, binding.toolbarLayout.imgSearchToolBar,
            onOpen = { event, category -> EventDetail.open(this, event, category, isForChild = true) },
            onTryAgain = ::loadEvents
        )

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.IsGetEventReport?.observe(this, ::onLoaded)
        }
        loadEvents()
    }

    private fun loadEvents() {
        Constant.showLoading(this)
        appViewModel?.IsGetEventReport(SharedPreference.getChildDetails(this)?.access_token.orEmpty(), this)
    }

    private fun onLoaded(answer: SchoolEventResponse?) {
        Constant.hideLoading(this)
        board.show(answer)
        if (answer?.status == true && !answer.data.isNullOrEmpty()) addRewardPoints()
        when {
            board.hasEvents -> markEventOfNotification()
            answer != null -> showNoEvents(answer.message)
        }
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@Event))
            addProperty(APIKeyNames.activity, Constant.add_points_view_events)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", request, this)
    }

    private fun markEventOfNotification() {
        val eventId = intent.getStringExtra(Constant.header_id) ?: return
        board.mark(eventId)
        lifecycleScope.launch {
            delay(Constant.TIME_OUT)
            board.mark(null)
        }
    }

    private fun showNoEvents(message: String?) {
        binding.board.root.isVisible = false
        binding.lytNoEvents.isVisible = true
        binding.lblNoEvents.text = message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_found)
        binding.lytDays.removeAllViews()
        val today = LocalDate.now()
        DAY_ALPHAS.forEachIndexed { index, alpha -> addFreeDay(today.plusDays(index.toLong()), index == 0, alpha) }
    }

    private fun addFreeDay(day: LocalDate, isToday: Boolean, alpha: Float) {
        val view = ItemEventFreeDayBinding.inflate(layoutInflater, binding.lytDays, true)
        view.lblMonth.isVisible = isToday || day.dayOfMonth == 1
        view.lblMonth.text = day.inWords(this, "MMMM yyyy")
        view.lblDay.text = day.dayOfMonth.toString()
        view.lblWeekday.text = day.inWords(this, "EEE")
        view.root.alpha = alpha
        view.vwToday.isVisible = isToday
        if (!isToday) return
        val brand = ContextCompat.getColor(this, R.color.sc_primary_strong)
        view.lblDay.setBackgroundResource(R.drawable.sc_nb_dot_start)
        view.lblDay.setTextColor(ContextCompat.getColor(this, R.color.white))
        view.lblDay.setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.eighteen_sp))
        val semibold = ResourcesCompat.getFont(this, R.font.app_font_semibold)
        listOf(view.lblDay, view.lblWeekday).forEach { it.typeface = semibold }
        view.lblWeekday.setTextColor(brand)
        view.vwLine.setBackgroundColor(brand)
        view.vwLine.updateLayoutParams<ViewGroup.LayoutParams> {
            height = resources.getDimensionPixelSize(R.dimen.two)
        }
    }

    private companion object {
        val DAY_ALPHAS = listOf(1f, 1f, 0.9f, 0.75f, 0.6f, 0.45f, 0.3f, 0.16f) // today, then the days fade out
    }
}
