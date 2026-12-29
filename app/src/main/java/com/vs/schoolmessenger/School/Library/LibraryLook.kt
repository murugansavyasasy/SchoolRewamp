package com.vs.schoolmessenger.School.Library

import android.content.Context
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DimenRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import androidx.core.view.updatePadding
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.FeeDetails.FeeState
import com.vs.schoolmessenger.Parent.FeeDetails.showTag
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionData
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.addFact
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ItemLibraryBorrowerBookBinding
import com.vs.schoolmessenger.databinding.SchoolSideToolBarBinding

/** The header of a library page: under [title] the child for a parent, and the school for the staff. */
fun BaseActivity<*>.showLibraryHeader(
    toolbar: SchoolSideToolBarBinding, statusBar: View, @StringRes title: Int, isParent: Boolean
) {
    showParentHeader(toolbar, statusBar, getString(title))
    if (!isParent) toolbar.lblSchoolName.showOrHide(SharedPreference.getStaffDetails(this)?.school_name)
}

/** The button at the end of the header, which stays as high as without it. */
fun SchoolSideToolBarBinding.showLibraryButton(@DrawableRes icon: Int, @StringRes description: Int, onClick: () -> Unit) {
    val space = root.resources.getDimensionPixelSize(R.dimen.four)
    rytHeader.updatePadding(top = space, bottom = space)
    imgSearchToolBar.isVisible = true
    imgSearchToolBar.setImageResource(icon)
    imgSearchToolBar.setPadding(imgSearchToolBar.resources.getDimensionPixelSize(R.dimen.twele))
    imgSearchToolBar.contentDescription = imgSearchToolBar.context.getString(description)
    imgSearchToolBar.setOnClickListener { onClick() }
}

/** The button has the colour of the school as long as its filter is in use. */
fun SchoolSideToolBarBinding.showLibraryFilterInUse(isInUse: Boolean) {
    imgSearchToolBar.imageTintList = ColorStateList.valueOf(
        ContextCompat.getColor(root.context, if (isInUse) R.color.sc_primary_strong else R.color.sc_ink)
    )
}

/** "20-12-2026" of the API as "20 Dec 2026". A text that is no date stays as it is. */
fun Context.libraryDay(text: String?): String? =
    LibUtils.parseDate(text)?.format("d MMM yyyy", ScPickerSheet.localeOf(this)) ?: LibUtils.clean(text)

/** The [texts] with a line between them. What the API did not send ("--") is left out. */
fun Context.joinSent(vararg texts: String?): CharSequence = joinWithLine(texts.map { LibUtils.clean(it) })

fun LinearLayout.addFactIfSent(@StringRes name: Int, value: String?) {
    LibUtils.clean(value)?.let { addFact(context.getString(name), it) }
}

/** [name] with [count] in the colour of the school. */
fun Context.nameAndCount(@StringRes name: Int, count: Int): CharSequence = buildSpannedString {
    append(getString(name)).append(" ")
    color(ContextCompat.getColor(this@nameAndCount, R.color.sc_primary_strong)) { append(count.toString()) }
}

fun ItemLibraryBorrowerBookBinding.showBook(book: LibLoanBook) {
    val context = root.context
    val state = book.state
    tvBookName.text = LibUtils.clean(book.name)
    tvBookRef.showOrHide(leftToRight(LibUtils.clean(book.ref)))
    tvDue.showOrHide(context.libraryDay(book.dueOn)?.let { context.getString(R.string.lib_due_on, it) })
    vSpine.backgroundTintList = ContextCompat.getColorStateList(context, state?.text ?: R.color.sc_radio_ring)
    tagTimeLeft.root.showTag(book.daysLeft?.let(context::timeLeft), state ?: FeeState.GOOD)
}

private fun Context.timeLeft(days: Int): String = when {
    days == -1 -> getString(R.string.lib_overdue_one_day)
    days < 0 -> getString(R.string.lib_overdue_days, -days)
    days == 0 -> getString(R.string.lib_due_today)
    days == 1 -> getString(R.string.lib_due_tomorrow)
    days <= LibLoanBook.DUE_SOON_DAYS -> getString(R.string.lib_due_in_days, days)
    else -> getString(R.string.lib_days_left, days)
}

/** What became of the book; the own word of the API when it is none of the known ones. */
fun TextView.showTransactionState(transaction: LibraryTransactionData) {
    val state = transaction.state
    val ownWord = LibUtils.clean(transaction.status).takeIf { state == LibTxnState.OTHERS }
    showTag(ownWord ?: context.getString(state.label), state.look)
}

/** "Student | SS-348 | PrKG – A6" */
fun Context.borrowerFacts(isStaff: Boolean?, code: String?, className: String?, section: String?): CharSequence {
    val kind = isStaff?.let { getString(if (it) R.string.lib_staff else R.string.lib_student) }
    return joinSent(kind, leftToRight(LibUtils.clean(code)), LibUtils.classSection(className, section))
}

fun Context.borrowerFacts(transaction: LibraryTransactionData): CharSequence = borrowerFacts(
    LibUtils.clean(transaction.issuedToType)?.equals("Staff", ignoreCase = true),
    transaction.admNoEmpId, transaction.className, transaction.sectionName
)

/** A big number grows with the font too: with a large font it starts smaller, so a long one still fits the screen. */
fun TextView.shrinkOnLargeText(@DimenRes size: Int) {
    if (context.isLargeText) setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(size))
}
