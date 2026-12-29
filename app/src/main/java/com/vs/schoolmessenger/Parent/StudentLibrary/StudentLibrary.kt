package com.vs.schoolmessenger.Parent.StudentLibrary

import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.School.Library.LibraryDashboard
import com.vs.schoolmessenger.databinding.LibraryViewBinding

/**
 * Library home for the PARENT login: child details token and the issued-book-list-students API.
 * Same page and logic as the staff LibraryActivity.
 */
class StudentLibrary : BaseActivity<LibraryViewBinding>() {

    private lateinit var dashboard: LibraryDashboard

    override fun getViewBinding(): LibraryViewBinding = LibraryViewBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        dashboard = LibraryDashboard(this, binding, isParent = true)
        dashboard.setup()
    }

    override fun onResume() {
        super.onResume()
        dashboard.load()
    }
}
