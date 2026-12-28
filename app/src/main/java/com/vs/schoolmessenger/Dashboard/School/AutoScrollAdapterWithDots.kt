package com.vs.schoolmessenger.Dashboard.School

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuClickListener
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuCountDetail
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuDetail
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant

class AutoScrollAdapterWithDots(
    private var items: List<MenuDetail>,
    private var itemCountList: ArrayList<MenuCountDetail>?,
    private var listener: MenuClickListener,
    private val iconFor: (Int) -> Int = DashboardMenuIcons::iconFor
) : RecyclerView.Adapter<AutoScrollAdapterWithDots.ViewHolder>() {

    fun updateList(newItems: List<MenuDetail>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.resent_using_app_item, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        when (holder) {
            is ViewHolder -> {
                items.getOrNull(position)?.let { item ->
                    holder.bind(item, position, itemCountList, listener, iconFor)
                }
            }
        }
    }

    fun getMiddlePosition(): Int {
        return Int.MAX_VALUE / 2 - (Int.MAX_VALUE / 2 % itemCount)
    }


    override fun getItemCount(): Int = items.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val itemImage: ImageView = itemView.findViewById(R.id.itemImage)
        private val itemText: TextView = itemView.findViewById(R.id.itemText)
        private val imgReadCountMenu: ImageView = itemView.findViewById(R.id.imgReadCountMenu)

        fun bind(
            item: MenuDetail,
            position: Int,
            itemCountList: ArrayList<MenuCountDetail>?,
            listener: MenuClickListener,
            iconFor: (Int) -> Int
        ) {
            itemText.text = item.name

            val matchingCount = itemCountList?.find { it.id == item.id }

            if (matchingCount != null && matchingCount.unread_count > 0) {
                imgReadCountMenu.visibility = View.VISIBLE
                Log.d(
                    "AutoScrollAdapter",
                    "ItemMenu=${item.name}, ItemCountMenu=${matchingCount.name}, Unread=${matchingCount.unread_count}"
                )
            } else {
                imgReadCountMenu.visibility = View.GONE
                Log.d(
                    "AutoScrollAdapter",
                    "ItemMenu=${item.name}, No matching count OR Unread=0"
                )
            }

            // Redesign: same duotone icon as the menu sections; the soft icon box is in the layout
            itemImage.setImageResource(iconFor(item.id))

            // safe click listener
            itemView.setOnClickListener {
                it.bounceAnimation()
                Constant.isSelectedMenuName = item.name
                Constant.SELECTED_MENU_ID = item.id
                listener.onClick(item)
            }
        }
    }
}

fun View.bounceAnimation() {
    if (animation != null) return

    animate()
        .scaleX(0.95f)
        .scaleY(0.95f)
        .setDuration(100)
        .withEndAction {
            animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(100)
                .start()
        }
        .start()
}

