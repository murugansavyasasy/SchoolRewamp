package com.vs.schoolmessenger.Parent.RaiseConcern

import android.graphics.Rect
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.tabs.TabLayout
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.RaiseConcern.ConcernTypeModel.ConcernType
import com.vs.schoolmessenger.Parent.RaiseConcern.ConcernTypeModel.ConcernTypeResponse
import com.vs.schoolmessenger.Parent.RaiseConcern.ParentConcernlistModel.ParentConcern
import com.vs.schoolmessenger.Parent.RaiseConcern.ParentConcernlistModel.ParentConcernResponse
import com.vs.schoolmessenger.Parent.RaiseConcern.RemoveModel.RemoveConcernResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LeaveRequests.colourWith
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.School.SchoolRaiseConcern.Concern
import com.vs.schoolmessenger.School.SchoolRaiseConcern.ConcernAdapter
import com.vs.schoolmessenger.School.SchoolRaiseConcern.ConcernButton
import com.vs.schoolmessenger.School.SchoolRaiseConcern.ConcernList
import com.vs.schoolmessenger.School.SchoolRaiseConcern.asConcern
import com.vs.schoolmessenger.School.SchoolRaiseConcern.showConcernStep
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FilesAnswerForm
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.ItemRaiseToBinding
import com.vs.schoolmessenger.databinding.LayoutConcernFieldsBinding
import com.vs.schoolmessenger.databinding.RaiseConcernBinding

/** The parent tells the school a concern, and follows what the school does about the ones raised before. */
class RaiseConcernActivity : FilesAnswerForm<RaiseConcernBinding>(withVideo = false) {

    /** Who gets the concern; [apiCode] is what the API takes. */
    private enum class RaiseTo(val apiCode: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
        MANAGEMENT("management", R.string.management, R.drawable.ic_sc_nb_buildings_duo),
        PRINCIPAL("principal", R.string.principal, R.drawable.ic_sc_user_circle_duo),
        CLASS_TEACHER("class_teacher", R.string.class_teacher, R.drawable.ic_sc_chalkboard_teacher_duo)
    }

    override fun getViewBinding() = RaiseConcernBinding.inflate(layoutInflater)
    override val form get() = binding.form
    override val schoolId get() = SharedPreference.getChildDetails(this)?.school_id
    override val question = R.string.are_you_sure_you_want_to_raise_this_concern

    private val fields by lazy { LayoutConcernFieldsBinding.inflate(layoutInflater, form.lytFields, false) }
    private val people by lazy { RaiseTo.values().associateWith(::addPerson) }
    private val concernList by lazy {
        ConcernList(
            binding.list, binding.search, binding.toolbarLayout.imgSearchToolBar,
            ConcernAdapter(mapOf(ConcernButton.DELETE to ::askToDelete), ::showConcernStep), ::loadConcerns
        )
    }
    private var appViewModel: App? = null
    private var accessToken = ""

    private var types: List<ConcernType> = emptyList()
    private var typeId: String? = null
    private var raiseTo = RaiseTo.MANAGEMENT

