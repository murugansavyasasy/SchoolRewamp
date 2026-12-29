package com.vs.schoolmessenger.School.Library

import android.app.Activity
import android.content.Context
import androidx.annotation.StringRes
import com.vs.schoolmessenger.Parent.FeeDetails.FeeState
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Library.BookStudentsModel.StudentBookDetail
import com.vs.schoolmessenger.School.Library.BookStudentsModel.StudentIssuedBookData
import com.vs.schoolmessenger.School.Library.FineAmountReportModel.LibraryFineAmountData
import com.vs.schoolmessenger.School.Library.Model.BookDetail
import com.vs.schoolmessenger.School.Library.Model.IssuedBookData
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewMoneySum
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.toLocalDate
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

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
    /** Days until the due date, negative when overdue. From validity_date when the API sends no due_days; null without both. */
    val daysLeft: Int?
        get() = apiDueDays ?: LibUtils.parseDate(dueOn)?.let { ChronoUnit.DAYS.between(LocalDate.now(), it).toInt() }

    /** Red when overdue, amber in the last days, else green. */
    val state: FeeState?
        get() = daysLeft?.let {
            when {
                it < 0 -> FeeState.BAD
                it <= DUE_SOON_DAYS -> FeeState.WAITING
                else -> FeeState.GOOD
            }
        }

    companion object {
        const val DUE_SOON_DAYS = 7
    }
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
    val mostUrgentDays: Int get() = books.mapNotNull { it.daysLeft }.minOrNull() ?: Int.MAX_VALUE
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

private fun StudentBookDetail.toLoanBook() = LibLoanBook(
    book_name, book_id, book_ref, issued_on, validity_date, due_days, category_name,
    language_name, shelf_number, author, publisher, edition, classification, book_cost
)

private fun BookDetail.toLoanBook() = LibLoanBook(
    book_name, book_id, book_ref, issued_on, validity_date, due_days, category_name,
    language_name, shelf_number, author, publisher, edition, classification, book_cost
)

/** What became of a book, from the [status] of the API. Another or no status is [OTHERS]. */
enum class LibTxnState(private val status: String?, @StringRes val label: Int, val look: FeeState) {
    RETURNED("Returned", R.string.lib_returned, FeeState.GOOD),
    RENEWED("Renewed", R.string.lib_renewed, FeeState.WAITING),
    LOST("Lost", R.string.lib_lost, FeeState.BAD),
    SCRAPPED("Scrapped", R.string.lib_scrapped, FeeState.BAD),
    OTHERS(null, R.string.lib_others, FeeState.WAITING);

    companion object {
        fun of(status: String?) =
            values().find { it.status != null && it.status.equals(status?.trim(), ignoreCase = true) } ?: OTHERS
    }
}

val LibraryTransactionData.state: LibTxnState get() = LibTxnState.of(status)

val LibraryTransactionData.isRenewed: Boolean
    get() = state == LibTxnState.RENEWED || LibUtils.clean(renewDate) != null

val LibraryTransactionData.borrowerName: String?
    get() = LibUtils.clean(issuedTo) ?: LibUtils.clean(studentName)

/** The API sends "0" (or "--") for the id that does not apply. */
val LibraryFineAmountData.isStaff: Boolean
    get() = LibUtils.id(staffId) != null && LibUtils.id(studentId) == null

val LibraryFineAmountData.payerName: String?
    get() = LibUtils.clean(if (isStaff) staffName else studentName) ?: LibUtils.clean(if (isStaff) studentName else staffName)

/** Adds up the amounts of [payments], written like the API writes them. All sums are null when one cannot be read. */
class LibFineSums(payments: List<LibraryFineAmountData>) {

    private val texts = payments.flatMap { listOfNotNull(LibUtils.clean(it.fineAmount), LibUtils.clean(it.discountAmount)) }
    private val money = OneViewMoneySum.money(texts)
    private val numbers = money?.let { texts.zip(it.values).toMap() }.orEmpty()

    fun fines(payments: List<LibraryFineAmountData>): String? = write(total(payments) { it.fineAmount })

    fun discounts(payments: List<LibraryFineAmountData>): String? = write(total(payments) { it.discountAmount })

    fun paid(payments: List<LibraryFineAmountData>): String? =
        write(total(payments) { it.fineAmount } - total(payments) { it.discountAmount })

    private fun total(payments: List<LibraryFineAmountData>, amount: (LibraryFineAmountData) -> String?) =
        payments.fold(BigDecimal.ZERO) { sum, payment -> sum + (numbers[LibUtils.clean(amount(payment))] ?: BigDecimal.ZERO) }

    /** Without any payment there is no currency to follow either: "0.00". */
    private fun write(sum: BigDecimal): String? =
        if (texts.isEmpty()) sum.setScale(PLAIN_DECIMALS).toPlainString() else money?.format(sum)

    private companion object {
        const val PLAIN_DECIMALS = 2
    }
}

object LibUtils {

    /** true = opened from the parent login (child token, student data only). */
    const val EXTRA_IS_PARENT = "lib_is_parent"
    const val EXTRA_BORROWER = "lib_borrower"
    const val EXTRA_TRANSACTION = "lib_transaction"

    private val API_FORMATS = listOf("d-M-yyyy", "d/M/yyyy", "yyyy-M-d")

    /** Parent login: the token of the child. Staff login: the token of the staff member. */
    fun accessToken(context: Context, isParent: Boolean): String =
        (if (isParent) SharedPreference.getChildDetails(context)?.access_token
        else SharedPreference.getStaffDetails(context)?.access_token).orEmpty()

    fun isParent(activity: Activity): Boolean = activity.intent.getBooleanExtra(EXTRA_IS_PARENT, false)

    /** null for empty / "--" / "-" / "null" values coming from the API. */
    fun clean(value: String?): String? =
        value?.trim()?.takeUnless { it.isEmpty() || it == "--" || it == "-" || it.equals("null", true) }

    /** An id that is not "0". */
    fun id(value: String?): String? = clean(value)?.takeIf { it != "0" }

    /** The day in this text of the API; a time after it does not matter. */
    fun parseDate(value: String?): LocalDate? {
        val day = clean(value)?.substringBefore(' ')?.substringBefore('T')
        return API_FORMATS.firstNotNullOfOrNull { day.toLocalDate(it) }
    }

    fun initials(name: String?): String {
        val parts = clean(name)?.split(" ")?.filter { it.isNotBlank() }.orEmpty()
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(1).uppercase(Locale.ENGLISH)
            else -> (parts[0].take(1) + parts.last().take(1)).uppercase(Locale.ENGLISH)
        }
    }

    /** "PrKG – A6" (skips empty parts) */
    fun classSection(className: String?, section: String?): String? =
        listOfNotNull(clean(className), clean(section)).joinToString(" – ").ifEmpty { null }

    /** Currency symbol in front of the first digit, e.g. "₹". */
    fun currencySymbol(value: String?): String {
        val v = clean(value) ?: return ""
        return v.takeWhile { !it.isDigit() && it != '-' }.trim()
    }
}
