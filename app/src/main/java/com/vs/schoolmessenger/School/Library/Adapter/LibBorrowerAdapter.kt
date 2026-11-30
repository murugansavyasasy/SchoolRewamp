package com.vs.schoolmessenger.School.Library.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Library.LibBorrower
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.databinding.ItemLibraryBorrowerBinding
import com.vs.schoolmessenger.databinding.ItemLibraryBorrowerBookBinding

/** Borrower card (student / staff) with the books shown under it. */
class LibBorrowerAdapter(
    private val onClick: (LibBorrower) -> Unit
) : RecyclerView.Adapter<LibBorrowerAdapter.Holder>() {

    private var items: List<LibBorrower> = emptyList()

    fun submit(list: List<LibBorrower>) {
        items = list
        notifyDataSetChanged()
    }

    class Holder(val b: ItemLibraryBorrowerBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemLibraryBorrowerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        val b = holder.b
        val c = b.root.context

        b.tvAvatar.text = LibUtils.initials(item.name)
        b.tvName.text = LibUtils.clean(item.name) ?: "—"
        b.tvMeta.text = if (item.isStaff) {
            c.getString(R.string.lib_emp_id, LibUtils.clean(item.code) ?: "—")
        } else {
            LibUtils.joinDot(item.code, LibUtils.classSection(item.className, item.sectionName))
        }
        b.tvBookCount.text =
            c.resources.getQuantityString(R.plurals.lib_books_count, item.books.size, item.books.size)

        b.lytBorrowerHeader.setOnClickListener { onClick(item) }

        // books (most urgent first)
        b.lytBooks.removeAllViews()
        val inflater = LayoutInflater.from(c)
        item.books.sortedBy { it.daysLeft }.forEach { book ->
            val row = ItemLibraryBorrowerBookBinding.inflate(inflater, b.lytBooks, false)
            row.tvBookTile.text = LibUtils.bookInitials(book.name)
            row.tvBookName.text = LibUtils.clean(book.name) ?: "—"
            row.tvBookRef.text = LibUtils.clean(book.ref) ?: "—"
            row.tvDue.text = c.getString(R.string.lib_due_on, LibUtils.displayDate(book.dueOn))
            LibUtils.bindLoanStatus(row.tvLoanStatus, book)
            row.root.setOnClickListener { onClick(item) }
            b.lytBooks.addView(row.root)
        }
    }
}
