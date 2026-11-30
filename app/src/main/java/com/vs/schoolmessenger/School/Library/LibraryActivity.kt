package com.vs.schoolmessenger.School.Library

import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.databinding.LibraryViewBinding

/**
 * Library home for the STAFF login (staff details token, staff issued books).
 * The parent login uses StudentLibrary; both share [LibraryDashboard].
 */
class LibraryActivity : BaseActivity<LibraryViewBinding>() {

    private lateinit var dashboard: LibraryDashboard

    override fun getViewBinding(): LibraryViewBinding {
        return LibraryViewBinding.inflate(layoutInflater)
    }

    override fun setupViews() {
        super.setupViews()
        dashboard = LibraryDashboard(this, binding, isParent = false)
        dashboard.setup()
    }

    override fun onResume() {
        super.onResume()
        dashboard.load()
    }
}
