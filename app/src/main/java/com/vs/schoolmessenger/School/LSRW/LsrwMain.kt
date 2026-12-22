package com.vs.schoolmessenger.School.LSRW

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.LSRW.Adapter.LsrwAdapter
import com.vs.schoolmessenger.School.LSRW.Adapter.LsrwCompletedAdapter
import com.vs.schoolmessenger.School.LSRW.Adapter.LsrwFilterAdapter
import com.vs.schoolmessenger.School.LSRW.Listener.lsrwskillreportlistener
import com.vs.schoolmessenger.School.LSRW.Model.LsrwTask
import com.vs.schoolmessenger.School.LSRW.Model.Overview
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwTaskRow
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.LsrwSkillMainBinding

class LsrwMain : BaseActivity<LsrwSkillMainBinding>(), View.OnClickListener,
    lsrwskillreportlistener {

    override fun getViewBinding(): LsrwSkillMainBinding {
        return LsrwSkillMainBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String? = null
    private var isStaffDetails: StaffDetails? = null

    private lateinit var adapter: LsrwAdapter
    private lateinit var completedviewadapter: LsrwCompletedAdapter
    private lateinit var filterAdapter: LsrwFilterAdapter

    private var allOverviewItems: List<Overview> = emptyList()
    private var allTaskItems: List<LsrwTask> = emptyList()
    private var allCompletedItems: List<LsrwTask> = emptyList()

    var isLsrwId = ""
    var isLsrwPosition = 0

    private var deleteFrom: String = ""


    override fun setupViews() {
        super.setupViews()

        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)
        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        isStaffDetails = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffDetails?.access_token
        binding.toolbarLayout.lblSchoolName.visibility = View.VISIBLE
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.text = getString(R.string.sc_lw_subtitle)
        binding.toolbarLayout.imgBack.setOnClickListener(this)
        binding.newtaskbutton.setOnClickListener(this)
        binding.lblActiveSeeAll.setOnClickListener { openActiveTasks() }
        binding.lblCompletedSeeAll.setOnClickListener { openCompletedTasks() }

        binding.rcylsrwreport.layoutManager = LinearLayoutManager(this)
        adapter = LsrwAdapter(itemList = emptyList(), context = this, this)
        binding.rcylsrwreport.adapter = adapter
        binding.rcylsrwcompletedreport.layoutManager = LinearLayoutManager(this)
        completedviewadapter = LsrwCompletedAdapter(itemList = emptyList(), context = this, this)
        binding.rcylsrwcompletedreport.adapter = completedviewadapter
        fetchLsrwSkillReportData()

        appViewModel?.islsrwskillsreport?.observe(this) { response ->
            Constant.hideLoading(this)
            if (response?.status == true && !response.data.isNullOrEmpty()) {
                val data = response.data[0]
                allOverviewItems = data.overview
                bindOverview(allOverviewItems)
                allTaskItems = data.active
                adapter.updateList(allTaskItems)
                allCompletedItems = data.completed
                completedviewadapter.updateList(allCompletedItems)
                setupFilters(allTaskItems, allCompletedItems)
                handleVisibility(allTaskItems, allCompletedItems, "")
            } else {
                handleVisibility(
                    emptyList(),
                    emptyList(),
                    response!!.message ?: getString(R.string.no_data_found)
                )
            }
        }

        appViewModel!!.isLsrwDelete?.observe(this) { response ->
            if (response != null) {
                if (response.status) {
                    Constant.hideLoading(this@LsrwMain)
                    when (deleteFrom) {
                        "ACTIVE" -> adapter.removeItemAt(isLsrwPosition)
                        "COMPLETED" -> completedviewadapter.removeItemAt(isLsrwPosition)
                    }
                    fetchLsrwSkillReportData()
                } else {
                    Constant.showDataValidation(
                        resources.getString(R.string.fail), response.message, this
                    )
                }
            }
        }
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imgBack -> {
                Constant.selectedFiles.clear()
                onBackPressed()
            }

            R.id.newtaskbutton -> RedirectToNewTaskPage()
        }
    }

    override fun onBackPressed() {
        Constant.selectedFiles.clear()
        super.onBackPressed()
    }

    private fun openActiveTasks() {
        val intent = Intent(this, ActiveTaskList::class.java)
        intent.putParcelableArrayListExtra(Constant.TASK_LIST, ArrayList(allTaskItems))
        startActivity(intent)
    }

    private fun openCompletedTasks() {
        val intent = Intent(this, CompletedTaskList::class.java)
        intent.putParcelableArrayListExtra(Constant.COMPLETED_TASK_LIST, ArrayList(allCompletedItems))
        startActivity(intent)
    }

    /**
     * Overview cards from skills-report `overview` (title / value / subtitle shown as sent), matched by the
     * API titles. Tap: value 0 shows the info note, otherwise Active -> ActiveTaskList,
     * Avg. Performance -> LsrwReportAndStatics, Completed -> CompletedTaskList (same targets as before).
     */
    private fun bindOverview(items: List<Overview>) {
        binding.lnrOverview.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
        val active = items.firstOrNull { it.title == Constant.Active_Tasks }
        val avg = items.firstOrNull { it.title == Constant.Avg_Performance }
        val completed = items.firstOrNull { it.title == Constant.Completed_Tasks }

        binding.cardActiveTasks.visibility = if (active != null) View.VISIBLE else View.INVISIBLE
        active?.let {
            binding.lblActiveValue.text = it.value
            binding.lblActiveTitle.text = it.title
            binding.lblActiveSubtitle.text = it.subtitle
        }
        binding.cardActiveTasks.setOnClickListener { card ->
            if (active?.value == Constant.zero) showInfoNote(card, getString(R.string.no_active_tasks_available))
            else if (active != null) openActiveTasks()
        }

        binding.cardCompletedTasks.visibility = if (completed != null) View.VISIBLE else View.INVISIBLE
        completed?.let {
            binding.lblCompletedValue.text = it.value
            binding.lblCompletedTitle.text = it.title
            binding.lblCompletedSubtitle.text = it.subtitle
        }
        binding.cardCompletedTasks.setOnClickListener { card ->
            if (completed?.value == Constant.zero) showInfoNote(card, getString(R.string.no_completed_tasks_available))
            else if (completed != null) openCompletedTasks()
        }

        binding.cardAvgPerformance.visibility = if (avg != null) View.VISIBLE else View.GONE
        avg?.let {
            binding.lblAvgTitle.text = it.title
            binding.lblAvgValue.text = it.value
            binding.lblAvgSubtitle.text = it.subtitle
        }
        buildPerformanceGrid(LsrwTaskRow.parseRatio(avg?.value))
        binding.cardAvgPerformance.setOnClickListener { card ->
            if (avg?.value == Constant.zero) showInfoNote(card, getString(R.string.no_performance_data_available))
            else if (avg != null) startActivity(Intent(this, LsrwReportAndStatics::class.java))
        }
    }

    /** Avg. Performance squares: one per slot of "done/total" (at most 77 = 11 x 7, proportional above). */
    private fun buildPerformanceGrid(ratio: Pair<Int, Int>?) {
        val grid = binding.grdPerformance
        grid.removeAllViews()
        if (ratio == null || ratio.second == 0) {
            grid.visibility = View.GONE
            return
        }
        val maxCells = 77
        val (done, total) = ratio
        val cells = minOf(total, maxCells)
        val filled = if (total <= maxCells) done else Math.round(done * maxCells.toFloat() / total)
        val size = resources.getDimensionPixelSize(R.dimen.ten)
        val gap = resources.getDimensionPixelSize(R.dimen.three)
        val on = ContextCompat.getColorStateList(this, R.color.sc_lw_success)
        val off = ContextCompat.getColorStateList(this, R.color.sc_lw_track)
        val columns = grid.columnCount
        for (i in 0 until cells) {
            grid.addView(View(this).apply {
                setBackgroundResource(R.drawable.sc_lw_r3)
                backgroundTintList = if (i < filled) on else off
            }, GridLayout.LayoutParams().apply {
                width = size
                height = size
                if (i % columns != 0) marginStart = gap
                if (i >= columns) topMargin = gap
            })
        }
        grid.contentDescription = getString(R.string.sc_lw_performance_grid, done, total)
        grid.visibility = View.VISIBLE
    }

    /** Navy info note under [anchor] (design "No active tasks"), with a light scrim over the page. */
    private fun showInfoNote(anchor: View, message: String) {
        val view = LayoutInflater.from(this).inflate(R.layout.lsrw_info_note, null)
        view.findViewById<TextView>(R.id.lblInfoMessage).text = message
        // inflated without a parent, so the note's 250dp width is given here
        val popup = PopupWindow(
            view, resources.getDimensionPixelSize(R.dimen.two_fifty), ViewGroup.LayoutParams.WRAP_CONTENT, true
        )
        popup.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        view.findViewById<View>(R.id.btnInfoOk).setOnClickListener { popup.dismiss() }
        popup.setOnDismissListener { binding.viewInfoScrim.visibility = View.GONE }
        binding.viewInfoScrim.visibility = View.VISIBLE
        // bubble sits 12dp under the card; the note's top padding + pointer half take 10dp of that
        popup.showAsDropDown(anchor, 0, resources.getDimensionPixelSize(R.dimen.two), android.view.Gravity.START)
    }


    private fun RedirectToNewTaskPage() {
        val intent = Intent(this, CreateNewTask::class.java)
        startActivity(intent)
    }

    private fun fetchLsrwSkillReportData() {
        Constant.showLoading(this)
        binding.rcylsrwreport.visibility = View.VISIBLE
        binding.rcylsrwreport.isNestedScrollingEnabled = false
        appViewModel?.islsrwskillsreport(isAccessToken ?: "", this)
    }

    private fun setupFilters(active: List<LsrwTask>, completed: List<LsrwTask>) {
        val allFilter = Constant.All_
        val pendingFilter = "Pending"
        val completedFilter = "Completed"


        val availableFilters = (active + completed)
            .map { it.activity_type }
            .distinct()


        val desiredOrder = listOf(
            allFilter,
            "Listening",
            "Speaking",
            "Reading",
            "Writing",
            pendingFilter,
            completedFilter
        )


        val rearrangedFilters = desiredOrder.filter {
            it in availableFilters || it in listOf(
                allFilter,
                pendingFilter,
                completedFilter
            )
        }

        // Chip text: skill names as the API sends them (activity_type); All / Pending / Completed localised
        val labelOf: (String) -> String = {
            when (it) {
                allFilter -> getString(R.string.all)
                pendingFilter -> getString(R.string.pending)
                completedFilter -> getString(R.string.completed)
                else -> it
            }
        }
        filterAdapter = LsrwFilterAdapter(rearrangedFilters, labelOf) { selectedFilter ->
            val filteredActive: List<LsrwTask>
            val filteredCompleted: List<LsrwTask>

            when (selectedFilter) {
                Constant.All_ -> {
                    filteredActive = allTaskItems
                    filteredCompleted = allCompletedItems
                }

                "Pending" -> {
                    filteredActive = allTaskItems
                    filteredCompleted = emptyList()
                }

                "Completed" -> {
                    filteredActive = emptyList()
                    filteredCompleted = allCompletedItems
                }

                else -> {
                    filteredActive = allTaskItems.filter { it.activity_type == selectedFilter }
                    filteredCompleted =
                        allCompletedItems.filter { it.activity_type == selectedFilter }
                }
            }

            adapter.updateList(filteredActive)
            completedviewadapter.updateList(filteredCompleted)
            handleVisibility(filteredActive, filteredCompleted, getString(R.string.no_data_found))
        }

        binding.rcyFilter.layoutManager = FlexboxLayoutManager(this).apply { flexWrap = FlexWrap.WRAP }
        binding.rcyFilter.adapter = filterAdapter
    }


    private fun handleVisibility(
        active: List<LsrwTask>,
        completed: List<LsrwTask>,
        ErrorMsg: String
    ) {
        val hasActive = active.isNotEmpty()
        val hasCompleted = completed.isNotEmpty()
        binding.rcylsrwreport.visibility = if (hasActive) View.VISIBLE else View.GONE
        binding.lnrActiveHeader.visibility = if (hasActive) View.VISIBLE else View.GONE
        binding.rcylsrwcompletedreport.visibility = if (hasCompleted) View.VISIBLE else View.GONE
        binding.lnrCompletedHeader.visibility = if (hasCompleted) View.VISIBLE else View.GONE
        if (!hasActive && !hasCompleted) {
            binding.lytNoDataFound.visibility = View.VISIBLE
            binding.noDataFound.text = ErrorMsg

        } else {
            binding.lytNoDataFound.visibility = View.GONE
        }
    }

    override fun onEditAndDeleteCompleted(
        data: LsrwTask,
        anchorView: View,
        adapterPosition: Int,
        source: String
    ) {
        isLsrwId = data.id
        isLsrwPosition = adapterPosition
        deleteFrom = source
        showEditDeletePopup(data, anchorView)

    }


    fun showEditDeletePopup(data: LsrwTask, anchor: View) {
        val popupView = LayoutInflater.from(this).inflate(R.layout.popup_edit_delete, null)
        val popupWindow = PopupWindow(
            popupView,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )
        popupWindow.elevation = 10f

        val layoutEdit = popupView.findViewById<LinearLayout>(R.id.layout_edit)
        val layoutDelete = popupView.findViewById<LinearLayout>(R.id.layout_delete)

        if (data.can_edit) {
            layoutEdit.visibility = View.GONE
        } else {
            layoutEdit.visibility = View.GONE
        }

        if (data.can_delete) {
            layoutDelete.visibility = View.VISIBLE
        } else {
            layoutDelete.visibility = View.GONE
        }

        layoutDelete.setOnClickListener {
            showSendConfirmationDialog(false)
            popupWindow.dismiss()
        }
        popupWindow.showAsDropDown(anchor, 0, 10)
    }


    fun showSendConfirmationDialog(isEventUpdate: Boolean) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.alert_popup, null)
        val alertDialog = AlertDialog.Builder(this).setView(dialogView).create()
        alertDialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        alertDialog.show()

        val okButton = dialogView.findViewById<TextView>(R.id.btnOk)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnCancel)
        val alertMessage = dialogView.findViewById<TextView>(R.id.alertMessage)
        val lblSelectTarget = dialogView.findViewById<TextView>(R.id.lblSelectTarget)
        alertMessage.text = getString(R.string.are_you_sure_want_to_delete)


        lblSelectTarget.visibility = View.GONE

        okButton.setOnClickListener {
            alertDialog.dismiss()
            val jsonObject = JsonObject()
            jsonObject.addProperty(APIKeyNames.id, isLsrwId)
            appViewModel?.isLsrwDelete(isAccessToken!!, jsonObject, this)

        }
        btnCancel.setOnClickListener { alertDialog.dismiss() }
    }


}
