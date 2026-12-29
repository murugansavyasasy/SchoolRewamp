package com.vs.schoolmessenger.Utils

import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ItemCertificateFactBinding

/** Adds a row with [name] at the start and [value] at the end; with a large font the value goes under its name. */
fun LinearLayout.addFact(name: String, value: CharSequence) {
    val row = ItemCertificateFactBinding.inflate(LayoutInflater.from(context), this, true)
    row.lytFact.stackOnLargeText()
    if (context.isLargeText) row.lblValue.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    row.lblName.text = name
    row.lblValue.text = value
}
