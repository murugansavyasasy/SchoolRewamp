package com.vs.schoolmessenger.School.Library.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.LibBorrower
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.School.Library.borrowerFacts
import com.vs.schoolmessenger.School.Library.showBook
import com.vs.schoolmessenger.databinding.ItemLibraryBorrowerBinding
import com.vs.schoolmessenger.databinding.ItemLibraryBorrowerBookBinding

/** Each student or staff member with their books under them, the most urgent first. */
class LibBorrowerAdapter(private val onOpen: (LibBorrower) -> Unit) : RecyclerView.Adapter<LibBorrowerAdapter.Holder>() {

    class Holder(val binding: ItemLibraryBorrowerBinding) : RecyclerView.ViewHolder(binding.root)

    private var borrowers: List<LibBorrower> = emptyList()

    fun show(borrowers: List<LibBorrower>) {
        this.borrowers = borrowers
        notifyDataSetChanged()
    }

    override fun getItemCount() = borrowers.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemLibraryBorrowerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.lytWho.stackOnLargeText()
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = with(holder.binding) {
        val borrower = borrowers[position]
        val context = root.context
        val number = LibUtils.clean(borrower.code)
            ?.let { if (borrower.isStaff) context.getString(R.string.lib_emp_id, it) else it }
        root.setOnClickListener { onOpen(borrower) }
        tvName.text = LibUtils.clean(borrower.name)
        tvMeta.showOrHide(context.borrowerFacts(isStaff = null, number, borrower.className, borrower.sectionName))
        tvBookCount.text =
            context.resources.getQuantityString(R.plurals.lib_books_count, borrower.books.size, borrower.books.size)
        lytBooks.removeAllViews()
        borrower.books.sortedBy { it.daysLeft ?: Int.MAX_VALUE }.forEach { book ->
            val row = ItemLibraryBorrowerBookBinding.inflate(LayoutInflater.from(context), lytBooks, true)
            row.lytBook.stackOnLargeText()
            row.showBook(book)
        }
    }
}
