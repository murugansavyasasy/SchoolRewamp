package com.vs.schoolmessenger.School.SchoolRaiseConcern

import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LeaveRequests.pointOut
import com.vs.schoolmessenger.School.QuizExam.showNoMatch
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.databinding.LayoutConcernListBinding
import com.vs.schoolmessenger.databinding.LayoutSearchRowBinding

/** The loaded concerns with their search, or what stands there when there are none; for the school and the parent. */
class ConcernList(
    private val list: LayoutConcernListBinding, private val search: LayoutSearchRowBinding,
    private val searchButton: View, private val adapter: ConcernAdapter, private val onTryAgain: () -> Unit
) {
    private var concerns: List<Concern> = emptyList()

    init {
        searchButton.contentDescription = searchButton.context.getString(R.string.sc_search)
        search.openWith(searchButton)
        search.edtSearch.doAfterTextChanged { if (concerns.isNotEmpty()) showFound() }
        list.rvConcernList.adapter = adapter
    }

    /** [loaded] is null when the server gave no answer; [message] is what the API says about an empty list. */
    fun show(loaded: List<Concern>?, message: String?, onShown: () -> Unit = {}) {
        concerns = loaded.orEmpty()
        searchButton.isVisible = concerns.isNotEmpty()
        if (concerns.isNotEmpty()) {
            showFound(onShown)
            return
        }
        search.close()
        adapter.submitList(emptyList())
        val context = list.root.context
        if (loaded == null) {
            list.lytEmpty.showSign(
                context.getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = onTryAgain
            )
        } else {
            list.lytEmpty.showSign(
                message.orEmpty().ifBlank { context.getString(R.string.no_data_found) }, icon = R.drawable.ic_sc_flag_duo
            )
        }
    }

    /** The concerns that hold every word of the search. */
    private fun showFound(onShown: () -> Unit = {}) {
        val words = search.edtSearch.text.toString().trim().split(" ")
        val found = concerns.filter { it.matches(words) }
        if (found.isEmpty()) list.lytEmpty.showNoMatch(list.root.context.getString(R.string.no_data_found))
        else list.lytEmpty.root.isVisible = false
        adapter.submitList(found) { onShown() }
    }

    fun hideEmpty() {
        list.lytEmpty.root.isVisible = false
    }

    fun hideSearch() {
        search.close()
        searchButton.isVisible = false
    }

    fun pointOut(id: String) = list.rvConcernList.pointOut(adapter.currentList.indexOfFirst { it.id == id })
}
