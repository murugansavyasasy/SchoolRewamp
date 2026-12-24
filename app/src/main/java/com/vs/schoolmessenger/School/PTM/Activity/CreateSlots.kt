package com.vs.schoolmessenger.School.PTM.Activity

import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.content.res.ResourcesCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.Standard
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.PTM.Adapter.CheckAvailableSlotsDate
import com.vs.schoolmessenger.School.PTM.Adapter.SectionAndStandardAdapter
import com.vs.schoolmessenger.School.PTM.Adapter.SelectedClassSection
import com.vs.schoolmessenger.School.PTM.DataClass.AvailableSlotGroup
import com.vs.schoolmessenger.School.PTM.DataClass.MeetingCreationData
import com.vs.schoolmessenger.School.PTM.DataClass.SlotAvailability
import com.vs.schoolmessenger.School.PTM.DataClass.StandardSection
import com.vs.schoolmessenger.School.PTM.DataClass.ValidatedSlot
import com.vs.schoolmessenger.School.PTM.Utils.PtmDatesDialog
import com.vs.schoolmessenger.School.PTM.Utils.PtmDaySummary
import com.vs.schoolmessenger.School.PTM.Utils.PtmMiniClock
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.School.PTM.Utils.PtmTime
import com.vs.schoolmessenger.Utils.ScTimePickerDialog
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.DateFormatterUtil
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.CreateSlotsBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Create PTM slots: form -> check availability -> slots page (over the form) -> confirm -> success. */
class CreateSlots : BaseActivity<CreateSlotsBinding>(), View.OnClickListener {

    override fun getViewBinding(): CreateSlotsBinding {
        return CreateSlotsBinding.inflate(layoutInflater)
    }

    private var isAccessToken: String? = null
    private var isStaffDetails: StaffDetails? = null
    private var appViewModel: App? = null
    private var isAcademicYear: List<AcademicYear> = emptyList()
    private var yearIndex = 0
    private val selectedDates = ArrayList<String>() // dd-MM-yyyy
    private var startCalendar: Calendar? = null
    private var endCalendar: Calendar? = null
    private var isSlotsCount = 1
    private var isMeetingMode = ""
    private var isSelectedList: MutableList<SelectedClassSection> = mutableListOf()

    // slot lengths offered on the form; the last choice is a typed one
    private val durations = listOf(10, 15, 20, 30)
    private var durationIndex = -1
    private var breakMinutes = 5

    private var slotsAdapter: CheckAvailableSlotsDate? = null
    private var slotGroups: List<AvailableSlotGroup> = emptyList()
    private var creatingSlots = 0

