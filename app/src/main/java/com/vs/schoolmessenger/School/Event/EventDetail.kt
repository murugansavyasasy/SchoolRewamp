package com.vs.schoolmessenger.School.Event

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.LayoutInflater
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.ChildHomeWorkStandard.ChildStandardResponse
import com.vs.schoolmessenger.School.Event.ChildHomeWorkStandard.TargetData
import com.vs.schoolmessenger.School.Event.ChildHomeWorkStandard.receiverNames
import com.vs.schoolmessenger.School.Event.Model.EventCategory
import com.vs.schoolmessenger.School.Event.Model.SchoolEventItem
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.EventDetailBinding
import com.vs.schoolmessenger.databinding.ItemEventFileBinding
import com.vs.schoolmessenger.databinding.ItemEventReceiverBinding
import java.time.LocalDate

/** One event. From the history of the staff (EventReport) also who received it (target details API), for a child (Event) not. */
class EventDetail : BaseActivity<EventDetailBinding>() {

    override fun getViewBinding(): EventDetailBinding = EventDetailBinding.inflate(layoutInflater)

    private var appViewModel: App? = null

    override fun setupViews() {
        super.setupViews()
        val isForChild = intent.getBooleanExtra(EXTRA_FOR_CHILD, false)
        if (isForChild) showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        else showStaffHeader()

        val event: SchoolEventItem? =
            Gson().fromJson(intent.getStringExtra(EXTRA_EVENT), SchoolEventItem::class.java)
        if (event == null) {
            finish()
            return
        }
        showEvent(event)
        showCountdown(event)
        binding.lytAttachments.isVisible = event.files.isNotEmpty()
        binding.lytFiles.doOnLayout { it.post { showFiles(event) } } // as many in a row as fit
        if (!isForChild) setupReceivers(event)
    }

    private fun showStaffHeader() {
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = SharedPreference.getStaffDetails(this)?.school_name
    }

