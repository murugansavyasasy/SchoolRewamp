package com.vs.schoolmessenger.Parent.PTM

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.view.View
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.tabs.TabLayout
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.PTM.Adapter.MeetingHistoryAdapter
import com.vs.schoolmessenger.Parent.PTM.Adapter.ParentMeetingAdapter
import com.vs.schoolmessenger.Parent.PTM.Adapter.PtmParentCalender
import com.vs.schoolmessenger.Parent.PTM.DataClass.MeetingHistoryResponse
import com.vs.schoolmessenger.Parent.PTM.DataClass.MeetingItem
import com.vs.schoolmessenger.Parent.PTM.DataClass.MeetingResponse
import com.vs.schoolmessenger.Parent.PTM.DataClass.SlotCountResponse
import com.vs.schoolmessenger.Parent.PTM.DataClass.SubjectData
import com.vs.schoolmessenger.Parent.PTM.DataClass.SubjectResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.ToastManager
import com.vs.schoolmessenger.Utils.askReason
import com.vs.schoolmessenger.Utils.backToParentDashboard
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.Utils.toLocalDate
import com.vs.schoolmessenger.databinding.PtmBinding
import java.time.LocalDate
import java.util.Locale

/** PTM of the child: book a slot with a teacher, and the meetings that are booked. */
class PTM : BaseActivity<PtmBinding>() {

    override fun getViewBinding(): PtmBinding = PtmBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""

    private val days = List(DAYS_AHEAD) { LocalDate.now().plusDays(it.toLong()) }
    private var chosenDay = days.first()
    private val dayAdapter = PtmParentCalender(days, chosenDay, ::pickDay)

    private val allSubjects by lazy { SubjectData(id = ALL, name = getString(R.string.sc_ptm_all_subjects)) }
    private var subjects = emptyList<SubjectData>()
    private var subject: SubjectData? = null

    /** The slots of the chosen day, or null while they have to be loaded. */
    private var choice: SlotChoice? = null
    private var noSlotsMessage: String? = null
    private val slotAdapter = ParentMeetingAdapter(::showBookButton)

    private var meetings = emptyList<Pair<Int, List<MeetingItem>>>()
    private val historyAdapter = MeetingHistoryAdapter(::askWhyCancel, ::contact)

