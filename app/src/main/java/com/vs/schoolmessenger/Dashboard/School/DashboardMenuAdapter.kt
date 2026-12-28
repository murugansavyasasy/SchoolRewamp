package com.vs.schoolmessenger.Dashboard.School

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.TooltipCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuClickListener
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuCountDetail
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuDetail
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ShimmerUtil

/**
 * Dashboard menu of the school and the parent home. The menus from the dashboard API are grouped by menu id.
 * School: Communication (outlined tiles + a strip), Attendance (banner card + report row), Academics (soft
 * squares) and More. Parent: Every day, From the school, Learning, Office and More, two menus per row.
 * More holds every other menu in API order, so nothing is dropped. Use [gridLayoutManager].
 */
open class DashboardMenuAdapter(
    private val context: Context,
    private val listener: MenuClickListener,
    private var itemList: List<MenuDetail>?,
    private var itemCountList: ArrayList<MenuCountDetail>?,
    private val isLoading: Boolean,
    private val isSchool: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    // index = the menu's position in itemList (the school side reads the unread count by that position)
    private sealed class Row {
        data class Header(val titleRes: Int) : Row()
        data class Tile(val menu: MenuDetail, val index: Int, val outlined: Boolean, val span: Int) : Row()
        data class Strip(val menu: MenuDetail, val index: Int) : Row()
        data class Attendance(val banner: Pair<MenuDetail, Int>?, val row: Pair<MenuDetail, Int>?) : Row()
        data class Section(val titleRes: Int) : Row()
        data class Duo(val start: MenuDetail, val end: MenuDetail?) : Row()
        object Ads : Row()
    }

    // Design: the ad banner sits under Communication. The fragment hands over its own ad view (lytAds);
    // this adapter only places it, AdSlider still fills / shows / hides it from the ads API.
    private var adsView: View? = null

    private var rows: List<Row> = buildRows()

    fun showAdsAfterCommunication(view: View) {
        adsView = view
        rows = buildRows()
        notifyDataSetChanged()
    }

    fun updateList(newList: List<MenuDetail>) {
        itemList = newList
        rows = buildRows()
        notifyDataSetChanged()
    }

    private fun buildRows(): List<Row> {
        val menus = itemList ?: return emptyList()
        if (!isSchool) return parentRows(menus)
        val indexed = menus.mapIndexed { i, m -> m to i }
        val used = HashSet<Int>()
        fun pick(ids: List<Int>) = ids.mapNotNull { id ->
            indexed.firstOrNull { it.first.id == id && it.second !in used }?.also { used.add(it.second) }
        }

        val result = mutableListOf<Row>()
        val commTiles = pick(SCHOOL_COMMUNICATION)
        val commStrip = pick(listOf(Constant.M_INTERACTION_WITH_STUDENT))
        if (commTiles.isNotEmpty() || commStrip.isNotEmpty()) {
            result += Row.Header(R.string.sc_section_communication)
            commTiles.forEach { result += Row.Tile(it.first, it.second, outlined = true, span = 5) }
            commStrip.forEach { result += Row.Strip(it.first, it.second) }
        }
        if (adsView != null) result += Row.Ads
        val banner = pick(listOf(Constant.M_ATTENDANCE_MARKING)).firstOrNull()
        val row = pick(listOf(Constant.M_ABSENTEES_REPORT)).firstOrNull()
        if (banner != null || row != null) {
            result += Row.Header(R.string.sc_section_attendance)
            result += Row.Attendance(banner, row)
        }
        val academics = pick(SCHOOL_ACADEMICS)
        if (academics.isNotEmpty()) {
            result += Row.Header(R.string.sc_section_academics)
            academics.forEach { result += Row.Tile(it.first, it.second, outlined = false, span = 4) }
        }
        val more = indexed.filter { it.second !in used }
        if (more.isNotEmpty()) {
            result += Row.Header(R.string.sc_section_more)
            more.forEach { result += Row.Tile(it.first, it.second, outlined = false, span = 5) }
        }
        return result
    }

    private fun parentRows(menus: List<MenuDetail>): List<Row> {
        val left = menus.toMutableList()
        val menusPerRow = if (context.isLargeText) 1 else 2
        val result = mutableListOf<Row>()
        fun addSection(titleRes: Int, found: List<MenuDetail>) {
            if (found.isEmpty()) return
            result += Row.Section(titleRes)
            found.chunked(menusPerRow).forEach { result += Row.Duo(it.first(), it.getOrNull(1)) }
        }

        PARENT_SECTIONS.forEach { (titleRes, ids) ->
            val found = ids.mapNotNull { id -> left.firstOrNull { it.id == id }?.also { left.remove(it) } }
            addSection(titleRes, found)
            if (titleRes == R.string.sc_home_from_school && adsView != null) result += Row.Ads
        }
        addSection(R.string.sc_section_more, left)
        return result
    }

    /**
     * Guided tour steps: one for every menu on the page, in section order, so the tour grows with the menus
     * of the dashboard API. Each step highlights the menu's tile and shows its name and description.
     */
    fun tourSteps(recycler: RecyclerView): List<DashboardTour.Step> {
        if (isLoading) return emptyList()
        val steps = mutableListOf<DashboardTour.Step>()
        rows.forEachIndexed { position, row ->
            val item = recycler.findViewHolderForAdapterPosition(position)?.itemView ?: return@forEachIndexed
            when (row) {
                is Row.Tile -> steps += DashboardTour.Step(item.findViewById(R.id.lnrTile), row.menu.name, row.menu.description)
                is Row.Strip -> steps += DashboardTour.Step(item.findViewById(R.id.lnrTile), row.menu.name, row.menu.description)
                is Row.Attendance -> {
                    row.banner?.let { steps += DashboardTour.Step(item.findViewById(R.id.rlaBanner), it.first.name, it.first.description) }
                    row.row?.let { steps += DashboardTour.Step(item.findViewById(R.id.lnrRow), it.first.name, it.first.description) }
                }
                is Row.Duo -> {
                    steps += DashboardTour.Step(item.findViewById(R.id.cellStart), row.start.name, row.start.description)
                    row.end?.let { steps += DashboardTour.Step(item.findViewById(R.id.cellEnd), it.name, it.description) }
                }
                else -> Unit
            }
        }
        return steps
    }

    /** Spans out of [SPAN]: outlined tiles 4 per row, Academics 5 per row, More 4 per row, the rest full width. */
    fun spanSize(position: Int): Int {
        if (isLoading) return if (isSchool) 5 else SPAN
        return when (val row = rows.getOrNull(position)) {
            is Row.Tile -> row.span
            else -> SPAN
        }
    }

    override fun getItemViewType(position: Int): Int {
        if (isLoading) return if (isSchool) TYPE_SHIMMER else TYPE_SHIMMER_DUO
        return when (val row = rows[position]) {
            is Row.Header -> TYPE_HEADER
            is Row.Tile -> if (row.outlined) TYPE_TILE_OUTLINE else TYPE_TILE_SOFT
            is Row.Strip -> TYPE_STRIP
            is Row.Attendance -> TYPE_ATTENDANCE
            is Row.Section -> TYPE_SECTION
            is Row.Duo -> TYPE_DUO
            Row.Ads -> TYPE_ADS
        }
    }

    override fun getItemCount(): Int = if (isLoading) LOADING_ROWS else rows.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_SHIMMER -> ShimmerHolder(ShimmerUtil.wrapWithShimmer(parent, R.layout.dashboard_app_item))
            TYPE_SHIMMER_DUO -> ShimmerHolder(ShimmerUtil.wrapWithShimmer(parent, R.layout.item_home_menu_row))
            TYPE_SECTION -> HeaderHolder(inflater.inflate(R.layout.item_home_section, parent, false))
            TYPE_DUO -> DuoHolder(inflater.inflate(R.layout.item_home_menu_row, parent, false))
            TYPE_HEADER -> HeaderHolder(inflater.inflate(R.layout.item_dash_section_header, parent, false))
            TYPE_TILE_OUTLINE -> MenuHolder(inflater.inflate(R.layout.item_dash_tile_outline, parent, false))
            TYPE_TILE_SOFT -> MenuHolder(inflater.inflate(R.layout.item_dash_tile_soft, parent, false))
            TYPE_STRIP -> MenuHolder(inflater.inflate(R.layout.item_dash_strip, parent, false))
            TYPE_ADS -> AdsHolder(FrameLayout(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
            })
            else -> AttendanceHolder(inflater.inflate(R.layout.item_dash_attendance, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is ShimmerHolder) {
            ShimmerUtil.startShimmer(holder.itemView)
            return
        }
        when (val row = rows[position]) {
            is Row.Header -> (holder as HeaderHolder).title.setText(row.titleRes)
            is Row.Section -> (holder as HeaderHolder).title.setText(row.titleRes)
            is Row.Duo -> (holder as DuoHolder).bind(row)
            is Row.Tile -> (holder as MenuHolder).cell.bind(row.menu, row.index)
            is Row.Strip -> (holder as MenuHolder).cell.bind(row.menu, row.index)
            is Row.Attendance -> (holder as AttendanceHolder).bind(row)
            Row.Ads -> (holder as AdsHolder).bind(adsView)
        }
    }

    private fun hasUnread(menu: MenuDetail) =
        itemCountList?.any { it.id == menu.id && it.unread_count > 0 } == true

    // Same as the old grid tile tap: remember the menu, open it (via the fragment), and on the school
    // side keep the menu's unread count for the opened screen (matched by menu id, like hasUnread;
    // the position no longer lines up with the count list once the menus are grouped or searched)
    @Suppress("UNUSED_PARAMETER")
    private fun openMenu(menu: MenuDetail, index: Int) {
        Constant.selectedFiles.clear()
        Constant.isSelectedMenuName = menu.name
        Constant.SELECTED_MENU_ID = menu.id
        listener.onClick(menu)
        if (isSchool) {
            Constant.isSchoolMenuCount = itemCountList?.firstOrNull { it.id == menu.id }?.unread_count ?: 0
        }
    }

    private fun describe(view: View, menu: MenuDetail) {
        view.contentDescription = listOf(menu.name, menu.description).filter { it.isNotBlank() }.joinToString(". ")
        if (menu.description.isNotBlank()) TooltipCompat.setTooltipText(view, menu.description)
    }

    private class HeaderHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.lblSectionTitle)
    }

    private class ShimmerHolder(view: View) : RecyclerView.ViewHolder(view)

    private class AdsHolder(private val box: FrameLayout) : RecyclerView.ViewHolder(box) {
        fun bind(adsView: View?) {
            if (adsView == null || adsView.parent === box) return
            (adsView.parent as? ViewGroup)?.removeView(adsView)
            box.removeAllViews()
            box.addView(adsView)
        }
    }

    private inner class MenuHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cell = MenuCell(view, view.findViewById(R.id.lnrTile), DashboardMenuIcons::iconFor)
    }

    private inner class DuoHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val cellStart: View = view.findViewById(R.id.cellStart)
        private val cellEnd: View = view.findViewById(R.id.cellEnd)
        private val line: View = view.findViewById(R.id.viewCellLine)
        private val startMenu = MenuCell(cellStart, cellStart, DashboardMenuIcons::parentIconFor)
        private val endMenu = MenuCell(cellEnd, cellEnd, DashboardMenuIcons::parentIconFor)

        fun bind(row: Row.Duo) {
            startMenu.bind(row.start)
            row.end?.let { endMenu.bind(it) }
            // The last menu of a group keeps its half; with a large text every menu has the whole row
            val withoutMenu = if (context.isLargeText) View.GONE else View.INVISIBLE
            cellEnd.visibility = if (row.end != null) View.VISIBLE else withoutMenu
            line.visibility = if (context.isLargeText) View.GONE else View.VISIBLE
        }
    }

    /** Icon, name and unread dot of one menu in [view]; a tap on [tile] opens it. */
    private inner class MenuCell(view: View, private val tile: View, private val iconFor: (Int) -> Int) {
        private val icon: ImageView = view.findViewById(R.id.itemIcon)
        private val title: TextView = view.findViewById(R.id.itemTitle)
        private val description: TextView? = view.findViewById(R.id.itemDescription)
        private val dot: View = view.findViewById(R.id.imgReadCount)

        fun bind(menu: MenuDetail, index: Int = -1) {
            title.text = menu.name
            description?.text = menu.description
            icon.setImageResource(iconFor(menu.id))
            dot.visibility = if (hasUnread(menu)) View.VISIBLE else View.GONE
            if (description == null) describe(tile, menu)
            tile.setOnClickListener { openMenu(menu, index) }
        }
    }

    private inner class AttendanceHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val banner: View = view.findViewById(R.id.rlaBanner)
        private val bannerTitle: TextView = view.findViewById(R.id.lblBannerTitle)
        private val bannerDescription: TextView = view.findViewById(R.id.lblBannerDescription)
        private val bannerDot: View = view.findViewById(R.id.imgBannerReadCount)
        private val row: View = view.findViewById(R.id.lnrRow)
        private val rowIcon: ImageView = view.findViewById(R.id.imgRowIcon)
        private val rowTitle: TextView = view.findViewById(R.id.lblRowTitle)
        private val rowDescription: TextView = view.findViewById(R.id.lblRowDescription)
        private val rowDot: View = view.findViewById(R.id.imgRowReadCount)

        fun bind(data: Row.Attendance) {
            val (bannerMenu, bannerIndex) = data.banner ?: (null to -1)
            banner.visibility = if (bannerMenu != null) View.VISIBLE else View.GONE
            if (bannerMenu != null) {
                bannerTitle.text = bannerMenu.name
                bannerDescription.text = bannerMenu.description
                bannerDot.visibility = if (hasUnread(bannerMenu)) View.VISIBLE else View.GONE
                banner.setOnClickListener { openMenu(bannerMenu, bannerIndex) }
            }
            val (rowMenu, rowIndex) = data.row ?: (null to -1)
            row.visibility = if (rowMenu != null) View.VISIBLE else View.GONE
            if (rowMenu != null) {
                rowIcon.setImageResource(DashboardMenuIcons.iconFor(rowMenu.id))
                rowTitle.text = rowMenu.name
                rowDescription.text = rowMenu.description
                rowDot.visibility = if (hasUnread(rowMenu)) View.VISIBLE else View.GONE
                row.setOnClickListener { openMenu(rowMenu, rowIndex) }
            }
        }
    }

    companion object {
        const val SPAN = 20
        private const val TYPE_SHIMMER = 0
        private const val TYPE_HEADER = 1
        private const val TYPE_TILE_OUTLINE = 2
        private const val TYPE_TILE_SOFT = 3
        private const val TYPE_STRIP = 4
        private const val TYPE_ATTENDANCE = 5
        private const val TYPE_ADS = 6
        private const val TYPE_SECTION = 7
        private const val TYPE_DUO = 8
        private const val TYPE_SHIMMER_DUO = 9
        private const val LOADING_ROWS = 12

        // Section membership by menu id, in the design's order
        private val SCHOOL_COMMUNICATION = listOf(
            Constant.M_COMMUNICATION, Constant.M_ATTACHMENTS, Constant.M_NOTICEBOARD,
            Constant.M_MESSAGES_FROM_MANAGEMENT
        )
        private val SCHOOL_ACADEMICS = listOf(
            Constant.M_HOMEWORK, Constant.M_ASSIGNMENT, Constant.M_LESSON_PLAN, Constant.M_QUIZ_EXAM,
            Constant.M_LSRW
        )
        private val PARENT_SECTIONS = listOf(
            R.string.sc_home_every_day to listOf(
                Constant.M_ATTENDANCE_REPORT, Constant.M_HOMEWORK, Constant.M_CLASS_TIME_TABLE,
                Constant.M_LIVE_BUS_TRACKING, Constant.M_HOSTEL
            ),
            R.string.sc_home_from_school to listOf(
                Constant.M_COMMUNICATION, Constant.M_NOTICEBOARD, Constant.M_ATTACHMENTS,
                Constant.M_INTERACTION_WITH_STAFF, Constant.M_PARENT_CLASS_EVENTS, Constant.M_PTM
            ),
            R.string.sc_home_learning to listOf(
                Constant.M_CLASSTEST, Constant.M_EXAM, Constant.M_QUIZ_EXAM, Constant.M_ASSIGNMENT,
                Constant.M_LSRW, Constant.M_LIBRARY, Constant.M_ONLINE_TEXT_BOOK
            ),
            R.string.sc_home_office to listOf(
                Constant.M_FEE_DETAILS, Constant.M_CERTIFICATE_REQUEST, Constant.M_RAISECONCERN,
                Constant.M_COUPON_PACKET
            )
        )

        fun gridLayoutManager(context: Context, adapter: DashboardMenuAdapter) =
            GridLayoutManager(context, SPAN).apply {
                spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int) = adapter.spanSize(position)
                }
            }
    }
}