    private fun setupReceivers(event: SchoolEventItem) {
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getchildhomeworkstandard?.observe(this, ::showReceivers)
        }
        binding.lblTryAgain.setOnClickListener { loadReceivers(event) }
        loadReceivers(event)
    }

    private fun showEvent(event: SchoolEventItem) {
        binding.lblTitle.text = event.title?.trim()
        if (isLargeText) binding.lblTitle.setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.twenty_sp))
        binding.lblDescription.text = event.description?.trim()
        binding.lblDescription.isVisible = !event.description.isNullOrBlank()

        val day = event.day
        binding.lytDate.isVisible = day != null
        binding.vwDateLine.isVisible = day != null && !isLargeText
        binding.lytWhen.stackOnLargeText()
        binding.lblMonth.text = day?.inWords(this, "MMM")
        binding.lblDay.text = day?.dayOfMonth?.toString()
        binding.lblYear.text = day?.year?.toString()
        binding.lblWhen.text = listOfNotNull(day?.inWords(this, "EEEE") ?: event.date, event.time)
            .filter(String::isNotBlank).joinToString(", ")

        val category = Gson().fromJson(intent.getStringExtra(EXTRA_CATEGORY), EventCategory::class.java)
        binding.imgCategory.showCategory(category)
        binding.lblCategory.text = event.category?.trim()
        binding.lytCategory.isVisible = !event.category.isNullOrBlank()
        binding.lblVenue.text = event.venue?.trim()
        binding.lytVenue.isVisible = !event.venue.isNullOrBlank()

        binding.lblPostedBy.isVisible = !event.sent_by.isNullOrBlank()
        binding.lblPostedBy.text = getString(R.string.posted_by) + " : " + event.sent_by
    }

    /** "10 days to go" with the days as dots; an event of today or an old one has no way to go. */
    private fun showCountdown(event: SchoolEventItem) {
        val day = event.day
        binding.lytCountdown.isVisible = day != null
        if (day == null) return
        val days = day.daysFromToday()
        binding.lblCountdown.text = when {
            days > 0 -> resources.getQuantityString(R.plurals.sc_ev_to_go, days, days)
            days == 0 -> getString(R.string.today_s_event)
            else -> day.countdown(this).toString()
        }
        binding.lytRail.isVisible = days > 0
        binding.vwRail.show(days)
        binding.lblToday.text = LocalDate.now().inWords(this, SHORT_DAY)
        binding.lblEventDay.text = day.inWords(this, SHORT_DAY)
        binding.lblEventTime.text = event.time
    }

    private fun showFiles(event: SchoolEventItem) {
        val files = event.files
        if (files.isEmpty()) return
        val room = binding.lytFiles.width
        val columns = (room / resources.getDimensionPixelSize(R.dimen.hundred_eight)).coerceIn(1, maxOf(2, files.size))
        binding.lytFiles.removeAllViews()
        files.forEach { file ->
            val view = ItemEventFileBinding.inflate(LayoutInflater.from(this), binding.lytFiles, true)
            view.root.updateLayoutParams { width = room / columns }
            showFile(view, file)
            view.root.setOnClickListener {
                Constant.isVideoPostedDate = listOfNotNull(event.date, event.time).joinToString(" ")
                NoticeBoardUi.openFile(this, files, file)
            }
        }
    }

    private fun showFile(view: ItemEventFileBinding, file: FileItem) {
        val look = file.type.eventLook
        view.lblFile.setText(look.label)
        view.imgFileIcon.setImageResource(look.icon)
        view.imgFileIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, look.tint))
        val isPhoto = file.type == FileType.IMAGE
        view.imgPhoto.isVisible = isPhoto
        // The photo covers the sheet once it is loaded
        if (isPhoto) Glide.with(this).load(file.path).into(view.imgPhoto)
    }

    /** The access token and event id are those the old preview page sent. */
    private fun loadReceivers(event: SchoolEventItem) {
        val user = SharedPreference.getUserDetails(this)
        val staff = if (user?.staff_role == Constant.isStaffRole) SharedPreference.getStaffDetails(this)
        else user?.staff_details?.firstOrNull()
        val id = event.id?.toIntOrNull() ?: return
        binding.lytSentTo.isVisible = false
        Constant.showLoading(this)
        appViewModel?.getchildhomeworkstandard(staff?.access_token.orEmpty(), id, this)
    }

    private fun showReceivers(answer: ChildStandardResponse?) {
        Constant.hideLoading(this)
        // Gson leaves a list that the API did not send as null
        val targets = (answer?.data as List<TargetData>?).orEmpty()
        val names = targets.receiverNames()
        // The API writes the whole heading, "Message sent to STANDARD"
        val heading = targets.firstOrNull()?.let { it.type as String? }?.trim()
        binding.lytSentTo.isVisible = true
        binding.lblSentTo.text =
            if (names.isEmpty()) answer?.message ?: getString(R.string.something_went_wrong_please_try_again_later)
            else heading?.ifEmpty { null } ?: getString(R.string.sc_tp_sent_to)
        binding.lblTryAgain.isVisible = answer == null
        binding.lytReceivers.removeAllViews()
        names.forEach {
            ItemEventReceiverBinding.inflate(LayoutInflater.from(this), binding.lytReceivers, true).root.text = it
        }
    }

    companion object {
        private const val EXTRA_EVENT = "event"
        private const val EXTRA_CATEGORY = "category"
        private const val EXTRA_FOR_CHILD = "for_child"
        private const val SHORT_DAY = "EEE dd MMM"

        /** [category] has the picture for the event, which itself only has the name. */
        fun open(context: Context, event: SchoolEventItem, category: EventCategory?, isForChild: Boolean = false) =
            context.startActivity(
                Intent(context, EventDetail::class.java)
                    .putExtra(EXTRA_EVENT, Gson().toJson(event))
                    .putExtra(EXTRA_CATEGORY, Gson().toJson(category))
                    .putExtra(EXTRA_FOR_CHILD, isForChild)
            )
    }
}
