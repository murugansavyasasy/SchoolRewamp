package com.vs.schoolmessenger.School.Library

import android.content.Context
import android.content.res.ColorStateList
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.vs.schoolmessenger.Utils.matchNavBarToStatusBar
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Library.BookStudentsModel.StudentBookDetail
import com.vs.schoolmessenger.School.Library.BookStudentsModel.StudentIssuedBookData
import com.vs.schoolmessenger.School.Library.Model.BookDetail
import com.vs.schoolmessenger.School.Library.Model.IssuedBookData
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionData
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/* ------------------------------------------------------------------ */
/*  UI models shared by the Library screens                           */
/* ------------------------------------------------------------------ */

/** One book on loan (student and staff APIs mapped to the same shape). */
data class LibLoanBook(
    val name: String?,
    val bookId: String?,
    val ref: String?,
    val issuedOn: String?,
    val dueOn: String?,
    val apiDueDays: Int?,
    val category: String?,
    val language: String?,
    val shelf: String?,
    val author: String?,
    val publisher: String?,
    val edition: String?,
    val classification: String?,
    val cost: String?
) {
    /**
     * Days until the due date (negative = overdue).
     * Uses the API's due_days; only falls back to our own calculation from
     * validity_date when the API does not send it.
     */
    val daysLeft: Int
        get() = apiDueDays ?: LibUtils.daysFromToday(dueOn) ?: 0

    val isOverdue: Boolean get() = daysLeft < 0
    val isDueSoon: Boolean get() = daysLeft in 0..7
}

/** A student or staff member with the books currently issued to them. */
data class LibBorrower(
    val id: String?,
    val name: String?,
    val isStaff: Boolean,
    val code: String?,          // admission no. / employee id
    val className: String?,
    val sectionName: String?,
    val books: List<LibLoanBook>
) {
    val overdueCount: Int get() = books.count { it.isOverdue }
    val mostUrgentDays: Int get() = books.minOfOrNull { it.daysLeft } ?: Int.MAX_VALUE
}

fun StudentIssuedBookData.toBorrower() = LibBorrower(
    id = student_id,
    name = student_name,
    isStaff = false,
    code = admission_no,
    className = class_name,
    sectionName = section_name,
    books = book_details.orEmpty().map { it.toLoanBook() }
)

fun IssuedBookData.toBorrower() = LibBorrower(
    id = staff_id,
    name = staff_name,
    isStaff = true,
    code = empid,
    className = class_name,
    sectionName = section_name,
    books = book_details.orEmpty().map { it.toLoanBook() }
)

fun StudentBookDetail.toLoanBook() = LibLoanBook(
    book_name, book_id, book_ref, issued_on, validity_date, due_days, category_name,
    language_name, shelf_number, author, publisher, edition, classification, book_cost
)

fun BookDetail.toLoanBook() = LibLoanBook(
    book_name, book_id, book_ref, issued_on, validity_date, due_days, category_name,
    language_name, shelf_number, author, publisher, edition, classification, book_cost
)

/** Transaction state shown as the status pill. */
enum class LibTxnState { RETURNED, RENEWED, LOST, SCRAPPED, OTHERS }

/**
 * Only the API status is used:
 * "Returned", "Renewed", "Lost", "Scrapped" -> same state, anything else ("--", empty, unknown) -> OTHERS
 */
val LibraryTransactionData.state: LibTxnState
    get() {
        val s = LibUtils.clean(status)
        return when {
            s.equals("Returned", true) -> LibTxnState.RETURNED
            s.equals("Renewed", true) -> LibTxnState.RENEWED
            s.equals("Lost", true) -> LibTxnState.LOST
            s.equals("Scrapped", true) -> LibTxnState.SCRAPPED
            else -> LibTxnState.OTHERS
        }
    }

val LibraryTransactionData.isRenewed: Boolean
    get() = status.equals("Renewed", true) || LibUtils.clean(renewDate) != null

val LibraryTransactionData.isStaff: Boolean
    get() = issuedToType.equals("Staff", true)

val LibraryTransactionData.borrowerName: String?
    get() = LibUtils.clean(issuedTo) ?: LibUtils.clean(studentName)

/* ------------------------------------------------------------------ */
/*  Helpers                                                            */
/* ------------------------------------------------------------------ */

object LibUtils {

    /** true = opened from the parent login (child token, student data only). */
    const val EXTRA_IS_PARENT = "lib_is_parent"
    const val EXTRA_TAB_STAFF = "lib_tab_staff"

