package com.vs.schoolmessenger.Parent.LSRW

import android.view.View
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.LSRW.Model.LsrwSkillResponse
import com.vs.schoolmessenger.Parent.LSRW.Model.SkillData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showNoMatch
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.backToParentDashboard
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.LsrwBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The listening, speaking, reading and writing skills the chosen child got. */
class LSRW : BaseActivity<LsrwBinding>() {

    override fun getViewBinding(): LsrwBinding = LsrwBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var skills = emptyList<SkillData>()
    private val skillAdapter = LSRWAdapter(::openSkill)

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        Constant.SELECTED_MENU_ID = Constant.M_LSRW // a notification does not set it; the upload folder depends on it
        // the name of the tapped menu; empty when a notification brings none
        val title = Constant.isSelectedMenuName.ifBlank { getString(R.string.lsrw) }
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, title)
        keepContentAboveKeyboard()
        onBackPressedDispatcher.addCallback(this) { backToParentDashboard() }
        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        setupSearch()
        binding.rvSkills.adapter = skillAdapter
        binding.lytNothing.ghostRows.show(GhostRows.SKILLS)

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.islsrwSkilllist?.observe(this, ::onLoaded)
        }
        loadSkills()
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.isVisible = false
        button.contentDescription = getString(R.string.sc_ls_search)
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_ls_search)
        binding.search.edtSearch.doAfterTextChanged { if (skills.isNotEmpty()) showSkills() }
    }

    private fun loadSkills() {
        binding.search.close()
        showOnly(null)
        Constant.showLoading(this)
        appViewModel?.islsrwSkilllist(accessToken, this)
    }

    private fun onLoaded(answer: LsrwSkillResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            showOnly(binding.lytEmpty.root)
            binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadSkills
            )
            return
        }
        skills = if (answer.status) answer.data.orEmpty() else emptyList()
        binding.toolbarLayout.imgSearchToolBar.isVisible = skills.isNotEmpty()
        if (skills.isEmpty()) {
            val message = answer.message?.takeUnless { it.isBlank() }
            binding.lytNothing.lblNothing.text = message ?: getString(R.string.sc_ls_not_found)
            showOnly(binding.lytNothing.root)
            return
        }
        showSkills()
        highlightSkillOfNotification()
        addRewardPoints()
    }

    /** The skills that fit the search. */
    private fun showSkills() {
        val search = binding.search.edtSearch.text.trim()
        val found = skills.filter { skill ->
            listOf(skill.subject, skill.activity_type, skill.title, skill.description, skill.sent_by)
                .any { it.orEmpty().contains(search, ignoreCase = true) }
        }
        skillAdapter.show(found)
        showOnly(if (found.isEmpty()) binding.lytEmpty.root else binding.rvSkills)
        if (found.isEmpty()) binding.lytEmpty.showNoMatch(getString(R.string.sc_ls_not_found))
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvSkills, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    private fun openSkill(skill: SkillData) {
        if (skill.is_unread) markAsRead(skill)
        SkillTask.open(this, skill)
    }

    private fun markAsRead(skill: SkillData) {
        skill.is_unread = false
        showSkills()
        val request = JsonObject().apply {
            addProperty(APIKeyNames.type, READ_TYPE)
            addProperty(APIKeyNames.detail_id, skill.detail_id)
        }
        appViewModel?.isUpdateStatusCommunication(accessToken, request, this)
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@LSRW))
            addProperty(APIKeyNames.activity, Constant.add_points_view_lsrw)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints(accessToken, request, this)
    }

    /** The skill a notification is about gets a colour for a moment. */
    private fun highlightSkillOfNotification() {
        val skillId = intent.getStringExtra(Constant.header_id) ?: return
        val index = skills.indexOfFirst { it.id == skillId }
        if (index < 0) return
        binding.rvSkills.scrollToPosition(index)
        skillAdapter.highlight(skills[index])
        lifecycleScope.launch {
            delay(Constant.TIME_OUT)
            skillAdapter.highlight(null)
        }
    }

    private companion object {
        const val READ_TYPE = "LSRW" // type of the read-status API
    }
}
