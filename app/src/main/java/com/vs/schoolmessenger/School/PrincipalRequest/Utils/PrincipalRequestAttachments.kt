package com.vs.schoolmessenger.School.PrincipalRequest.Utils

import android.content.Context
import android.content.Intent
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.Parent.EventsHolidays.EventActivty.Adapter.EventFilePathAdapter
import com.vs.schoolmessenger.Parent.EventsHolidays.EventActivty.RewampModelEvent.FilePath
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PrincipalRequest.Model.Details.RequestFile
import com.vs.schoolmessenger.Utils.Constant

// Same attachment UI / preview as the raise concern list (SchoolRaiseConcernAdapter.bindAttachments)
object PrincipalRequestAttachments {

    private const val VISIBLE = 3   // EventFilePathAdapter shows 3 thumbnails, the rest is "+N"

    fun bind(context: Context, files: List<RequestFile>, strip: View, recyclerView: RecyclerView, more: TextView) {
        val valid = files.filter { !it.url.isNullOrBlank() }
        if (valid.isEmpty()) {
            strip.visibility = View.GONE
            return
        }
        strip.visibility = View.VISIBLE

        recyclerView.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        recyclerView.adapter = EventFilePathAdapter(
            valid.map { FilePath(url = it.url.orEmpty(), type = it.type.orEmpty()) },
            context,
            false
        )
        if (valid.size > VISIBLE) {
            more.visibility = View.VISIBLE
            more.text = "+${valid.size - VISIBLE}"
        } else {
            more.visibility = View.GONE
        }

        // Tap anywhere on the strip -> file viewer. Taps only (not scrolls), one listener per list.
        val open = View.OnClickListener { openFiles(context, valid) }
        strip.setOnClickListener(open)
        more.setOnClickListener(open)
        (recyclerView.getTag(R.id.rcyAttachments) as? RecyclerView.OnItemTouchListener)?.let {
            recyclerView.removeOnItemTouchListener(it)
        }
        val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean = true
        })
        val listener = object : RecyclerView.SimpleOnItemTouchListener() {
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                if (detector.onTouchEvent(e)) openFiles(context, valid)
                return false
            }
        }
        recyclerView.addOnItemTouchListener(listener)
        recyclerView.setTag(R.id.rcyAttachments, listener)
    }

    fun openFiles(context: Context, files: List<RequestFile>) {
        Constant.commonFileList.clear()
        Constant.commonFileList = files.map {
            CommonFileData(type = it.type.orEmpty(), path = it.url.orEmpty())
        }.toMutableList()
        Constant.selectedFileIndex = 0
        context.startActivity(Intent(context, FilesViewActivity::class.java))
    }
}
