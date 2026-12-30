package com.vs.schoolmessenger.School.LeaveRequests

import android.content.Intent
import android.graphics.Rect
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.RequestLeave.DayHalf
import com.vs.schoolmessenger.Parent.RequestLeave.LeavePeriod
import com.vs.schoolmessenger.Parent.RequestLeave.LeaveRequestModel.LeaveRequestUpdate
import com.vs.schoolmessenger.Parent.RequestLeave.getCatorgiesData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.ScMonthGrid
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.toCalendar
import com.vs.schoolmessenger.Utils.toLocalDate
import com.vs.schoolmessenger.databinding.ActivityNewLeaveRequestBinding
import java.time.LocalDate
import java.util.Locale

/**
 * Asks for leave, or changes an application that still waits when [editExtra] is sent along. The parent page and
 * the staff page add their own API calls.
 */
abstract class LeaveForm : BaseActivity<ActivityNewLeaveRequestBinding>() {

    /** What is filled in. */
    private data class Form(val typeId: Int?, val reason: String, val period: LeavePeriod)

    private enum class DateField { FROM, TO }

    /** Name of the extra that is true when an application is changed. */
    protected abstract val editExtra: String
    protected val isEdit: Boolean get() = intent.getBooleanExtra(editExtra, false)

    private var appViewModel: App? = null
    private var types: List<getCatorgiesData> = emptyList()
    private var typeId: Int? = null
    private var period = LeavePeriod()
    private var openField: DateField? = null

    /** The application before it was changed; null for a new one. */
    private var original: Form? = null

    /** Missing fields are only pointed out after the first try to send. */
    private var hasTriedToSend = false

    private val calendar by lazy {
        ScMonthGrid(this, ScPickerSheet.localeOf(this), isPeriodLook = true, layoutId = R.layout.sc_month_grid_inline)
    }

    protected abstract fun showHeader()

    /** Observes the three answers and hands them to [onTypesAnswered], [onApplied] and [onUpdated]. */
    protected abstract fun observeAnswers(app: App)

    protected abstract fun requestTypes(app: App)

    protected abstract fun sendApplication(app: App, application: JsonObject)

    protected abstract fun sendUpdate(app: App, update: LeaveRequestUpdate)

    override fun getViewBinding() = ActivityNewLeaveRequestBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showHeader()
        keepContentAboveKeyboard()
        binding.btnSend.setText(if (isEdit) R.string.update_leave else R.string.apply_leave)
        binding.lytSessions.stackOnLargeText()