    /**
     * Token for the Library APIs:
     * parent login -> child details token, staff login -> staff details token.
     */
    fun accessToken(context: Context, isParent: Boolean): String =
        if (isParent) {
            com.vs.schoolmessenger.Utils.SharedPreference.getChildDetails(context)?.access_token ?: ""
        } else {
            com.vs.schoolmessenger.Utils.SharedPreference.getStaffDetails(context)?.access_token ?: ""
        }

    fun isParent(activity: android.app.Activity): Boolean =
        activity.intent.getBooleanExtra(EXTRA_IS_PARENT, false)
    const val EXTRA_BORROWER = "lib_borrower"
    const val EXTRA_TRANSACTION = "lib_transaction"

    private val API_FORMATS = listOf("dd-MM-yyyy", "dd/MM/yyyy", "yyyy-MM-dd")

    /** null for empty / "--" / "-" / "null" values coming from the API. */
    fun clean(value: String?): String? {
        val v = value?.trim() ?: return null
        return if (v.isEmpty() || v == "--" || v == "-" || v.equals("null", true)) null else v
    }

    fun parseDate(value: String?): Date? {
        val v = clean(value) ?: return null
        for (f in API_FORMATS) {
            try {
                val sdf = SimpleDateFormat(f, Locale.ENGLISH).apply { isLenient = false }
                return sdf.parse(v)
            } catch (_: Exception) {
            }
        }
        return null
    }

    /** "20-12-2026" -> "20 Dec 2026"; unknown -> "—" */
    fun displayDate(value: String?): String {
        val d = parseDate(value) ?: return clean(value) ?: "—"
        return SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(d)
    }

    /** "12-06-2026" -> "JUNE 2026" */
    fun monthHeader(value: String?): String {
        val d = parseDate(value) ?: return "—"
        return SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(d).uppercase(Locale.ENGLISH)
    }

    fun startOfDay(date: Date): Long = Calendar.getInstance().apply {
        time = date
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Whole days from today to [value] (negative when it is in the past). */
    fun daysFromToday(value: String?): Int? {
        val d = parseDate(value) ?: return null
        val diff = startOfDay(d) - startOfDay(Date())
        return Math.round(diff / TimeUnit.DAYS.toMillis(1).toDouble()).toInt()
    }

    /** Whole days from [from] to [to]. */
    fun daysBetween(from: String?, to: String?): Int? {
        val a = parseDate(from) ?: return null
        val b = parseDate(to) ?: return null
        return Math.round((startOfDay(b) - startOfDay(a)) / TimeUnit.DAYS.toMillis(1).toDouble()).toInt()
    }

    fun initials(name: String?): String {
        val parts = clean(name)?.split(" ")?.filter { it.isNotBlank() }.orEmpty()
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(1).uppercase(Locale.ENGLISH)
            else -> (parts[0].take(1) + parts.last().take(1)).uppercase(Locale.ENGLISH)
        }
    }

    /** Two-letter book tile text: "Story book tamil" -> "ST" */
    fun bookInitials(name: String?): String =
        clean(name)?.filter { it.isLetterOrDigit() }?.take(2)?.uppercase(Locale.ENGLISH) ?: "BK"

    /** "PrKG – A6" (skips empty parts) */
    fun classSection(className: String?, section: String?): String? {
        val parts = listOfNotNull(clean(className), clean(section))
        return if (parts.isEmpty()) null else parts.joinToString(" – ")
    }

    fun joinDot(vararg parts: String?): String =
        parts.mapNotNull { clean(it) }.joinToString(" · ")

    /* ---------- money ("₹1,000.00" strings from the API) ---------- */

    fun parseAmount(value: String?): Double {
        val v = clean(value) ?: return 0.0
        val digits = v.filter { it.isDigit() || it == '.' || it == '-' }
        return digits.toDoubleOrNull() ?: 0.0
    }

    /** Currency symbol in front of the first digit, e.g. "₹". */
    fun currencySymbol(value: String?): String {
        val v = clean(value) ?: return ""
        return v.takeWhile { !it.isDigit() && it != '-' }.trim()
    }