    // system Back closes the slots page first
    private val slotsBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = closeSlots()
    }

    private val isCustomDuration get() = durationIndex == durations.size
    private val isOnlineMeeting get() = isMeetingMode == "Virtual"

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()
        onBackPressedDispatcher.addCallback(this, slotsBack)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        isStaffDetails = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffDetails!!.access_token
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.apply {
            text = isStaffDetails!!.school_name
            visibility = View.VISIBLE
            typeface = ResourcesCompat.getFont(this@CreateSlots, R.font.app_font_semibold)
        }
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }

        listOf(
            binding.lblPerson, binding.lblPhoneCall, binding.lblOnline, binding.btnPasteLink,
            binding.lnrAcademicYear, binding.rytPickDate, binding.rytPickFromTime, binding.rytToTime,
            binding.rytPickDuration, binding.imgCountUp, binding.imgCountDown, binding.lblFiveMin,
            binding.lblTenMin, binding.lblTwentyMin, binding.lblThirtyMin, binding.lblCheckAvailability,
            binding.pageSlots.imgCloseSlots, binding.pageSlots.btnOpenSlots
        ).forEach { it.setOnClickListener(this) }

        // a red field turns normal again as soon as it is filled
        binding.edtPurPose.doAfterTextChanged { binding.edtPurPose.isActivated = false }
        binding.edtMobileOrLink.doAfterTextChanged { binding.rytLink.isActivated = false }
        binding.edtSlotCustomDuration.doAfterTextChanged { binding.rytSlotCustomEdit.isActivated = false }

        selectMode(binding.lblPerson)
        selectBreak(5)
        showSlotsCount()
        binding.lblBreakDuration.text = "${getString(R.string.break_duration)} (${getString(R.string.minutes)})"
        binding.switchBreak.thumbTintList = null // our own switch colours, not the theme's
        binding.switchBreak.trackTintList = null
        binding.switchBreak.setOnCheckedChangeListener { _, on ->
            binding.rytNeedBreak.visibility = if (on) View.VISIBLE else View.GONE
            if (on) binding.scrForm.post { binding.scrForm.smoothScrollTo(0, binding.scrForm.getChildAt(0).height) }
        }

        observe()

        // years loaded on the dashboard (get-academic-year-list), current year first
        isAcademicYear = Constant.isAcademicYearList.orEmpty()
        if (isAcademicYear.isNotEmpty()) selectYear(0)
    }

    private fun observe() {
        appViewModel!!.isStandardSectionList?.observe(this) { response ->
            if (response == null) return@observe
            val hasClasses = response.status && response.data.isNotEmpty()
            isSelectedList.clear()
            binding.rcySectionAndStandardList.visibility = if (hasClasses) View.VISIBLE else View.GONE
            binding.lblNoClasses.visibility = if (hasClasses) View.GONE else View.VISIBLE
            if (hasClasses) loadSectionStandard(response.data)
            else binding.lblNoClasses.text = response.message
                ?: getString(R.string.no_standards_found_for_selected_academic_year)
        }

        appViewModel!!.isSlotValidation?.observe(this) { response ->
            Constant.hideLoading(this)
            when {
                response == null -> toast(getString(R.string.something_went_wrong_please_try_again_later))
                response.status -> showSlots(response.data)
                else -> PtmPopups.message(
                    this, getString(R.string.no_slots_found_for_selected_date_s_and_time), response.message.orEmpty()
                )
            }
        }

        appViewModel!!.isPtmSlotCreate?.observe(this) { response ->
            Constant.hideLoading(this)
            if (response != null && response.status) {
                addRewardPoints()
                PtmPopups.success(this, response.message.orEmpty(), creatingSlots) {
                    // back to the PTM list, reloaded
                    startActivity(Intent(this, PTM::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
                    finish()
                }
            } else {
                PtmPopups.message(this, getString(R.string.slot_creation_failed), response?.message.orEmpty())
            }
        }
    }

    private fun addRewardPoints() {
        val jsonObject = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@CreateSlots))
            addProperty(APIKeyNames.activity, Constant.add_points_send_ptm)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", jsonObject, this)
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.lblPerson, R.id.lblPhoneCall, R.id.lblOnline -> selectMode(v)
            R.id.btnPasteLink -> binding.edtMobileOrLink.onTextContextMenuItem(android.R.id.paste)
            R.id.lnrAcademicYear -> if (isAcademicYear.isNotEmpty()) {
                ScDropdown.show(v, isAcademicYear.map { it.year }, yearIndex) { if (it != yearIndex) selectYear(it) }
            }

            R.id.rytPickDate -> PtmDatesDialog(this, selectedDates) { setDates(it) }.show()
            R.id.rytPickFromTime -> pickTime(startCalendar) { setStart(it) }
            R.id.rytToTime -> if (startCalendar == null) {
                toast(getString(R.string.please_select_start_time_first))
            } else {
                pickTime(endCalendar ?: startCalendar) { setEnd(it) }
            }

            R.id.rytPickDuration -> ScDropdown.show(
                v, durations.map { getString(R.string.sc_pt_mins, it) } + getString(R.string.sc_pt_custom), durationIndex
            ) { selectDuration(it) }

            R.id.imgCountUp -> {
                isSlotsCount++
                showSlotsCount()
            }

            R.id.imgCountDown -> if (isSlotsCount > 1) {
                isSlotsCount--
                showSlotsCount()
            }

            R.id.lblFiveMin -> selectBreak(5)
            R.id.lblTenMin -> selectBreak(10)
            R.id.lblTwentyMin -> selectBreak(20)
            R.id.lblThirtyMin -> selectBreak(30)
            R.id.lblCheckAvailability -> isCheckAvailableSlots()
            R.id.imgCloseSlots -> closeSlots()
            R.id.btnOpenSlots -> confirmSlots()
        }
    }

    // ---------------- form ----------------

    private fun selectMode(tile: View) {
        val ticks = listOf(
            Triple(binding.lblPerson, binding.txtlblPerson, binding.ticklblPerson),
            Triple(binding.lblPhoneCall, binding.txtlblPhoneCall, binding.ticklblPhoneCall),
            Triple(binding.lblOnline, binding.txtlblOnline, binding.ticklblOnline)
        )
        for ((box, label, tick) in ticks) {
            val on = box === tile
            box.isSelected = on
            tick.visibility = if (on) View.VISIBLE else View.GONE
            label.typeface =
                ResourcesCompat.getFont(this, if (on) R.font.app_font_bold else R.font.app_font_semibold)
        }
        // values the slot API expects in meeting_mode
        isMeetingMode = when (tile.id) {
            R.id.lblOnline -> "Virtual"
            R.id.lblPhoneCall -> "Phone Call"
            else -> "In Person"
        }
        binding.lnrLink.visibility = if (isOnlineMeeting) View.VISIBLE else View.GONE
    }

    private fun selectYear(index: Int) {
        yearIndex = index
        binding.lblAcademicYear.text = isAcademicYear[index].year
        isSelectedList.clear()
        binding.rcySectionAndStandardList.adapter = null
        binding.lblNoClasses.visibility = View.GONE
        // academic_year_id = the picked year's id from the year list
        appViewModel!!.isGetStandardSection(isAccessToken!!, isAcademicYear[index].id, this)
    }

    private fun loadSectionStandard(data: List<Standard>) {
        val sections = data.flatMap { standard ->
            standard.sections.map { section ->
                StandardSection(
                    standardId = standard.id.toString(),
                    standardName = standard.name,
                    sectionId = section.id.toString(),
                    sectionName = section.name
                )
            }
        }.toMutableList()
        binding.rcySectionAndStandardList.layoutManager = FlexboxLayoutManager(this).apply {
            flexDirection = FlexDirection.ROW
            flexWrap = FlexWrap.WRAP
            justifyContent = JustifyContent.FLEX_START
            alignItems = AlignItems.FLEX_START
        }
        binding.rcySectionAndStandardList.adapter =
            SectionAndStandardAdapter(sections, this, Constant.isShimmerViewDisable) { selectedList ->
                isSelectedList = selectedList.toMutableList()
                binding.rytClasses.isActivated = false
            }
    }

    private fun setDates(dates: List<String>) {
        val today = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(Calendar.getInstance().time)
        val now = Calendar.getInstance()
        selectedDates.clear()
        for (date in dates) {
            // today only while the chosen times are still ahead
            val rejected = when {
                date != today -> null
                startCalendar?.before(now) == true -> R.string.cannot_select_today_because_from_time_is_already_past
                endCalendar?.before(now) == true -> R.string.cannot_select_today_because_to_time_is_already_past
                else -> null
            }
            if (rejected == null) selectedDates.add(date) else toast(getString(rejected))
        }
        showDates()
    }

    private fun showDates() {
        binding.flxDates.visibility = if (selectedDates.isEmpty()) View.GONE else View.VISIBLE
        if (selectedDates.isNotEmpty()) binding.rytPickDate.isActivated = false
        PtmDatesDialog.fillChips(this, binding.flxDates, selectedDates) { date ->
            selectedDates.remove(date)
            showDates()
        }
    }

    private fun pickTime(current: Calendar?, onPicked: (Calendar) -> Unit) {
        val shown = current ?: Calendar.getInstance()
        ScTimePickerDialog(this, { _, hour, minute ->
            onPicked(Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            })
        }, shown.get(Calendar.HOUR_OF_DAY), shown.get(Calendar.MINUTE)).show()
    }

    private fun setStart(time: Calendar) {
        val now = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val today = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(now.time)
        if (today in selectedDates && time.before(now)) {
            toast(getString(R.string.cannot_select_past_time_when_today_is_selected))
            return
        }
        startCalendar = time
        endCalendar = null // the end is picked again after a new start
        showTimes()
    }

    private fun setEnd(time: Calendar) {
        val start = startCalendar ?: return
        val error = when {
            time.timeInMillis == start.timeInMillis -> R.string.start_time_and_end_time_cannot_be_the_same
            time.before(start) -> R.string.end_time_cannot_be_before_start_time
            else -> null
        }
        if (error != null) toast(getString(error))
        endCalendar = if (error == null) time else null
        showTimes()
    }

    private fun timeText(time: Calendar?): String =
        time?.let { SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(it.time) }.orEmpty()

    private fun showTimes() {
        showTime(startCalendar, binding.rytPickFromTime, binding.clkFrom, binding.capFrom, binding.lblFromTime)
        showTime(endCalendar, binding.rytToTime, binding.clkTo, binding.capTo, binding.lblToTime)
    }

    private fun showTime(time: Calendar?, field: View, clock: PtmMiniClock, caption: TextView, value: TextView) {
        val text = timeText(time)
        clock.setTime(text)
        value.text = text
        value.visibility = if (time == null) View.GONE else View.VISIBLE
        captionStyle(caption, time != null)
        if (time != null) field.isActivated = false
    }

    /** The caption is the field's own text until it has a value, then a small label over it. */
    private fun captionStyle(caption: TextView, small: Boolean) {
        caption.setTextSize(
            android.util.TypedValue.COMPLEX_UNIT_PX,
            resources.getDimension(if (small) R.dimen.sc_pt_small_sp else R.dimen.sc_pt_label_sp)
        )
        caption.setTextColor(getColor(if (small) R.color.sc_ink_secondary else R.color.sc_ink))
    }

    private fun selectDuration(index: Int) {
        durationIndex = index
        binding.capDuration.visibility = View.VISIBLE
        binding.lblDuration.text =
            if (isCustomDuration) getString(R.string.sc_pt_custom) else getString(R.string.sc_pt_mins, durations[index])
        binding.rytPickDuration.isActivated = false
        binding.rytSlotCustomEdit.visibility = if (isCustomDuration) View.VISIBLE else View.GONE
        if (isCustomDuration) binding.edtSlotCustomDuration.requestFocus()
    }

    private fun showSlotsCount() {
        binding.lblSlotsCount.text =
            resources.getQuantityString(R.plurals.sc_pt_slot_count, isSlotsCount, isSlotsCount)
        binding.imgCountDown.alpha = if (isSlotsCount > 1) 1f else 0.35f
    }

    private fun selectBreak(minutes: Int) {
        breakMinutes = minutes
        listOf(
            binding.lblFiveMin to 5, binding.lblTenMin to 10, binding.lblTwentyMin to 20, binding.lblThirtyMin to 30
        ).forEach { (chip, value) ->
            chip.text = value.toString()
            chip.isSelected = value == minutes
        }
    }

    /** Marks every missing field red, names the first one, and scrolls to it. Null = something is missing. */
    private fun validateMeetingInputs(): MeetingCreationData? {
        val purpose = binding.edtPurPose.text.toString().trim()
        val link = binding.edtMobileOrLink.text.toString().trim()
        val minutes = when {
            durationIndex < 0 -> 0
            isCustomDuration -> binding.edtSlotCustomDuration.text.toString().trim().toIntOrNull() ?: 0
            else -> durations[durationIndex]
        }
        val customError = if (binding.edtSlotCustomDuration.text.isNullOrBlank()) R.string.enter_the_slot_duration
        else R.string.minutes_should_greater_then_zero
        val checks = listOf(
            Triple(binding.edtPurPose, purpose.isEmpty(), R.string.enter_the_purpose_of_meeting),
            Triple(binding.rytLink, isOnlineMeeting && link.isEmpty(), R.string.paste_the_meeting_link),
            Triple(binding.rytClasses, isSelectedList.isEmpty(), R.string.select_section_and_standard),
            Triple(binding.rytPickDate, selectedDates.isEmpty(), R.string.kindly_select_the_date),
            Triple(binding.rytPickFromTime, startCalendar == null, R.string.kindly_select_the_start_time),
            Triple(binding.rytToTime, endCalendar == null, R.string.kindly_select_the_end_time),
            Triple(binding.rytPickDuration, durationIndex < 0, R.string.kindly_select_the_slot_duration),
            Triple(binding.rytSlotCustomEdit, isCustomDuration && minutes == 0, customError)
        )
        checks.forEach { (field, missing, _) -> field.isActivated = missing }
        checks.firstOrNull { it.second }?.let { (field, _, message) ->
            toast(getString(message))
            val at = android.graphics.Rect()
            field.getDrawingRect(at)
            binding.scrForm.offsetDescendantRectToMyCoords(field, at)
            binding.scrForm.smoothScrollTo(0, (at.top - resources.getDimensionPixelSize(R.dimen.sixty)).coerceAtLeast(0))
            return null
        }
        return MeetingCreationData(
            purpose = purpose,
            meetingMode = isMeetingMode,
            meetingLink = if (isOnlineMeeting) link else "",
            selectedSections = isSelectedList,
            selectedDates = selectedDates,
            fromTime = timeText(startCalendar),
            toTime = timeText(endCalendar),
            slotDuration = minutes.toString(),
            slotsCount = isSlotsCount.toString(),
            break_time = if (binding.switchBreak.isChecked) breakMinutes.toString() else "0"
        )
    }

    private fun sectionsJson(meetingData: MeetingCreationData) = JsonArray().apply {
        for (section in meetingData.selectedSections) add(JsonObject().apply {
            addProperty("section_id", section.section_id)
            addProperty("class_id", section.class_id)
        })
    }

    // every value comes from the form above
    private fun isCheckAvailableSlots() {
        val meetingData = validateMeetingInputs() ?: return
        val slotsTiming = splitIntoSlots(
            startTime = meetingData.fromTime,
            endTime = meetingData.toTime,
            slotDurationMinutes = meetingData.slotDuration.toInt(),
            breakMinutes = meetingData.break_time!!.toInt(),
            breakAfterSlots = if (binding.switchBreak.isChecked) isSlotsCount else 0
        )
        if (slotsTiming.isEmpty()) {
            // the slot is longer than the chosen time
            binding.rytPickDuration.isActivated = true
            toast(getString(R.string.no_slots_found_for_selected_date_s_and_time))
            return
        }
        val jsonArray = JsonArray()
        for (date in meetingData.selectedDates) {
            jsonArray.add(JsonObject().apply {
                addProperty("date", DateFormatterUtil.normalizeToApiFormat(date))
                addProperty("event_name", meetingData.purpose)
                addProperty("from_time", meetingData.fromTime)
                addProperty("to_time", meetingData.toTime)
                addProperty("duration", meetingData.slotDuration)
                addProperty("event_link", meetingData.meetingLink)
                addProperty("break_time", meetingData.break_time)
                addProperty("meeting_mode", meetingData.meetingMode)
                add("slots", JsonArray().apply {
                    for (slot in slotsTiming) add(JsonObject().apply {
                        addProperty("from_time", slot.fromTime)
                        addProperty("to_time", slot.toTime)
                    })
                })
                add("std_sec_details", sectionsJson(meetingData))
            })
        }
        Constant.showLoading(this)
        appViewModel!!.isSlotValidationForStaff(isAccessToken!!, jsonArray, this)
    }

    // --- slot generator ---
    fun splitIntoSlots(
        startTime: String,
        endTime: String,
        slotDurationMinutes: Int,
        breakMinutes: Int,
        breakAfterSlots: Int = 0 // 0 => no break
    ): List<SlotTiming> {
        val slots = mutableListOf<SlotTiming>()
        val sdf = SimpleDateFormat("hh:mm a", Locale.ENGLISH)

        val startDate = try {
            sdf.parse(startTime)
        } catch (e: Exception) {
            null
        }
        val endDate = try {
            sdf.parse(endTime)
        } catch (e: Exception) {
            null
        }
        if (startDate == null || endDate == null) {
            Log.e(
                "splitIntoSlots",
                "Invalid start or end time format. start=$startTime end=$endTime"
            )
            return slots
        }

        // Defensive: if slot duration <=0 or start >= end, nothing to do
        if (slotDurationMinutes <= 0 || !startDate.before(endDate)) return slots

        var cursor = Calendar.getInstance().apply { time = startDate }
        val endCal = Calendar.getInstance().apply { time = endDate }

        var slotCounter = 0

        while (cursor.before(endCal)) {
            val slotStart = cursor.time

            // compute slot end
            val slotEndCal = Calendar.getInstance().apply { time = slotStart }
            slotEndCal.add(Calendar.MINUTE, slotDurationMinutes)

            // if slot end is after overall end -> stop
            if (slotEndCal.time.after(endCal.time)) break

            // add slot
            slots.add(
                SlotTiming(
                    fromTime = sdf.format(slotStart),
                    toTime = sdf.format(slotEndCal.time)
                )
            )
            slotCounter++

            // Advance cursor: normally to the end of this slot
            cursor.time = slotEndCal.time

            // If we need to add a break after every N slots
            if (breakAfterSlots > 0 && slotCounter % breakAfterSlots == 0 && breakMinutes > 0) {
                // add break minutes
                cursor.add(Calendar.MINUTE, breakMinutes)

                // If cursor now exceeds end time, break the loop
                if (!cursor.before(endCal)) break
            }
        }

        Log.d(
            "splitIntoSlots",
            "Generated ${slots.size} slots. breakAfterSlots=$breakAfterSlots breakMinutes=$breakMinutes"
        )
        return slots
    }


    data class SlotTiming(
        val fromTime: String,
        val toTime: String
    )

    private fun formatTimeWithAMPM(time: String): String {
        return try {
            // If already includes AM/PM
            if (time.contains("AM", true) || time.contains("PM", true)) {
                return time.trim()
            }

            val inputFormats = listOf(
                SimpleDateFormat("HH:mm", Locale.ENGLISH),
                SimpleDateFormat("H:mm", Locale.ENGLISH)
            )

            val outputFormat = SimpleDateFormat("hh:mm a", Locale.ENGLISH)

            var date: Date? = null
            for (format in inputFormats) {
                try {
                    date = format.parse(time)
                    if (date != null) break
                } catch (_: Exception) {
                }
            }

            date?.let { outputFormat.format(it) } ?: time
        } catch (e: Exception) {
            time
        }
    }

    // ---------------- slots page ----------------

    /** [data] = validation response: every slot of each date, available or not. */
    private fun showSlots(data: List<ValidatedSlot>?) {
        val meetingData = validateMeetingInputs() ?: return
        slotGroups = data.orEmpty().filter { !it.slots.isNullOrEmpty() }
            .map { AvailableSlotGroup(it.date, it.slots.sortedBy { s -> PtmTime.minutes(s.slot_from) ?: 0 }.toMutableList()) }
        if (slotGroups.isEmpty()) {
            PtmPopups.message(this, getString(R.string.no_slots_found_for_selected_date_s_and_time), "")
            return
        }
        val page = binding.pageSlots
        page.lblSlotsTitle.text = if (slotGroups.size == 1) Constant.formatDatepostedby(slotGroups[0].date)
        else resources.getQuantityString(R.plurals.sc_pt_dates_count, slotGroups.size, slotGroups.size)
        page.lblSlotsSub.text = getString(
            R.string.sc_pt_range, meetingData.fromTime, meetingData.toTime, meetingData.slotDuration.toInt()
        )
        slotsAdapter = CheckAvailableSlotsDate(slotGroups) { showOpenButton() }
        page.rcySlots.layoutManager = LinearLayoutManager(this)
        page.rcySlots.adapter = slotsAdapter
        showOpenButton()

        slotsBack.isEnabled = true
        currentFocus?.clearFocus()
        page.root.visibility = View.VISIBLE
        page.root.alpha = 0f
        page.root.translationY = resources.getDimension(R.dimen.twenty_eight)
        page.root.animate().alpha(1f).translationY(0f).setDuration(260).start()
    }

    private fun showOpenButton() {
        val any = slotsAdapter?.slotsToOpen().orEmpty().isNotEmpty()
        binding.pageSlots.btnOpenSlots.isEnabled = any
        binding.pageSlots.lblOpenSlots.isEnabled = any
        binding.pageSlots.imgOpenSlots.setColorFilter(getColor(if (any) R.color.white else R.color.sc_pt_grey))
    }

    private fun closeSlots() {
        slotsBack.isEnabled = false
        val page = binding.pageSlots.root
        page.animate().alpha(0f).translationY(resources.getDimension(R.dimen.twenty_eight)).setDuration(180)
            .withEndAction { page.visibility = View.GONE }.start()
    }

    override fun onBackPressed() {
        if (slotsBack.isEnabled) closeSlots() else super.onBackPressed()
    }

    private fun confirmSlots() {
        val adapter = slotsAdapter ?: return
        val meetingData = validateMeetingInputs() ?: return
        val open = adapter.slotsToOpen()
        if (open.isEmpty()) {
            toast(getString(R.string.please_select_at_least_one_available_slot))
            return
        }
        val days = slotGroups.map { group ->
            PtmDaySummary(
                date = Constant.formatDatepostedby(group.date),
                minutes = meetingData.slotDuration.toInt(),
                from = group.slots.first().slot_from,
                to = group.slots.last().slot_to,
                slots = adapter.openState(group.date)
            )
        }
        PtmPopups.confirm(
            this, getString(R.string.confirm_slot_creation),
            getString(R.string.are_you_sure_you_want_to_create_slots_for_the_selected_dates), days
        ) { isCreateSlots(meetingData, open) }
    }

    private fun isCreateSlots(meetingData: MeetingCreationData, open: List<Pair<String, SlotAvailability>>) {
        val jsonArray = JsonArray()
        for ((date, slots) in open.groupBy({ it.first }, { it.second })) {
            jsonArray.add(JsonObject().apply {
                addProperty("date", date)
                addProperty("event_name", meetingData.purpose)
                addProperty("from_time", meetingData.fromTime)
                addProperty("to_time", meetingData.toTime)
                addProperty("duration", meetingData.slotDuration.toInt())
                addProperty("event_link", meetingData.meetingLink)
                addProperty("break_time", meetingData.break_time!!.toInt())
                addProperty("meeting_mode", meetingData.meetingMode)
                add("std_sec_details", sectionsJson(meetingData))
                add("slots", JsonArray().apply {
                    for (slot in slots) add(JsonObject().apply {
                        addProperty("from_time", formatTimeWithAMPM(slot.slot_from))
                        addProperty("to_time", formatTimeWithAMPM(slot.slot_to))
                    })
                })
            })
        }
        creatingSlots = open.size
        Constant.showLoading(this)
        appViewModel!!.isSlotCreating(isAccessToken!!, jsonArray, this)
    }
}
