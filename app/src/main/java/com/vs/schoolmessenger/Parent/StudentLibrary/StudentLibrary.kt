package com.vs.schoolmessenger.Parent.StudentLibrary

import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.School.Library.LibraryDashboard
import com.vs.schoolmessenger.databinding.StudentLibraryBinding

/**
 * Library home for the PARENT login: child details token, only the "Students" card
 * and the issued-book-list-students API. Same design/logic as the staff LibraryActivity.
 */
class StudentLibrary : BaseActivity<StudentLibraryBinding>() {

    private lateinit var dashboard: LibraryDashboard

    override fun getViewBinding(): StudentLibraryBinding {
        return StudentLibraryBinding.inflate(layoutInflater)
    }

    override fun setupViews() {
        super.setupViews()
        dashboard = LibraryDashboard(this, binding.library, isParent = true)
        dashboard.setup()
    }

    override fun onResume() {
        super.onResume()
        dashboard.load()
    }
}
