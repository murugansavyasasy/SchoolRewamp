package com.vs.schoolmessenger.Parent.BusTracking

import android.content.Intent
import android.view.View
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.BusTracking.Model.BusList.BusListData
import com.vs.schoolmessenger.Parent.BusTracking.Model.BusList.getBusList
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.BusListActivityBinding
import com.vs.schoolmessenger.databinding.BusListItemBinding

/** The bus routes of the child, or of the staff member (transport/api/get-student-route-list). */
class BusList : BaseActivity<BusListActivityBinding>() {

    private var appViewModel: App? = null
    private var routes: List<BusListData> = emptyList()

    override fun getViewBinding(): BusListActivityBinding = BusListActivityBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, getString(R.string.live_bus_tracking),
            isParent = Constant.isParentChoose
        )
        binding.ghostRoute.show(GhostRows.STOPS)
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isGetBusList?.observe(this, ::onLoaded)
        }
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        Constant.showLoading(this)
        appViewModel?.isGetBusList(busAccessToken().orEmpty(), this)
    }

    private fun onLoaded(answer: getBusList?) {
        Constant.hideLoading(this)
        val found = answer?.takeIf { it.status }?.data.orEmpty()
        when {
            answer == null -> {
                binding.lytEmpty.showSign(
                    getString(R.string.Something_went_wrong_Please_try_again), icon = R.drawable.ic_sc_bus_duo,
                    onTryAgain = ::load
                )
                showOnly(binding.lytEmpty.root)
            }

            found.isEmpty() -> {
                binding.tvNothing.text =
                    answer.message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_found)
                showOnly(binding.lytNothing)
            }

            else -> {
                showRoutes(found)
                showOnly(binding.lytRoutes)
            }
        }
    }

    /** The page loads again after every return: the same routes stay as the user left them. */
    private fun showRoutes(found: List<BusListData>) {
        if (found == routes) return
        routes = found
        binding.lytRoutes.removeAllViews()
        // the tracking company of the school; only the own tracking of the app has stops
        val hasStops = SharedPreference.getChildDetails(this)?.gps_type.equals(OWN_TRACKING, ignoreCase = true)
        found.forEach { route ->
            BusListItemBinding.inflate(layoutInflater, binding.lytRoutes, true)
                .show(route, hasStops) { journey -> track(route, journey) }
        }
    }

    private fun showOnly(part: View) {
        binding.scrollRoutes.isVisible = part !== binding.lytEmpty.root
        binding.lytEmpty.root.isVisible = part === binding.lytEmpty.root
        binding.lytRoutes.isVisible = part === binding.lytRoutes
        binding.lytNothing.isVisible = part === binding.lytNothing
    }

    private fun track(route: BusListData, journey: String) = startActivity(
        Intent(this, LiveBusTracking::class.java)
            .putExtra(LiveBusTracking.EXTRA_BUS, route)
            .putExtra(LiveBusTracking.EXTRA_JOURNEY, journey)
    )

    private companion object {
        const val OWN_TRACKING = "school_chimes" // gps_type of the child
    }
}
