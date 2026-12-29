package com.vs.schoolmessenger.School.Library

import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.Constant

/**
 * The books that are out: those of the students for a parent, those of the staff for the staff login.
 * [onLoaded] gets who has them (null when the server gave no answer) and the message of the API.
 */
class IssuedBooksSource(
    private val activity: AppCompatActivity,
    private val isParent: Boolean,
    private val onLoaded: (borrowers: List<LibBorrower>?, message: String?) -> Unit
) {
    private val appViewModel = ViewModelProvider(activity)[App::class.java].also { it.init() }
    private val accessToken = LibUtils.accessToken(activity, isParent)

    init {
        if (isParent) {
            appViewModel.getissuedbookstudents?.observe(activity) { answer ->
                show(answer?.status, answer?.data.orEmpty().map { it.toBorrower() }, answer?.message)
            }
        } else {
            appViewModel.getissuedbookstaff?.observe(activity) { answer ->
                show(answer?.status, answer?.data.orEmpty().map { it.toBorrower() }, answer?.message)
            }
        }
    }

    fun load() {
        Constant.showLoading(activity)
        if (isParent) appViewModel.getissuedbookstudents(accessToken, activity)
        else appViewModel.getissuedbookstaff(accessToken, activity)
    }

    /** Without an answer there is no [status]. */
    private fun show(status: Boolean?, borrowers: List<LibBorrower>, message: String?) {
        Constant.hideLoading(activity)
        when (status) {
            null -> onLoaded(null, null)
            true -> onLoaded(borrowers, message)
            false -> onLoaded(emptyList(), message)
        }
    }
}
