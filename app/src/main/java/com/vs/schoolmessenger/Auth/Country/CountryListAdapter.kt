package com.vs.schoolmessenger.Auth.Country

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.vs.schoolmessenger.R
import de.hdodenhof.circleimageview.CircleImageView

class CountryListAdapter(
    private val context: Context,
    private val countryList: List<Country>,
    private val listener: CountryClickListener,
    private val onItemSelected: (Country) -> Unit,
) : RecyclerView.Adapter<CountryListAdapter.CountryViewHolder>() {

    private var selectedCountryId: Int? = null  // Track selection by ID instead of position
    private var isAllCountryVisible = true
    private var filteredList = countryList.toMutableList()

    inner class CountryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameText: TextView = itemView.findViewById(R.id.lblCountryName)
        private val lblAllCountry: TextView = itemView.findViewById(R.id.lblAllCountry)
        private val imgCountryLogo: CircleImageView = itemView.findViewById(R.id.imgCountryLogo)
        private val rytCountry: RelativeLayout = itemView.findViewById(R.id.rytCountry)
        private val lnrRadio: LinearLayout = itemView.findViewById(R.id.lnrRadio)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val selectedCountry = filteredList[position]
                // The "All countries" label is not a country: tapping it selects nothing
                if (selectedCountry === ALL_COUNTRIES_HEADER) return@setOnClickListener
                selectedCountryId = selectedCountry.id // Save the selected ID

                notifyDataSetChanged() // Refresh all (or could optimize)
                onItemSelected(selectedCountry)
            }
        }

        fun bind(pos: Int, country: Country, isSelected: Boolean) {
            if (country === ALL_COUNTRIES_HEADER) {
                lblAllCountry.visibility = View.VISIBLE
                rytCountry.visibility = View.GONE
                isAllCountryVisible = false
            } else {
                lblAllCountry.visibility = View.GONE
                rytCountry.visibility = View.VISIBLE
            }
            nameText.text = country.name
            Glide.with(context)
                .load(country.flag_url)
                .placeholder(R.drawable.school_sample)
                .thumbnail(0.25f)  // Slightly higher for better preview quality without much cost
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .override(120, 120)  // Much smaller: matches ~30dp display size (adjust if needed)
                .centerCrop()  // Crop to fit circle efficiently
                .dontAnimate()  // Skip fade-in for snappier lists
                .priority(Priority.HIGH)  // Prioritize over other loads
                .error(R.drawable.school_sample)
                .listener(object : RequestListener<Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?,
                        model: Any?,
                        target: Target<Drawable>,
                        isFirstResource: Boolean
                    ): Boolean {
                        Log.e("GlideError", "Image load failed", e)
                        return false
                    }
                    override fun onResourceReady(
                        resource: Drawable,
                        model: Any,
                        target: Target<Drawable>,
                        dataSource: DataSource,
                        isFirstResource: Boolean
                    ): Boolean = false
                })
                .into(imgCountryLogo)

            // Use selection state to update UI (redesign: tiles for the top countries, rows for the rest)
            val isTile = itemViewType == VIEW_TYPE_TILE
            if (isSelected) {
                lnrRadio.visibility = View.VISIBLE
                rytCountry.background = ContextCompat.getDrawable(
                    context,
                    if (isTile) R.drawable.sc_country_tile_selected else R.drawable.sc_country_row_selected
                )
            } else {
                lnrRadio.visibility = View.GONE
                rytCountry.background = ContextCompat.getDrawable(
                    context,
                    if (isTile) R.drawable.sc_country_tile else R.drawable.sc_country_row
                )
            }
        }
    }

    // Redesign: the first three countries ("Top countries") show as tiles, three per row
    override fun getItemViewType(position: Int): Int =
        if (position < 3) VIEW_TYPE_TILE else VIEW_TYPE_ROW

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CountryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(
            if (viewType == VIEW_TYPE_TILE) R.layout.country_list_tile else R.layout.country_list_item,
            parent,
            false
        )
        return CountryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CountryViewHolder, position: Int) {
        val country = filteredList[position]
        val isSelected = country.id == selectedCountryId //  Selection check by ID
        holder.bind(position, country, isSelected)
    }

    override fun getItemCount(): Int = filteredList.size

    fun filter(query: String) {
        isAllCountryVisible = true

        filteredList = if (query.isEmpty()) {
            countryList.toMutableList()
        } else {
            countryList.filter {
                it.name.contains(query, ignoreCase = true)
            }.toMutableList()
        }

        notifyDataSetChanged()
        listener.onEmptyStateChanged(filteredList.isEmpty())
    }

    /** A row of the "All countries" card (not a top-country tile, not the header label). */
    fun isCardRow(position: Int): Boolean =
        getItemViewType(position) == VIEW_TYPE_ROW && filteredList.getOrNull(position) !== ALL_COUNTRIES_HEADER

    companion object {
        const val VIEW_TYPE_ROW = 0
        const val VIEW_TYPE_TILE = 1

        /** Placeholder row that shows the "All countries" label between the top tiles and the full list. */
        val ALL_COUNTRIES_HEADER = Country(0, "", 0, 0, "", "", "", "")
    }
}
