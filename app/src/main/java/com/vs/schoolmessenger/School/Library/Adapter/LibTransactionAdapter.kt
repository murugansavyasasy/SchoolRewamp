package com.vs.schoolmessenger.School.Library.Adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Library.LibTxnState
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionData
import com.vs.schoolmessenger.School.Library.borrowerName
import com.vs.schoolmessenger.School.Library.isRenewed
import com.vs.schoolmessenger.School.Library.isStaff
import com.vs.schoolmessenger.School.Library.state
import com.vs.schoolmessenger.databinding.ItemLibraryMonthHeaderBinding
import com.vs.schoolmessenger.databinding.ItemLibraryTransactionBinding

/** Rows of the transaction history list: month headers + transaction cards. */
sealed class LibTxnRow {
    data class Header(val title: String, val count: Int) : LibTxnRow()
    data class Item(val data: LibraryTransactionData) : LibTxnRow()
}

class LibTransactionAdapter(
    private val onClick: (LibraryTransactionData) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var rows: List<LibTxnRow> = emptyList()

    fun submit(list: List<LibTxnRow>) {
        rows = list
        notifyDataSetChanged()
    }

    class HeaderHolder(val b: ItemLibraryMonthHeaderBinding) : RecyclerView.ViewHolder(b.root)
    class ItemHolder(val b: ItemLibraryTransactionBinding) : RecyclerView.ViewHolder(b.root)

    override fun getItemViewType(position: Int) = if (rows[position] is LibTxnRow.Header) 0 else 1

    override fun getItemCount() = rows.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            HeaderHolder(ItemLibraryMonthHeaderBinding.inflate(inflater, parent, false))
        } else {
            ItemHolder(ItemLibraryTransactionBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is LibTxnRow.Header -> {
                val b = (holder as HeaderHolder).b
                b.tvMonth.text = row.title
                b.tvMonthCount.text = b.root.context.resources
                    .getQuantityString(R.plurals.lib_transactions_count, row.count, row.count)
            }

            is LibTxnRow.Item -> bindItem((holder as ItemHolder).b, row.data)
        }
    }

    private fun bindItem(b: ItemLibraryTransactionBinding, t: LibraryTransactionData) {
        val c = b.root.context
        b.tvBookTile.text = LibUtils.bookInitials(t.bookName)
        b.tvBookName.text = LibUtils.clean(t.bookName) ?: "—"
        b.tvBookRef.text = LibUtils.clean(t.bookNo) ?: "—"

        bindStatusPill(b.tvStatus, t)

        b.tvBorrower.text = t.borrowerName ?: "—"
        b.tvBorrowerMeta.text = borrowerMeta(c, t)

        b.tvIssued.text = LibUtils.displayDate(t.issuedOn)
        b.tvDue.text = LibUtils.displayDate(t.dueDate)
        b.tvDue.setTextColor(ContextCompat.getColor(c, R.color.lib_text))
        b.tvReturned.text = LibUtils.displayDate(t.returnDate)

        val renew = LibUtils.clean(t.renewDate)
        if (t.isRenewed) {
            b.tvRenewed.text = if (renew != null)
                c.getString(R.string.lib_renewed_on, LibUtils.displayDate(renew))
            else c.getString(R.string.lib_renewed)
            LibUtils.setStartIcon(b.tvRenewed, R.drawable.lib_ic_renew, R.color.lib_text_secondary)
            LibUtils.showOrGone(b.tvRenewed, true)
        } else {
            LibUtils.showOrGone(b.tvRenewed, false)
        }

        b.root.setOnClickListener { onClick(t) }
    }

    companion object {
        /** "Student · SS-348 · PrKG – A6" */
        fun borrowerMeta(c: Context, t: LibraryTransactionData): String {
            val type = LibUtils.clean(t.issuedToType)?.let {
                if (t.isStaff) c.getString(R.string.lib_staff) else c.getString(R.string.lib_student)
            }
            return LibUtils.joinDot(
                type, t.admNoEmpId, LibUtils.classSection(t.className, t.sectionName)
            )
        }

        fun bindStatusPill(tv: TextView, t: LibraryTransactionData) =
            bindStatusPill(tv, t.state, LibUtils.clean(t.status))

        fun bindStatusPill(tv: TextView, state: LibTxnState, rawStatus: String? = null) {
            val c = tv.context
            tv.setBackgroundResource(R.drawable.lib_bg_pill)
            LibUtils.padPill(tv)
            when (state) {
                LibTxnState.RETURNED -> {
                    tv.text = c.getString(R.string.lib_returned)
                    LibUtils.stylePill(tv, R.color.lib_neutral_pill, R.color.lib_neutral_text, R.drawable.lib_ic_check)
                }

                LibTxnState.LOST -> {
                    tv.text = c.getString(R.string.lib_lost)
                    LibUtils.stylePill(tv, R.color.lib_navy, android.R.color.white, R.drawable.lib_ic_close)
                }

                LibTxnState.RENEWED -> {
                    tv.text = c.getString(R.string.lib_renewed)
                    LibUtils.stylePill(tv, R.color.lib_blue_soft, R.color.lib_blue_text, R.drawable.lib_ic_renew)
                }

                LibTxnState.SCRAPPED -> {
                    tv.text = c.getString(R.string.lib_scrapped)
                    LibUtils.stylePill(tv, R.color.lib_neutral_pill, R.color.lib_neutral_text, R.drawable.lib_ic_close)
                }

                LibTxnState.OTHERS -> {
                    // show the API's own status text when there is one
                    tv.text = rawStatus ?: c.getString(R.string.lib_others)
                    LibUtils.stylePill(tv, R.color.lib_neutral_pill, R.color.lib_neutral_text)
                }
            }
        }
    }
}
