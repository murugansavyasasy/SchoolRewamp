package com.vs.schoolmessenger.Auth.Introduction

import android.widget.FrameLayout
import android.content.Context
import android.graphics.drawable.Drawable
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.vs.schoolmessenger.Auth.Introduction.Model.GetFeatureData
import com.vs.schoolmessenger.R

class OnboardingAdapter(
    private val items: List<GetFeatureData>,
    private var context: Context
) : RecyclerView.Adapter<OnboardingAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val img: ImageView = itemView.findViewById(R.id.imgOnboard)
        val title: TextView = itemView.findViewById(R.id.txtTitle)
        val desc: TextView = itemView.findViewById(R.id.txtDesc)
        val stage: FrameLayout = itemView.findViewById(R.id.frmStage)
        val art: FrameLayout = itemView.findViewById(R.id.frmArt)
        val chips: FrameLayout = itemView.findViewById(R.id.frmChips)
        val textScroll: View = itemView.findViewById(R.id.scrollTitleBlock)
    }

    companion object {
        // Redesign illustrations and feature chips for the five onboarding pages, in the order the
        // features API sends them (communication, homework, lesson plans, assignments, PTM).
        // A page beyond these shows its API image as before.
        private val ART_LAYOUTS = intArrayOf(
            R.layout.sc_onboarding_art_1, R.layout.sc_onboarding_art_2, R.layout.sc_onboarding_art_3,
            R.layout.sc_onboarding_art_4, R.layout.sc_onboarding_art_5
        )
        private val CHIP_LAYOUTS = intArrayOf(
            R.layout.sc_onboarding_chips_1, R.layout.sc_onboarding_chips_2, R.layout.sc_onboarding_chips_3,
            R.layout.sc_onboarding_chips_4, R.layout.sc_onboarding_chips_5
        )
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_onboarding, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.textScroll.scrollTo(0, 0) // a recycled page starts at the top of its text

        holder.art.removeAllViews()
        holder.chips.removeAllViews()
        if (position < ART_LAYOUTS.size) {
            // Redesign: the page's illustration, scaled down to fit the stage on shorter screens
            val inflater = LayoutInflater.from(context)
            inflater.inflate(ART_LAYOUTS[position], holder.art, true)
            inflater.inflate(CHIP_LAYOUTS[position], holder.chips, true)
            holder.art.visibility = View.VISIBLE
            holder.img.visibility = View.GONE
            holder.stage.post {
                val artWidth = holder.art.width.toFloat()
                val artHeight = holder.art.height.toFloat()
                if (artWidth > 0 && artHeight > 0) {
                    val scale = minOf(1f, holder.stage.width / artWidth, holder.stage.height / artHeight)
                    holder.art.pivotX = artWidth / 2f
                    holder.art.pivotY = artHeight
                    holder.art.scaleX = scale
                    holder.art.scaleY = scale
                }
            }
            holder.title.text = item.title
            bindDescription(holder, item)
            return
        }
        holder.art.visibility = View.GONE
        holder.img.visibility = View.VISIBLE

        // Load image from URL using Glide
        Glide.with(context)
            // The API may send a page with no file (Gson leaves the list null/empty): the placeholder shows instead
            .load(item.file_path?.firstOrNull()?.url)
            .thumbnail(0.1f)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .override(600, 600)
            .dontAnimate()  // Skip fade-in for snappier lists
            .priority(Priority.HIGH)  // Prioritize over other loads
            .placeholder(R.drawable.no_search_message)
            .error(R.drawable.no_search_message)
            .into(holder.img)



        holder.title.text = item.title
        bindDescription(holder, item)
    }

    // Description as the features API sends it; the line is hidden when it is empty
    private fun bindDescription(holder: ViewHolder, item: GetFeatureData) {
        val description: String? = item.description // Gson can leave a missing field null
        holder.desc.text = description?.trim().orEmpty()
        holder.desc.visibility = if (description.isNullOrBlank()) View.GONE else View.VISIBLE
    }
}