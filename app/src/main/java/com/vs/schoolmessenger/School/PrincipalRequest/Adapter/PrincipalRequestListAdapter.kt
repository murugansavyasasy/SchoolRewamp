package com.vs.schoolmessenger.School.PrincipalRequest.Adapter

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PrincipalRequest.Listener.PrincipalRequestClickListener
import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestItem
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestDisplay
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestFormat
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestStyle
import com.vs.schoolmessenger.databinding.ItemPrincipalRequestBinding
import com.vs.schoolmessenger.databinding.ItemPrincipalRequestMonthHeaderBinding

// Request list: month headers (All months only) + request cards
class PrincipalRequestListAdapter(
    private val context: Context,
    private val listener: PrincipalRequestClickListener
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    sealed class Row {
        // "December 2026" as sent by the API -> name "December", year "2026"
        data class MonthHeader(val month: String, val count: Int) : Row()
        data class Request(val item: PrincipalRequestItem) : Row()
    }

    private var rows: List<Row> = emptyList()

    fun submit(newRows: List<Row>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        if (rows[position] is Row.MonthHeader) TYPE_HEADER else TYPE_REQUEST

    override fun getItemCount(): Int = rows.size

    inner class HeaderHolder(val binding: ItemPrincipalRequestMonthHeaderBinding) :
        RecyclerView.ViewHolder(binding.root)

    inner class RequestHolder(val binding: ItemPrincipalRequestBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(ItemPrincipalRequestMonthHeaderBinding.inflate(inflater, parent, false))
        } else {
            RequestHolder(ItemPrincipalRequestBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.MonthHeader -> (holder as HeaderHolder).binding.apply {
                val month = row.month.trim()
                val split = month.lastIndexOf(' ')
                lblMonthName.text = if (split > 0) month.substring(0, split) else month
                lblMonthYear.text = if (split > 0) month.substring(split + 1) else ""
                lblMonthCount.text = PrincipalRequestFormat.requests(context, row.count)
            }

            is Row.Request -> bindRequest((holder as RequestHolder).binding, row.item)
        }
    }

    private fun bindRequest(b: ItemPrincipalRequestBinding, item: PrincipalRequestItem) {
        val info = PrincipalRequestDisplay.card(context, item)
        val type = info.type

        b.lytTypeIcon.background = PrincipalRequestStyle.rounded(context, type.tint, 12f)
        b.imgTypeIcon.setImageResource(type.icon)
        PrincipalRequestStyle.tint(b.imgTypeIcon, type.ink)

        b.lblTypeLabel.text = info.typeLabel
        PrincipalRequestStyle.textColor(b.lblTypeLabel, type.ink)
        b.lblDate.text = info.onShort
        b.lblName.text = info.by
        b.lblMeta.text = info.meta
        b.lblMeta.visibility = if (info.meta.isBlank()) View.GONE else View.VISIBLE
        PrincipalRequestStyle.bindStatusPill(b.lblStatus, b.viewStatusDot, item.status_key, info.pill, 12f)

        // Info box: leave = date range + days/type, concern = concern type + attachments
        b.imgPrimary.setImageResource(if (info.isLeave) R.drawable.ic_pr_calendar else R.drawable.ic_pr_tag)
        b.lblPrimary.text = info.primary
        b.imgSecondary.visibility = if (info.isLeave) View.GONE else View.VISIBLE
        b.lblSecondary.text = info.secondary
        b.lytSecondary.visibility = if (info.secondary.isBlank()) View.GONE else View.VISIBLE
        b.lytInfoBox.visibility =
            if (info.primary.isBlank() && info.secondary.isBlank()) View.GONE else View.VISIBLE

        b.lblText.text = info.text
        b.lblText.visibility = if (info.text.isBlank()) View.GONE else View.VISIBLE

        if (info.note.isBlank()) {
            b.lytNote.visibility = View.GONE
        } else {
            b.lytNote.visibility = View.VISIBLE
            b.lblNote.text = info.note
            PrincipalRequestStyle.textColor(b.lblNote, info.noteColor)
            b.imgNote.setImageResource(info.noteIcon)
            PrincipalRequestStyle.tint(b.imgNote, info.noteColor)
        }

        b.lytCardBody.setOnClickListener { listener.onRequestClick(item) }

        // Buttons from the API "actions" array
        b.lytActions.removeAllViews()
        if (info.actions.isEmpty()) {
            b.lytActions.visibility = View.GONE
        } else {
            b.lytActions.visibility = View.VISIBLE
            info.actions.forEachIndexed { index, action ->
                val button = actionButton(context, action, heightDp = 44f, textSp = 14f)
                val params = LinearLayout.LayoutParams(0, button.layoutParams.height, 1f)
                if (index > 0) params.marginStart = PrincipalRequestStyle.dp(context, 8f)
                b.lytActions.addView(button, params)
                button.setOnClickListener { listener.onRequestAction(item, action) }
            }
        }
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_REQUEST = 1

        // Action button of the design (also used by the detail screen's bottom bar)
        fun actionButton(context: Context, action: String, heightDp: Float, textSp: Float): TextView {
            val style = PrincipalRequestStyle.action(action)!!
            return TextView(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, PrincipalRequestStyle.dp(context, heightDp), 1f)
                gravity = Gravity.CENTER
                text = context.getString(style.label)
                textSize = textSp
                typeface = ResourcesCompat.getFont(context, R.font.inter_medium)
                setTextColor(ContextCompat.getColor(context, style.text))
                background = PrincipalRequestStyle.rounded(context, style.bg, 12f, style.border)
                isSingleLine = true
                isClickable = true
                isFocusable = true
            }
        }
    }
}