    override fun setupViews() {
        takeChildOfNotification()
        form.edtDescription.setHint(R.string.describe_your_concern)
        form.lblDescriptionError.setText(R.string.please_enter_a_description)
        super.setupViews()
        Constant.SELECTED_MENU_ID = Constant.M_RAISECONCERN // the folder of the uploaded files
        val title = Constant.isSelectedMenuName.ifBlank { getString(R.string.raise_concern) }
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, title)
        setupFields()
        setupTabs()

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isRaiseConcernType?.observe(this, ::onTypesAnswered)
            it.isParentConcernlist?.observe(this, ::onConcernsAnswered)
            it.isRaiseParentConcern?.observe(this) { answer ->
                onSent(
                    answer?.status, answer?.message, { popup -> EventPopups.showSign(popup, R.drawable.ic_sc_flag_duo) },
                    ::showRaised
                )
            }
            it.isRemoveConcern?.observe(this, ::onDeleted)
        }
        loadTypes()
    }

    // region Form

    private fun setupFields() {
        form.lytFields.addView(fields.root, 0)
        NoticeBoardUi.markRequired(fields.lblTypeLabel)
        fields.lblType.setOnClickListener { field ->
            if (types.isEmpty()) loadTypes()
            else ScDropdown.show(field, types.map { it.name.orEmpty() }, types.indexOfFirst { it.id == typeId }) {
                typeId = types[it].id
                fields.lblTypeError.isVisible = false
                showFields()
            }
        }
        showFields()
        fields.lytRaiseTo.stackOnLargeText()
    }

    private fun addPerson(person: RaiseTo) =
        ItemRaiseToBinding.inflate(layoutInflater, fields.lytRaiseTo, true).also { tile ->
            tile.imgPerson.setImageResource(person.icon)
            tile.lblPerson.setText(person.label)
            if (person.ordinal == 0) tile.root.updateLayoutParams<ViewGroup.MarginLayoutParams> { marginStart = 0 }
            tile.root.setOnClickListener {
                raiseTo = person
                showFields()
            }
        }

    private fun showFields() {
        val type = types.firstOrNull { it.id == typeId }?.name
        fields.lblType.text = type ?: getString(R.string.select_a_concern_type)
        fields.lblType.colourWith(if (type == null) R.color.sc_ink_muted else R.color.sc_ink)
        fields.lblType.isActivated = fields.lblTypeError.isVisible
        people.forEach { (person, tile) -> tile.root.isSelected = person == raiseTo }
    }

    private fun showTypeError(message: String) {
        fields.lblTypeError.text = message
        fields.lblTypeError.isVisible = true
        showFields()
    }

    private fun loadTypes() {
        Constant.showLoading(this)
        appViewModel?.isRaiseConcernType(accessToken, this)
    }

    /** Without the types nothing can be sent: a tap on the field asks for them again. */
    private fun onTypesAnswered(answer: ConcernTypeResponse?) {
        Constant.hideLoading(this)
        // Gson leaves the list null when the API does not send it
        types = answer?.data.takeIf { answer?.status == true }.orEmpty()
        fields.lblTypeError.isVisible = false
        if (types.isNotEmpty()) showFields()
        else showTypeError(answer?.message.orEmpty().ifBlank { getString(R.string.Something_went_wrong_Please_try_again) })
    }

    override fun checkOtherFields(): Boolean {
        if (typeId != null) return true
        if (types.isNotEmpty()) showTypeError(getString(R.string.please_select_a_concern_type))
        fields.lblType.run { requestRectangleOnScreen(Rect(0, 0, width, height)) }
        return false
    }

    override fun send(files: List<FileItem>) {
        val request = JsonObject().apply {
            addProperty("concern_type_id", typeId) // from the list of types
            addProperty("raised_to", raiseTo.apiCode)
            addProperty("description", description)
            add("file_path", asJson(files))
        }
        appViewModel?.isRaiseParentConcern(accessToken, request, this)
    }

    /** An empty form, and the new concern in the list. */
    private fun showRaised() {
        clear()
        typeId = null
        raiseTo = RaiseTo.MANAGEMENT
        showFields()
        binding.tabs.getTabAt(RAISED_TAB)?.select()
    }

    // endregion

    // region Raised concerns

    private fun setupTabs() {
        if (isLargeText) binding.tabs.tabMode = TabLayout.MODE_SCROLLABLE // a label is never cut
        listOf(R.string.raise_concern, R.string.raised_concern).forEach {
            binding.tabs.addTab(binding.tabs.newTab().setText(it))
        }
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = showTab(tab.position == RAISED_TAB)
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun showTab(isRaised: Boolean) {
        hideKeyboard()
        form.root.isVisible = !isRaised
        binding.list.root.isVisible = isRaised
        if (isRaised) loadConcerns() else concernList.hideSearch()
    }

    private fun loadConcerns() {
        concernList.hideEmpty()
        Constant.showLoading(this)
        appViewModel?.isParentConcernlist(accessToken, this)
    }

    private fun onConcernsAnswered(answer: ParentConcernResponse?) {
        Constant.hideLoading(this)
        // Gson leaves the list null when the API does not send it
        val loaded = answer?.let { it.data.takeIf { _ -> it.status }.orEmpty().map(::ownConcern) }
        concernList.show(loaded, answer?.message)
    }

    /** Every card is about the same child, so the type stands where the school sees the name. */
    private fun ownConcern(data: ParentConcern): Concern {
        val concern = data.asConcern()
        return concern.copy(
            studentName = concern.type.ifEmpty { concern.studentName },
            className = if (concern.raisedOn.isEmpty()) ""
            else "${getString(R.string.Raised_on)} ${leftToRight(concern.raisedOn)}",
            type = "",
            raisedOn = ""
        )
    }

    private fun askToDelete(concern: Concern) = EventPopups.confirm(
        this, R.string.are_you_sure_you_want_to_delete_this_concern_this_action_cannot_be_undone, R.drawable.ic_sc_trash
    ) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty("id", concern.id) }
        appViewModel?.isRemoveConcern(accessToken, request, this)
    }

    private fun onDeleted(answer: RemoveConcernResponse?) {
        Constant.hideLoading(this)
        if (answer?.status != true) EventPopups.failed(this, answer?.message) {}
        else HomeworkPopups.success(
            this, answer.message.orEmpty(), { EventPopups.showSign(it, R.drawable.ic_sc_trash) }
        ) { loadConcerns() }
    }

    // endregion

    private companion object {
        const val RAISED_TAB = 1
    }
}