        if (isEdit) readApplication()
        setupFields()
        setupCalendar()
        showForm()
        if (isEdit) openCalendar(DateField.FROM)

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            observeAnswers(it)
        }
        Constant.showLoading(this)
        appViewModel?.let(::requestTypes)
    }

    /** The application comes from the row that was tapped in the list, see [putLeave]. */
    private fun readApplication() {
        typeId = intent.getIntExtra(Constant.isLeaveTypeID, 0)
        binding.edtCause.setText(intent.getStringExtra(Constant.isReason).orEmpty())
        period = LeavePeriod(
            from = intent.getStringExtra(Constant.isLeaveFrom).toLocalDate(Constant.ddMMyyyy),
            to = intent.getStringExtra(Constant.isLeaveTo).toLocalDate(Constant.ddMMyyyy),
            fromHalf = DayHalf.of(intent.getStringExtra(Constant.isFromSession)) ?: DayHalf.FIRST,
            toHalf = DayHalf.of(intent.getStringExtra(Constant.isToSession)) ?: DayHalf.SECOND
        )
        original = filledIn()
    }

    private fun filledIn() = Form(typeId, binding.edtCause.text.toString().trim(), period)

    private fun setupFields() {
        binding.lblType.setOnClickListener { field ->
            ScDropdown.show(field, types.map { it.name.orEmpty() }, types.indexOfFirst { it.id == typeId }) {
                typeId = types[it].id
                showForm()
            }
        }
        binding.edtCause.doAfterTextChanged { showErrors() }
        binding.lblFromDate.setOnClickListener { toggleCalendar(DateField.FROM) }
        binding.lblToDate.setOnClickListener { toggleCalendar(DateField.TO) }
        binding.lblFromHalf.setOnClickListener { field ->
            pickHalf(field, period.fromHalf) { period = period.copy(fromHalf = it) }
        }
        binding.lblToHalf.setOnClickListener { field ->
            pickHalf(field, period.toHalf) { period = period.copy(toHalf = it) }
        }
        binding.btnCalendarDone.setOnClickListener { closeCalendar() }
        binding.btnSend.setOnClickListener { send() }
    }

    private fun pickHalf(field: View, selected: DayHalf, onPick: (DayHalf) -> Unit) {
        val halves = DayHalf.values()
        ScDropdown.show(field, halves.map { getString(it.label) }, selected.ordinal) {
            onPick(halves[it])
            showForm()
        }
    }

    // region Calendar

    private fun setupCalendar() {
        binding.lytGrid.addView(
            calendar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        calendar.isPicked = { day -> day.toLocalDate().let { it == period.from || it == period.to } }
        calendar.isBand = { day -> period.holds(day.toLocalDate()) }
        calendar.onDay = { day ->
            val date = day.toLocalDate()
            period = if (openField == DateField.TO) period.copy(to = date) else period.copy(from = date)
            showForm()
        }
    }

    private fun toggleCalendar(field: DateField) = if (openField == field) closeCalendar() else openCalendar(field)

    private fun openCalendar(field: DateField) {
        openField = field
        hideKeyboard()
        val today = LocalDate.now()
        val isFrom = field == DateField.FROM
        val first = if (isFrom) today.minusMonths(1) else period.from ?: today
        calendar.first = first.toCalendar()
        calendar.last = (if (isFrom) today else first).plusYears(1).toCalendar()
        calendar.findViewById<TextView>(R.id.lblGridTitle)
            .setText(if (isFrom) R.string.select_from_date else R.string.select_to_date)
        calendar.open((if (isFrom) period.from else period.to ?: period.from)?.toCalendar() ?: today.toCalendar())
        binding.lytCalendar.isVisible = true
        showForm()
        binding.scrollForm.post { binding.scrollForm.smoothScrollTo(0, binding.lytDates.top) }
    }

    private fun closeCalendar() {
        openField = null
        binding.lytCalendar.isVisible = false
        showForm()
    }

    private fun hideKeyboard() {
        binding.edtCause.clearFocus()
        getSystemService<InputMethodManager>()?.hideSoftInputFromWindow(binding.edtCause.windowToken, 0)
    }

    // endregion

    private fun showForm() {
        val type = types.firstOrNull { it.id == typeId }?.name
        binding.lblType.text = type ?: getString(R.string.sc_lv_select_type)
        binding.lblType.colourWith(if (type == null) R.color.sc_ink_muted else R.color.sc_ink)
        binding.lblFromDate.showDate(period.from, DateField.FROM)
        binding.lblToDate.showDate(period.to, DateField.TO)
        binding.lblFromHalf.setText(period.fromHalf.label)
        binding.lblToHalf.setText(period.toHalf.label)
        val days = period.days
        binding.imgArrow.isVisible = days == null
        binding.lblDays.isVisible = days != null
        binding.lblDays.text = days?.let(::daysText)
        showErrors()
    }

    private fun TextView.showDate(date: LocalDate?, field: DateField) {
        text = date?.format("dd MMM yyyy", ScPickerSheet.localeOf(context)) ?: getString(R.string.select_date)
        colourWith(if (date == null) R.color.sc_ink_muted else R.color.sc_ink)
        val isOpen = openField == field
        isSelected = isOpen
        setBackgroundColor(ContextCompat.getColor(context, if (isOpen) R.color.sc_primary_soft else android.R.color.transparent))
    }

    private fun daysText(days: Double): String {
        val whole = days.toInt()
        return if (days == whole.toDouble()) resources.getQuantityString(R.plurals.sc_nb_days, whole, whole)
        else getString(R.string.one_view_att_n_days, days.toString())
    }

    private fun showErrors() {
        val form = filledIn()
        val hasType = types.any { it.id == form.typeId }
        binding.lblTypeError.showError(R.string.leave_type_is_required, binding.lblType, hasTriedToSend && !hasType)
        binding.lblCauseError.showError(R.string.reason_is_required, binding.edtCause, hasTriedToSend && form.reason.isEmpty())
        val isDateMissing = hasTriedToSend && !period.isComplete
        binding.lblDateError.showError(
            if (isDateMissing) R.string.both_from_and_to_dates_are_required else R.string.to_date_cannot_be_before_from_date,
            binding.lytDateFields, isDateMissing || period.endsBeforeItStarts
        )
        binding.lblHalfError.showError(
            R.string.from_session_cannot_be_after_to_session_on_the_same_day, binding.lblToHalf, period.halfEndsBeforeItStarts
        )
    }

    private fun TextView.showError(@StringRes message: Int, field: View, isWrong: Boolean) {
        setText(message)
        isVisible = isWrong
        field.isActivated = isWrong
    }

    // region Sending

    private fun send() {
        hasTriedToSend = true
        hideKeyboard()
        showErrors()
        val firstError = listOf(binding.lblTypeError, binding.lblCauseError, binding.lblDateError, binding.lblHalfError)
            .firstOrNull { it.isVisible }
        when {
            firstError != null -> firstError.run { requestRectangleOnScreen(Rect(0, 0, width, height)) }
            original == null -> confirm(R.string.Are_you_sure_you_want_to_apply_for_leave, ::apply)
            original == filledIn() -> EventPopups.failed(this, getString(R.string.no_changes_made)) {}
            else -> confirm(R.string.Are_you_sure_you_want_to_update_this_request, ::update)
        }
    }

    private fun confirm(@StringRes question: Int, onYes: () -> Unit) = HomeworkPopups.show(this) { popup, dialog ->
        EventPopups.showSign(popup, R.drawable.ic_sc_paper_plane_tilt_bold)
        popup.lblPopupTitle.setText(R.string.confirmation)
        popup.lblPopupText.setText(question)
        popup.btnPopupCancel.setOnClickListener { dialog.dismiss() }
        popup.btnPopupYes.setOnClickListener {
            dialog.dismiss()
            Constant.showLoading(this)
            onYes()
        }
    }

    private fun apply() {
        val form = filledIn()
        val request = JsonObject().apply {
            addProperty(APIKeyNames.leave_from, form.period.from.forApi())
            addProperty(APIKeyNames.leave_to, form.period.to.forApi())
            addProperty(APIKeyNames.reason, form.reason)
            addProperty(APIKeyNames.f_session, form.period.fromHalf.apiCode)
            addProperty(APIKeyNames.t_session, form.period.toHalf.apiCode)
            addProperty(APIKeyNames.leave_type, form.typeId)
        }
        appViewModel?.let { sendApplication(it, request) }
    }

    private fun update() {
        val form = filledIn()
        val request = LeaveRequestUpdate(
            id = intent.getStringExtra(Constant.isIdValue).orEmpty(),
            leave_from = form.period.from.forApi(),
            leave_to = form.period.to.forApi(),
            reason = form.reason,
            f_session = form.period.fromHalf.apiCode,
            t_session = form.period.toHalf.apiCode,
            leave_type = form.typeId ?: 0
        )
        appViewModel?.let { sendUpdate(it, request) }
    }

    private fun LocalDate?.forApi(): String = this?.format(Constant.ddMMyyyy, Locale.ENGLISH).orEmpty()

    /** Applied for leave; goes on to [next]. */
    protected fun onApplied(isDone: Boolean, message: String?, next: Class<*>) {
        if (isDone) addRewardPoints()
        onSent(isDone, message, next)
    }

    /** Changed; goes back to the [list]. */
    protected fun onUpdated(isDone: Boolean, message: String?, list: Class<*>) = onSent(isDone, message, list)

    private fun onSent(isDone: Boolean, message: String?, next: Class<*>) {
        Constant.hideLoading(this)
        if (isDone) {
            HomeworkPopups.success(
                this, message.orEmpty(), { EventPopups.showSign(it, R.drawable.ic_sc_paper_plane_tilt_bold) }
            ) { openAndFinish(next) }
        } else EventPopups.failed(this, message) {} // the form stays, to change it
    }

    private fun openAndFinish(page: Class<*>) {
        startActivity(Intent(this, page).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    private fun addRewardPoints() {
        val points = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@LeaveForm))
            addProperty(APIKeyNames.activity, Constant.add_points_apply_leave)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", points, this)
    }

    // endregion

    /** Without the leave types nothing can be asked. [loaded] is null when the API sent none. */
    protected fun onTypesAnswered(loaded: List<getCatorgiesData>?, message: String?) {
        Constant.hideLoading(this)
        types = loaded.orEmpty()
        if (types.isEmpty()) EventPopups.failed(this, message, onOk = ::finish) else showForm()
    }
}

/** The application to change, as [LeaveForm] reads it. */
fun Intent.putLeave(
    id: String?, reason: String?, from: String?, to: String?, fromSession: String?, toSession: String?, typeId: Int?
): Intent = putExtra(Constant.isIdValue, id)
    .putExtra(Constant.isReason, reason)
    .putExtra(Constant.isLeaveFrom, from)
    .putExtra(Constant.isLeaveTo, to)
    .putExtra(Constant.isFromSession, fromSession)
    .putExtra(Constant.isToSession, toSession)
    .putExtra(Constant.isLeaveTypeID, typeId ?: 0)
