package com.vs.schoolmessenger.Parent.LSRW

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.LSRW.MySubmissionModel.ActivityData
import com.vs.schoolmessenger.Parent.LSRW.MySubmissionModel.ActivityResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Attachment.makeLinksTappable
import com.vs.schoolmessenger.School.Attachment.showPrints
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwVoicePlayer
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ItemSubmissionPhotoBinding
import com.vs.schoolmessenger.databinding.MySubmissionBinding

/** What the child sent for an LSRW skill, and the score of the teacher once there is one. */
class MySubmissionView : BaseActivity<MySubmissionBinding>() {

    override fun getViewBinding(): MySubmissionBinding = MySubmissionBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var voices: LsrwVoicePlayer? = null

    override fun setupViews() {
        super.setupViews()
        val child = SharedPreference.getChildDetails(this)?.name.orEmpty()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, child)
        binding.toolbarLayout.lblSchoolName.isVisible = false
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.islsrwmysubmission?.observe(this, ::onLoaded)
        }
        load()
    }

    private fun load() {
        binding.lytEmpty.root.isVisible = false
        Constant.showLoading(this)
        val accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel?.islsrwmysubmission(accessToken, intent.getStringExtra(Constant.id_).orEmpty(), this)
    }

    private fun onLoaded(answer: ActivityResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            binding.lytEmpty.showSign(getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::load)
            return
        }
        val submission = answer.data?.firstOrNull()
        if (!answer.status || submission == null) {
            val message = answer.message?.takeUnless { it.isBlank() }
            binding.lytEmpty.showSign(message ?: getString(R.string.no_data_found))
            return
        }
        showSubmission(submission)
    }

    private fun showSubmission(submission: ActivityData) {
        binding.scrPage.isVisible = true
        binding.lblDescription.showOrHide(submission.description?.trim())
        binding.lblDescription.makeLinksTappable()
        showScore(submission.remark?.trim())

        val files = submission.file_path.toFileItems()
        binding.lblNoFiles.isVisible = files.isEmpty()
        val (voiceFiles, others) = files.partition { it.type == FileType.AUDIO }
        val (photos, documents) = others.partition { it.type == FileType.IMAGE || it.type == FileType.VIDEO }
        showVoices(voiceFiles)
        showDocuments(documents, submission.submitted_date)
        showPhotos(photos, submission.submitted_date)
    }

    /** [remark] is a percentage, such as "68%". Empty until the teacher gave it. */
    private fun showScore(remark: String?) {
        binding.lytScore.isVisible = !remark.isNullOrEmpty()
        binding.lblScore.text = getString(R.string.sc_lw_scored_value, leftToRight(remark).orEmpty())
        val score = remark?.removeSuffix("%")?.trim()?.toDoubleOrNull()
        binding.faceScore.isVisible = score != null
        if (score != null) binding.faceScore.show(score.toInt(), colour(R.color.sc_primary_strong), colour(R.color.sc_nb_skel_tile))
    }

    private fun showVoices(files: List<FileItem>) {
        binding.lytVoices.isVisible = files.isNotEmpty()
        if (files.isEmpty()) return
        voices = LsrwVoicePlayer(
            binding.lytVoices, files.map { it.path }, colour(R.color.sc_primary_strong), colour(R.color.sc_nb_skel_tile)
        )
    }

    private fun showDocuments(files: List<FileItem>, sentOn: String?) {
        binding.lytDocuments.isVisible = files.isNotEmpty()
        binding.lytDocuments.showPrints(
            files, resources.getDimensionPixelSize(R.dimen.hundred_eight), onOpen = { openSkillFile(files, it, sentOn) }
        )
    }

    private fun showPhotos(files: List<FileItem>, sentOn: String?) {
        binding.lytPhotos.isVisible = files.isNotEmpty()
        files.forEachIndexed { index, file ->
            val photo = ItemSubmissionPhotoBinding.inflate(layoutInflater, binding.lytPhotos, true)
            Glide.with(this).load(file.path).centerCrop().into(photo.imgPhoto)
            photo.imgPlay.isVisible = file.type == FileType.VIDEO
            photo.root.contentDescription = getString(R.string.sc_nb_open_attachment, index + 1)
            photo.root.setOnClickListener { openSkillFile(files, index, sentOn) }
        }
    }

    private fun colour(id: Int) = ContextCompat.getColor(this, id)

    override fun onPause() {
        voices?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        voices?.release()
        super.onDestroy()
    }

    companion object {
        fun open(context: Context, skillId: String?) = context.startActivity(
            Intent(context, MySubmissionView::class.java).putExtra(Constant.id_, skillId)
        )
    }
}
