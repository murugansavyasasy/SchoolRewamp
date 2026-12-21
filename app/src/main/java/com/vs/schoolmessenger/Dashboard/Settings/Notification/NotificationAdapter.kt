package com.vs.schoolmessenger.Dashboard.Settings.Notification

import androidx.core.content.ContextCompat

import java.util.Locale

import java.util.Date

import java.text.SimpleDateFormat

import com.vs.schoolmessenger.Dashboard.School.DashboardMenuIcons

import android.widget.ImageView

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.facebook.shimmer.ShimmerFrameLayout
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ShimmerUtil

class NotificationAdapter(
    private var itemList: List<NotificationDataClass>?,
    private val listener: NotificationClickListener,
    private var context: Context,
    private var isLoading: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1
    private val TYPE_HEADER = 2

    override fun getItemViewType(position: Int): Int {
        return when {
            isLoading -> TYPE_SHIMMER
            itemList.isNullOrEmpty() -> TYPE_DATA
            itemList!![position].isHeader == true -> TYPE_HEADER
            else -> TYPE_DATA
        }
    }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            TYPE_SHIMMER -> {
                val shimmerView = ShimmerUtil.wrapWithShimmer(parent, R.layout.resent_notifications)
                ShimmerViewHolder(shimmerView)
            }

            TYPE_HEADER -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_notification_header, parent, false)
                HeaderViewHolder(view)
            }

            else -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.resent_notifications, parent, false)
                DataViewHolder(view, context)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (isLoading) return
        val list = itemList ?: return
        val item = list[position]

        when (holder) {
            is DataViewHolder -> {
                val lastIndex = list.lastIndex
                val nextIsHeader = position < lastIndex && list[position + 1].isHeader
                val showDivider = position < lastIndex && !nextIsHeader
                holder.bind(item, showDivider, listener)
                // Redesign: node style; today's newest in a group gets the highlight and Today chip
                holder.bindThread(item, position > 0 && list[position - 1].isHeader)
            }

            is HeaderViewHolder -> holder.bind(item)
        }
    }


    override fun getItemCount(): Int {
        return if (isLoading) 20 else itemList?.size ?: 0
    }

    class DataViewHolder(itemView: View, private val context: Context) :
        RecyclerView.ViewHolder(itemView) {

        private val lblSendBy: TextView = itemView.findViewById(R.id.lblSendBy)
        private val lblTitle: TextView = itemView.findViewById(R.id.lblTitle)
        private val lblContent: TextView = itemView.findViewById(R.id.lblContent)
        private val first_letter: TextView = itemView.findViewById(R.id.first_letter)
        private val line: View = itemView.findViewById(R.id.line)
        private val notification_date: TextView = itemView.findViewById(R.id.notification_date)

        private val fab: RelativeLayout = itemView.findViewById(R.id.fab)

        fun bind(
            data: NotificationDataClass,
            showDivider: Boolean,
            listener: NotificationClickListener
        ) {
            lblSendBy.visibility = View.GONE
            lblSendBy.text = data.sendBy
            lblTitle.text = data.title
            lblContent.text = data.content.replace("•", "")
            first_letter.visibility = View.GONE
            notification_date.text = Constant.convertDateAndTimeFormat(data.sent_on)
            first_letter.text = data.sendBy.firstOrNull()?.toString() ?: "?"
            line.visibility = if (showDivider) View.VISIBLE else View.GONE

            fab.setOnClickListener {
                listener.onClickListener(data, it, adapterPosition)
            }
        }

        fun bindThread(data: NotificationDataClass, isNewestInGroup: Boolean) {
            val today = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(Date())
            val isTodayNewest = isNewestInGroup && data.sent_on.startsWith(today)
            val isVoice = data.title?.contains("voice", ignoreCase = true) == true
            val node = itemView.findViewById<ImageView>(R.id.imgNode)
            node.setImageResource(if (isVoice) R.drawable.ic_sc_microphone_bold else R.drawable.ic_sc_text_aa_bold)
            node.setBackgroundResource(
                when {
                    isTodayNewest -> R.drawable.sc_node_brand
                    isVoice -> R.drawable.sc_node_amber
                    else -> R.drawable.sc_node_soft
                }
            )
            node.imageTintList = ContextCompat.getColorStateList(
                context, when {
                    isTodayNewest -> R.color.white
                    isVoice -> R.color.sc_emergency_icon
                    else -> R.color.sc_primary_strong
                }
            )
            itemView.findViewById<View>(R.id.viewHighlight).visibility = if (isTodayNewest) View.VISIBLE else View.GONE
            itemView.findViewById<View>(R.id.lblToday).visibility = if (isTodayNewest) View.VISIBLE else View.GONE

        }
    }


    class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtHeader: TextView = itemView.findViewById(R.id.txtHeader)
        private val imgHeader: View = itemView.findViewById(R.id.imgHeader)

        fun bind(data: NotificationDataClass) {
            txtHeader.text = data.category

            // Redesign: the module's duotone icon (same set as the dashboard)
            (imgHeader as ImageView).setImageResource(DashboardMenuIcons.iconFor(data.menu_id ?: 0))
        }
    }


    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        init {
            if (itemView is ShimmerFrameLayout) {
                itemView.startShimmer()
            }
        }
    }
}