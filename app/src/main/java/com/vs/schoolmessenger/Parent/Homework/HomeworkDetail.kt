package com.vs.schoolmessenger.Parent.Homework

import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.GetHomeworkDetails
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.files
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Attachment.makeLinksTappable
import com.vs.schoolmessenger.School.Attachment.showLargePrints
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ParentHomeworkDetailBinding

/** One homework of the child, with its files. An open one can be marked as completed. */
class HomeworkDetail : BaseActivity<ParentHomeworkDetailBinding>() {

    override fun getViewBinding(): ParentHomeworkDetailBinding = ParentHomeworkDetailBinding.inflate(layoutInflater)

    private var appViewModel: App? = null

    override fun setupViews() {
        super.setupViews()
        val homework: GetHomeworkDetails? =
            Gson().fromJson(intent.getStringExtra(EXTRA_HOMEWORK), GetHomeworkDetails::class.java)
        if (homework == null) {
            finish()
            return
        }
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        showPage(homework)
        showFiles(homework)
        binding.btnComplete.isVisible = !homework.is_completed
        binding.btnComplete.setOnClickListener { complete(homework) }
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isHomeWorkComplete?.observe(this) { answer -> onCompleted(homework, answer?.status == true, answer?.message) }
        }
    }

    private fun showPage(homework: GetHomeworkDetails) = with(binding.lytPage) {
        lytSubject.stackOnLargeText()
        showHomework(homework, files = 0) // they stand under the page
        lblTitle.setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.twenty_two_sp))
        lblDescription.setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.sixteen_sp))
        lblDescription.makeLinksTappable()
    }

    private fun showFiles(homework: GetHomeworkDetails) {
        val files = homework.files
        binding.lytPrints.isVisible = files.isNotEmpty()
        binding.lytPrints.showLargePrints(files) {
            Constant.isVideoPostedDate = homework.created_on // read by the file viewer
            NoticeBoardUi.openFile(this, files, files[it])
        }
    }

    private fun complete(homework: GetHomeworkDetails) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty(APIKeyNames.id, homework.id) }
        appViewModel?.isHomeWorkComplete(SharedPreference.getChildDetails(this)?.access_token.orEmpty(), request, this)
    }

    /** [message] is what the API says, null when the server gave no answer. */
    private fun onCompleted(homework: GetHomeworkDetails, isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (!isDone) {
            val problem = message ?: getString(R.string.Something_went_wrong_Please_try_again)
            Toast.makeText(this, problem, Toast.LENGTH_SHORT).show()
            return
        }
        HomeworkPopups.success(
            this, getString(R.string.that_s_it_homework_done_you_re_amazing),
            decorate = { it.lblPopupTitle.setText(R.string.Well_done) }
        ) {
            Constant.isCompletedHomeworkId = homework.id // the list then shows it as completed
            finish()
        }
    }

    companion object {
        private const val EXTRA_HOMEWORK = "homework"

        /** Sent as JSON, not Parcelable: a field the API leaves out is null and would crash the parcel code. */
        fun open(context: Context, homework: GetHomeworkDetails) = context.startActivity(
            Intent(context, HomeworkDetail::class.java).putExtra(EXTRA_HOMEWORK, Gson().toJson(homework))
        )
    }
}