    private val isBooking: Boolean
        get() = binding.tabPtm.selectedTabPosition <= 0

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        keepContentAboveKeyboard()
        setupSearch()
        setupTabs()
        binding.rvDays.adapter = dayAdapter
        binding.btnSubject.text = allSubjects.name
        binding.btnSubject.setOnClickListener {
            pickSubject(listOf(allSubjects) + subjects, subject ?: allSubjects, ::changeSubject)
        }
        binding.btnBook.setOnClickListener { askToBook() }

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isSlotCountResponse?.observe(this, ::onSlotCountsLoaded)
            it.isSubjectResponse?.observe(this, ::onSubjectsLoaded)
            it.isStudentSlotResponse?.observe(this, ::onSlotsLoaded)
            it.isSlotBookingForStudent?.observe(this) { answer -> onSaved(answer?.status, answer?.message, ::openBooking) }
            it.isSlotDetailsHistory?.observe(this, ::onMeetingsLoaded)
            it.isSlotCancelByStudent?.observe(this) { answer -> onSaved(answer?.status, answer?.message, ::loadMeetings) }
        }
        appViewModel?.isSubjectListWithClassTeacher(accessToken, this)
        openBooking()
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.search_meetings)
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.search_meetings)
        binding.search.edtSearch.doAfterTextChanged { if (!isBooking) showMeetings() }
    }

    private fun setupTabs() {
        listOf(R.string.book_ptm_slots, R.string.your_meetings).forEach {
            binding.tabPtm.addTab(binding.tabPtm.newTab().setText(it))
        }
        if (isLargeText) {
            binding.tabPtm.tabMode = TabLayout.MODE_SCROLLABLE
            binding.tabPtm.updateLayoutParams { // the tabs do not grow with their text by themselves
                height = (resources.getDimension(R.dimen.fourty_eight) * resources.configuration.fontScale).toInt()
            }
        }
        binding.tabPtm.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                binding.search.close()
                if (isBooking) openBooking() else loadMeetings()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun openBooking() {
        binding.toolbarLayout.imgSearchToolBar.isVisible = false
        binding.lytFilters.isVisible = true
        binding.lytAppBar.setExpanded(true, false)
        binding.rvMeetings.adapter = slotAdapter
        appViewModel?.isSlotCountByDate(accessToken, this)
        if (choice == null) loadSlots() else showSlots()
    }

    private fun onSlotCountsLoaded(answer: SlotCountResponse?) {
        val counts = answer?.data.orEmpty().mapNotNull { day ->
            day.event_date.toLocalDate(MeetingHistoryAdapter.API_DATE)?.to(day.count.toIntOrNull() ?: 0)
        }
        dayAdapter.show(counts.toMap())
    }

    private fun onSubjectsLoaded(answer: SubjectResponse?) {
        subjects = answer?.takeIf { it.status }?.data.orEmpty()
    }

    private fun pickDay(day: LocalDate) {
        chosenDay = day
        loadSlots()
    }

    private fun changeSubject(subject: SubjectData) {
        this.subject = subject
        binding.btnSubject.text = subject.name
        loadSlots()
    }

    private fun loadSlots() {
        choice = null
        showOnly(null)
        showBookButton()
        Constant.showLoading(this)
        val picked = subject ?: allSubjects // the names and ids of get-subject-list
        val isManagement = picked.name == MANAGEMENT
        val isClassTeacher = picked.name == CLASS_TEACHER
        appViewModel?.isSlotAvailableForStudent(
            accessToken,
            chosenDay.format(MeetingHistoryAdapter.API_DATE, Locale.ENGLISH),
            if (isManagement || isClassTeacher) ALL else picked.id,
            if (isClassTeacher) picked.id else ALL,
            isManagement,
            this
        )
    }

    private fun onSlotsLoaded(answer: MeetingResponse?) {
        Constant.hideLoading(this)
        if (answer == null) return showTryAgain(::loadSlots)
        val loaded = SlotChoice(answer.takeIf { it.status }?.data.orEmpty())
        choice = loaded
        noSlotsMessage = answer.message.takeIf { !answer.status }
        if (loaded.meetings.isNotEmpty()) addRewardPoints()
        showSlots()
    }

    private fun showSlots() {
        val choice = choice ?: return
        slotAdapter.show(choice)
        showBookButton()
        if (choice.meetings.isEmpty()) showNothing(noSlotsMessage, GhostRows.SLOTS) else showOnly(binding.rvMeetings)
    }

    private fun showBookButton() {
        binding.lytBook.isVisible = isBooking && !choice?.slotIds.isNullOrEmpty()
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@PTM))
            addProperty(APIKeyNames.activity, Constant.add_points_view_ptm)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", request, this)
    }

    private fun askToBook() = PtmPopups.confirm(
        this, getString(R.string.book_slot), getString(R.string.are_you_sure_want_to_book_this_slots)
    ) {
        val slotIds = JsonArray()
        choice?.slotIds?.forEach(slotIds::add)
        Constant.showLoading(this)
        appViewModel?.isSlotBookingStudent(accessToken, JsonObject().apply { add("slot_ids", slotIds) }, this)
    }

    /** A slot was booked or cancelled: [reload] shows the page as the server has it now. */
    private fun onSaved(isDone: Boolean?, message: String?, reload: () -> Unit) {
        Constant.hideLoading(this)
        if (isDone != true) return EventPopups.failed(this, message?.ifBlank { null }) {}
        choice = null
        HomeworkPopups.success(
            this, message.orEmpty(), decorate = { EventPopups.showSign(it, R.drawable.ic_sc_pt_cal_check_bold) },
            onOk = reload
        )
    }

    private fun loadMeetings() {
        binding.toolbarLayout.imgSearchToolBar.isVisible = false
        binding.lytFilters.isVisible = false
        binding.rvMeetings.adapter = historyAdapter
        meetings = emptyList()
        showOnly(null)
        showBookButton()
        Constant.showLoading(this)
        appViewModel?.isSlotHistoryStudent(accessToken, this)
    }

    private fun onMeetingsLoaded(answer: MeetingHistoryResponse?) {
        Constant.hideLoading(this)
        if (isBooking) return
        if (answer == null) return showTryAgain(::loadMeetings)
        val booked = answer.takeIf { it.status }?.data?.firstOrNull()
        meetings = listOf(
            R.string.sc_pt_today_meetings to booked?.today.orEmpty(),
            R.string.upcoming_meetings to booked?.upcoming.orEmpty(),
            R.string.sc_pt_completed_meetings to booked?.completed.orEmpty()
        ).filter { (_, group) -> group.isNotEmpty() }
        binding.toolbarLayout.imgSearchToolBar.isVisible = meetings.isNotEmpty()
        if (meetings.isEmpty()) showNothing(answer.message.takeIf { !answer.status }, GhostRows.NOTICES) else showMeetings()
    }

    /** The meetings that fit the search. */
    private fun showMeetings() {
        if (meetings.isEmpty()) return
        val query = binding.search.edtSearch.text.trim()
        val found = meetings.map { (heading, group) -> heading to group.filter { it.contains(query) } }
        historyAdapter.show(found)
        if (historyAdapter.itemCount > 0) return showOnly(binding.rvMeetings)
        showOnly(binding.lytEmpty.root)
        binding.lytEmpty.showSign(getString(R.string.sc_ptm_not_found))
    }

    private fun MeetingItem.contains(query: CharSequence): Boolean =
        (listOf(purpose, staff_name, status, date, time, mode) + subject_name.orEmpty())
            .any { it.orEmpty().contains(query, ignoreCase = true) }

    private fun askWhyCancel(meeting: MeetingItem) =
        askReason(getString(R.string.cancel_meeting), R.string.cancel_meeting, R.string.Close) { reason ->
            val request = JsonObject().apply {
                addProperty("slot_id", meeting.id) // from the meeting history
                addProperty("cancelled_reason", reason)
            }
            Constant.showLoading(this)
            appViewModel?.isSlotCancelByStudent(accessToken, request, this)
        }

    /** Joins an online meeting, or calls the teacher. */
    private fun contact(meeting: MeetingItem) {
        if (MeetingMode.of(meeting.mode) == MeetingMode.VIRTUAL) {
            val link = meeting.event_link?.trim().orEmpty()
            if (link.isEmpty()) return ToastManager.showToast(this, R.string.join_url_not_available)
            val hasScheme = link.startsWith("http://") || link.startsWith("https://")
            open(Intent.ACTION_VIEW, if (hasScheme) link else "https://$link", R.string.sc_ptm_link_failed)
        } else {
            val phone = meeting.staff_mobile_no?.trim().orEmpty()
            if (phone.isEmpty()) return ToastManager.showToast(this, R.string.sc_ptm_no_phone)
            open(Intent.ACTION_DIAL, "tel:$phone", R.string.sc_ptm_no_dialer)
        }
    }

    private fun open(action: String, address: String, failed: Int) {
        try {
            startActivity(Intent(action, Uri.parse(address)))
        } catch (e: ActivityNotFoundException) {
            ToastManager.showToast(this, failed)
        }
    }

    private fun showNothing(message: String?, rows: GhostRows) {
        binding.lytNothing.lblNothing.text =
            message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_meeting_found)
        binding.lytNothing.ghostRows.show(rows)
        showOnly(binding.lytNothing.root)
    }

    private fun showTryAgain(load: () -> Unit) {
        showOnly(binding.lytEmpty.root)
        binding.lytEmpty.showSign(getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = load)
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvMeetings, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    @Suppress("DEPRECATION") // as the other pages of the app go back
    override fun onBackPressed() {
        super.onBackPressed()
        backToParentDashboard()
    }

    private companion object {
        const val DAYS_AHEAD = 60
        const val ALL = "0"
        const val MANAGEMENT = "Management"
        const val CLASS_TEACHER = "Class Teacher"
    }
}
