package com.vs.schoolmessenger.School.LessonPlan

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanCreateModel.LessonPlanTemplate
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDatePickerDialog
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.ItemLessonPlanInputBinding
import com.vs.schoolmessenger.databinding.LessonPlanFormBinding
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Creates or edits a lesson plan. The school decides on the fields, so the form is built from the API. */
class LessonPlanForm : BaseActivity<LessonPlanFormBinding>() {

    override fun getViewBinding(): LessonPlanFormBinding = LessonPlanFormBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var sectionSubjectId = "" // to create: from the staff report
    private var particularId = "" // to edit: from the list of lesson plans
    private var requestType = ""
    private var fields = emptyList<LessonPlanTemplate>()

    private val isEdit get() = particularId.isNotEmpty()

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        sectionSubjectId = intent.getStringExtra(EXTRA_SECTION_SUBJECT).orEmpty()
        particularId = intent.getStringExtra(EXTRA_PARTICULAR).orEmpty()
        requestType = intent.getStringExtra(EXTRA_REQUEST_TYPE).orEmpty()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.lblParentToolBar.setText(
            if (isEdit) R.string.edit_lesson_plan else R.string.create_lesson_plan
        )
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.btnCancel.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.btnSave.setText(if (isEdit) R.string.Update else R.string.Create)
        binding.btnSave.setOnClickListener { askToSave() }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getlpeditReport?.observe(this) { answer ->
                onLoaded(answer?.data.takeIf { answer?.status == true }, answer?.message, canTryAgain = answer == null)
            }
            it.getlpcreateReport?.observe(this) { answer ->
                onLoaded(answer?.data.takeIf { answer?.status == true }, answer?.message, canTryAgain = answer == null)
            }
            it.isupdatelessonplan?.observe(this) { answer -> onSaved(answer?.status == true, answer?.message) }
            it.iscreatelessonplan?.observe(this) { answer -> onSaved(answer?.status == true, answer?.message) }
        }
        loadFields()
    }

    private fun loadFields() {
        binding.lytEmpty.root.isVisible = false
        Constant.showLoading(this)
        if (isEdit) appViewModel?.getlpeditReport(accessToken, particularId, requestType, this)
        else appViewModel?.getlpcreateReport(accessToken, requestType, this)
    }

    private fun onLoaded(answer: List<LessonPlanTemplate>?, message: String?, canTryAgain: Boolean) {
        Constant.hideLoading(this)
        fields = answer.orEmpty()
        fields.forEach { it.value = filledIn(it.value) }
        binding.lytFooter.isVisible = fields.isNotEmpty()
        binding.lytFields.removeAllViews()
        fields.forEach(::addField)
        if (fields.isEmpty()) {
            binding.lytEmpty.show(
                message ?: getString(R.string.something_went_wrong_please_try_again_later),
                onTryAgain = if (canTryAgain) ::loadFields else null
            )
        }
    }

    private fun addField(field: LessonPlanTemplate) {
        val view = ItemLessonPlanInputBinding.inflate(layoutInflater, binding.lytFields, true)
        view.lblName.text = field.name
        // A new lesson plan starts with the first choice of each list
        val isList = field.field_type == Constant.dropdown
        if (isList && !isEdit && field.value !in field.field_data.orEmpty()) {
            field.value = field.field_data?.firstOrNull()
        }
        when {
            field.is_disable -> {
                view.lblLocked.isVisible = true
                view.lblLocked.text = valueInWords(this, field.value).ifEmpty { getString(R.string.fee_no_value) }
            }

            isList -> showChoice(view.lblChoice, field, R.drawable.ic_sc_tp_caret_down) { openList(it, field) }
            field.field_type == Constant.datepicker ->
                showChoice(view.lblChoice, field, R.drawable.ic_sc_lw_calendar_field) { openDatePicker(it, field) }

            else -> showText(view, field)
        }
    }

    private fun showChoice(
        choice: TextView, field: LessonPlanTemplate, @DrawableRes icon: Int, onOpen: (TextView) -> Unit
    ) {
        choice.isVisible = true
        choice.text = valueInWords(this, field.value)
        choice.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, icon, 0)
        choice.setOnClickListener { onOpen(choice) }
    }

    private fun showText(view: ItemLessonPlanInputBinding, field: LessonPlanTemplate) {
        view.edtText.id = View.generateViewId() // each field has its own label
        view.lblName.labelFor = view.edtText.id
        view.edtText.isVisible = true
        view.edtText.setText(field.value)
        view.edtText.doAfterTextChanged { field.value = it.toString() }
    }

    private fun openList(choice: TextView, field: LessonPlanTemplate) {
        val options = field.field_data.orEmpty()
        ScDropdown.show(choice, options, options.indexOf(field.value)) {
            field.value = options[it]
            choice.text = options[it]
        }
    }

    private fun openDatePicker(choice: TextView, field: LessonPlanTemplate) {
        val start = apiDate(field.value) ?: LocalDate.now()
        ScDatePickerDialog(this, { _, year, month, day ->
            field.value = LocalDate.of(year, month + 1, day).asApiDate()
            choice.text = valueInWords(this, field.value)
        }, start.year, start.monthValue - 1, start.dayOfMonth).show()
    }

    private fun askToSave() {
        val values = if (isEdit) changedValues() else newValues()
        if (values.length() == 0) {
            PtmPopups.message(this, getString(R.string.fail), getString(R.string.no_editable_data_to_update))
            return
        }
        val question = if (isEdit) R.string.are_you_sure_you_want_to_update_this_lesson_plan else R.string.sc_lp_ask_create
        PtmPopups.confirm(this, getString(R.string.confirmation), getString(question)) { save(values) }
    }

    /** Only fields that can change and are filled in. */
    private fun changedValues() = JSONArray().apply {
        fields.filter { !it.is_disable && !it.value.isNullOrEmpty() }.forEach { put(keyValue(it.field_id, it.value)) }
    }

    /** All fields; here the API names a field by its id. */
    private fun newValues() = JSONArray().apply { fields.forEach { put(keyValue(it.id, it.value.orEmpty())) } }

    private fun keyValue(id: String?, value: String?) =
        JSONObject().put(Constant.field_id, id).put(APIKeyNames.value, value)

    private fun save(values: JSONArray) {
        Constant.showLoading(this)
        val request = JSONObject().put(APIKeyNames.key_value_data, values)
        if (isEdit) {
            request.put(APIKeyNames.particular_id, particularId)
            appViewModel?.isupdatelessonplan(accessToken, request.jsonBody(), this)
        } else {
            request.put(APIKeyNames.section_subject_id, sectionSubjectId)
            appViewModel?.iscreatelessonplan(accessToken, request.jsonBody(), this)
        }
    }

    /** Saved: back to the list, which loads again. Not saved: the form stays as it is filled in. */
    private fun onSaved(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (isDone) HomeworkPopups.success(this, message.orEmpty()) { finish() }
        else PtmPopups.message(
            this, getString(R.string.fail),
            message ?: getString(R.string.something_went_wrong_please_try_again_later)
        )
    }

    companion object {
        private const val EXTRA_SECTION_SUBJECT = "section_subject_id"
        private const val EXTRA_PARTICULAR = "particular_id"
        private const val EXTRA_REQUEST_TYPE = "request_type"

        fun openToCreate(context: Context, sectionSubjectId: String, requestType: String) =
            open(context, EXTRA_SECTION_SUBJECT, sectionSubjectId, requestType)

        fun openToEdit(context: Context, particularId: String, requestType: String) =
            open(context, EXTRA_PARTICULAR, particularId, requestType)

        private fun open(context: Context, key: String, id: String, requestType: String) = context.startActivity(
            Intent(context, LessonPlanForm::class.java).putExtra(key, id).putExtra(EXTRA_REQUEST_TYPE, requestType)
        )
    }
}

fun JSONObject.jsonBody(): RequestBody =
    toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
