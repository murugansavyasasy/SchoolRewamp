package com.vs.schoolmessenger.School.QuizExam

import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DimenRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import androidx.core.view.updateLayoutParams
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.Parent.Attachment.Model.AttachmentFile
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.LayoutQuizEmptyBinding

/** An empty answer sheet with [message]. [onTryAgain] is for when the server gave no answer. */
fun LayoutQuizEmptyBinding.show(message: String, help: String? = null, onTryAgain: (() -> Unit)? = null) {
    showPicture(R.drawable.art_qz_answer_sheet, circle = 0, size = ViewGroup.LayoutParams.WRAP_CONTENT, padding = 0)
    lblEmpty.text = message
    lblEmptyHelp.text = help
    lblEmptyHelp.isVisible = !help.isNullOrBlank()
    btnTryAgain.isVisible = onTryAgain != null
    btnTryAgain.setOnClickListener { onTryAgain?.invoke() }
    root.isVisible = true
}

/** The search found nothing. */
fun LayoutQuizEmptyBinding.showNoMatch(message: String) {
    show(message)
    val resources = root.resources
    showPicture(
        R.drawable.ic_sc_magnifying_glass_duo, R.drawable.sc_msg_round_soft,
        resources.getDimensionPixelSize(R.dimen.sixty), resources.getDimensionPixelSize(R.dimen.sixteen)
    )
}

/** Nothing here or nothing found, with [icon] on a soft tile. */
fun LayoutQuizEmptyBinding.showSign(
    message: String, help: String? = null, @DrawableRes icon: Int = R.drawable.ic_sc_magnifying_glass_duo,
    onTryAgain: (() -> Unit)? = null
) {
    show(message, help, onTryAgain)
    val resources = root.resources
    showPicture(
        icon, R.drawable.sc_nb_soft_r20,
        resources.getDimensionPixelSize(R.dimen.sixty_four), resources.getDimensionPixelSize(R.dimen.sixteen)
    )
}

private fun LayoutQuizEmptyBinding.showPicture(
    @DrawableRes picture: Int, @DrawableRes circle: Int, size: Int, padding: Int
) {
    imgEmpty.setImageResource(picture)
    imgEmpty.setBackgroundResource(circle)
    imgEmpty.setPadding(padding)
    imgEmpty.updateLayoutParams {
        width = size
        height = size
    }
}

/** Bold with a brand icon when it is the chosen tab. */
fun TextView.showAsTab(@DrawableRes icon: Int) {
    setTextColor(ContextCompat.getColor(context, if (isSelected) R.color.sc_ink else R.color.sc_ink_muted))
    typeface = ResourcesCompat.getFont(context, if (isSelected) R.font.app_font_bold else R.font.app_font_semibold)
    showStartIcon(icon, if (isSelected) R.color.sc_primary_strong else R.color.sc_ink_muted, R.dimen.eighteen)
}

/** A drawable in a text always has its own size; this one gets [size]. */
fun TextView.showStartIcon(
    @DrawableRes icon: Int, @ColorRes color: Int = R.color.sc_primary_strong, @DimenRes size: Int = R.dimen.seventeen
) {
    val pixels = resources.getDimensionPixelSize(size)
    val drawable = ContextCompat.getDrawable(context, icon)?.mutate() ?: return
    drawable.setTint(ContextCompat.getColor(context, color))
    drawable.setBounds(0, 0, pixels, pixels)
    setCompoundDrawablesRelative(drawable, null, null, null)
}

/** The files of a question. */
fun List<AttachmentFile>?.toFileItems(): List<FileItem> =
    orEmpty().map { FileItem(it.url, NoticeBoardUi.fileType(it.type)) }

/** The picture of an answer; a tap opens it. */
fun ImageView.showPicture(url: String?) {
    isVisible = !url.isNullOrBlank()
    if (url.isNullOrBlank()) return
    Glide.with(this).load(url).placeholder(R.drawable.sc_nb_soft_r12).error(R.drawable.sc_nb_soft_r12).into(this)
    val picture = FileItem(url, FileType.IMAGE)
    setOnClickListener { NoticeBoardUi.openFile(context, listOf(picture), picture) }
}