    fun formatAmount(symbol: String, amount: Double): String {
        val df = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.ENGLISH))
        return symbol + df.format(amount)
    }

    /* ---------- views ---------- */

    fun dp(context: Context, v: Int): Int = (v * context.resources.displayMetrics.density).toInt()

    /** Colours a rounded pill TextView (background drawable must be lib_bg_pill). */
    fun stylePill(
        tv: TextView,
        @ColorRes bg: Int,
        @ColorRes fg: Int,
        @DrawableRes icon: Int? = null
    ) {
        val c = tv.context
        tv.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(c, bg))
        tv.setTextColor(ContextCompat.getColor(c, fg))
        setStartIcon(tv, icon, fg)
    }

    fun setStartIcon(tv: TextView, @DrawableRes icon: Int?, @ColorRes tint: Int) {
        val c = tv.context
        if (icon == null) {
            tv.setCompoundDrawablesRelative(null, null, null, null)
            return
        }
        val d = ContextCompat.getDrawable(c, icon)?.mutate()
        val size = (tv.textSize * 1.05f).toInt()
        d?.setBounds(0, 0, size, size)
        d?.setTint(ContextCompat.getColor(c, tint))
        tv.setCompoundDrawablesRelative(d, null, null, null)
        tv.compoundDrawablePadding = dp(c, 5)
    }

    /** Status text for a loan: "Overdue · 133 days", "Due in 4 days", "29 days left". */
    fun bindLoanStatus(tv: TextView, book: LibLoanBook) {
        val c = tv.context
        val days = book.daysLeft
        when {
            days < 0 -> {
                tv.text = if (days == -1) c.getString(R.string.lib_overdue_one_day)
                else c.getString(R.string.lib_overdue_days, -days)
                tv.setBackgroundResource(R.drawable.lib_bg_pill)
                stylePill(tv, R.color.lib_overdue_bg, R.color.lib_overdue_text, R.drawable.lib_ic_alert)
                padPill(tv)
            }

            days <= 7 -> {
                tv.text = when (days) {
                    0 -> c.getString(R.string.lib_due_today)
                    1 -> c.getString(R.string.lib_due_tomorrow)
                    else -> c.getString(R.string.lib_due_in_days, days)
                }
                tv.background = null
                tv.setPadding(0, 0, 0, 0)
                tv.setTextColor(ContextCompat.getColor(c, R.color.lib_overdue_text))
                setStartIcon(tv, R.drawable.lib_ic_clock, R.color.lib_overdue_text)
            }

            else -> {
                tv.text = c.getString(R.string.lib_days_left, days)
                tv.background = null
                tv.setPadding(0, 0, 0, 0)
                tv.setTextColor(ContextCompat.getColor(c, R.color.lib_text_secondary))
                setStartIcon(tv, null, R.color.lib_text_secondary)
            }
        }
    }

    fun padPill(tv: TextView) {
        val h = dp(tv.context, 10)
        val v = dp(tv.context, 4)
        tv.setPadding(h, v, h, v)
    }

    /** Adds a "label ..... value" row (value "—" when empty). */
    fun addDetailRow(
        container: android.widget.LinearLayout,
        label: String,
        value: String?,
        mono: Boolean = false,
        showDivider: Boolean = true
    ) {
        val row = com.vs.schoolmessenger.databinding.ItemLibraryDetailRowBinding.inflate(
            android.view.LayoutInflater.from(container.context), container, false
        )
        val v = clean(value)
        row.tvLabel.text = label
        row.tvValue.text = v ?: "—"
        if (v == null) {
            row.tvValue.setTextColor(ContextCompat.getColor(container.context, R.color.lib_text_secondary))
            row.tvValue.typeface = ResourcesCompat.getFont(container.context, R.font.app_font_regular)
        } else if (mono) {
            row.tvValue.typeface = android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD)
        }
        (row.root.getChildAt(0)).visibility = if (showDivider) View.VISIBLE else View.GONE
        container.addView(row.root)
    }

    fun showOrGone(view: View, show: Boolean) {
        view.visibility = if (show) View.VISIBLE else View.GONE
    }

    /**
     * Edge-to-edge: the blue [header] extends under the status bar (white icons),
     * [root] gets the navigation bar padding.
     */
    fun applyInsets(activity: AppCompatActivity, root: View, header: View) {
        activity.enableEdgeToEdge()
        activity.matchNavBarToStatusBar(root, header) // bottom system bar = header colour
        WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            .isAppearanceLightStatusBars = false
        val headerTop = header.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(left = bars.left, right = bars.right, bottom = bars.bottom)
            header.updatePadding(top = headerTop + bars.top)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }
}
