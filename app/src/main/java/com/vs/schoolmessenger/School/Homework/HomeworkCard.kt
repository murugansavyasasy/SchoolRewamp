package com.vs.schoolmessenger.School.Homework

import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.InteractionWithStudent.showText
import com.vs.schoolmessenger.databinding.ItemHomeworkHistoryBinding

/** The page of one homework, the same for the staff and the parent. A text the API does not send is null. */
fun ItemHomeworkHistoryBinding.showHomework(
    subject: String?, title: String?, description: String?, sentBy: String?, createdOn: String?, files: Int
) {
    lblSubject.showText(subject)
    lblTitle.showText(title)
    lblDescription.showText(description)
    lblSentBy.showText(sentBy)
    lblCreatedOn.showText(createdOn)
    viewLine.isVisible = lblSentBy.isVisible || lblCreatedOn.isVisible
    lblAttachments.isVisible = files > 0
    lblAttachments.text = root.resources.getQuantityString(R.plurals.sc_hw_n_attachments, files, files)
}
