package com.vs.schoolmessenger.School.NoticeBoard

import android.content.Context
import android.net.Uri
import android.view.View
import android.text.SpannableString
import android.text.format.DateFormat
import android.text.style.ForegroundColorSpan
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.doOnLayout
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.LayoutNoticePeriodBinding
import com.vs.schoolmessenger.databinding.LayoutNoticeStepsBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import android.content.ActivityNotFoundException
import android.content.Intent
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem

/**
 * Module 5 (Notice board) redesign helpers shared by CreateNoticeBoard, NoticeBoardReport and NoticeDetail.
 * Nothing here invents data: dates come from the dates the user picked (or the notice's
 * visible_from / visible_to / created_on from the API), files from the picked files or the API file_path.
 */
object NoticeBoardUi {

    /** CreateNoticeBoard keeps its dates as "dd MMM yyyy" (English) and converts them for the API on send. */
    private const val APP_DATE = "dd MMM yyyy"

    /** visible_from / visible_to as the notice APIs send them (see CreateNoticeBoard.isEditProcess). */
    private const val API_DATE = "dd-MM-yyyy"

    fun parseAppDate(text: String?): Date? = parse(text, APP_DATE)

    /** "dd-MM-yyyy" as the notice APIs use it (NoticeBoardDetails dates, visible_from / visible_to). */
    fun parseApiDate(text: String?): Date? = parse(text, API_DATE)

    /** "dd-MM-yyyy" from the API → the app's "dd MMM yyyy", or null when it can't be read. */
    fun apiToAppDate(text: String?): String? =
        parse(text, API_DATE)?.let { SimpleDateFormat(APP_DATE, Locale.ENGLISH).format(it) }

    /** created_on starts with "dd-MM-yyyy" (time after a space). */
    fun parseCreatedOn(createdOn: String?): Date? = parse(createdOn?.substringBefore(' '), API_DATE)

    private fun parse(text: String?, pattern: String): Date? {
        if (text.isNullOrBlank()) return null
        return try {
            SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(text.trim())
        } catch (_: Exception) {
            null
        }
    }

    /** Whole days between the two picked dates (15 Dec → 14 Jan shows "30 days"); a same-day notice is 1 day. */
    fun daysBetween(start: Date, end: Date): Int {
        val diff = startOfDay(end) - startOfDay(start)
        return (diff / 86_400_000.0).roundToInt().coerceAtLeast(1)
    }

    private fun startOfDay(date: Date): Long = Calendar.getInstance().run {
        time = date
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        timeInMillis
    }

    fun daysText(context: Context, days: Int): String =
        context.resources.getQuantityString(R.plurals.sc_nb_days, days, days)

    /** "15 Dec 2026" in the device language. */
    fun displayDate(date: Date): String = SimpleDateFormat(APP_DATE, Locale.getDefault()).format(date)

    /** "Tuesday" in the device language. */
    fun dayName(date: Date): String = SimpleDateFormat("EEEE", Locale.getDefault()).format(date)

    /** "15" in the device language's digits (date column). */
    fun dayNumber(date: Date): String = SimpleDateFormat("d", Locale.getDefault()).format(date)

    /** "Dec" in the device language (date column). */
    fun monthName(date: Date): String = SimpleDateFormat("MMM", Locale.getDefault()).format(date)

    /** From / To dates and the days between them; the rail draws itself from From to To. */
    fun bindPeriod(period: LayoutNoticePeriodBinding, start: Date, end: Date) {
        period.lblStartDay.text = dayName(start)
        period.lblStartDate.text = displayDate(start)
        period.lblEndDay.text = dayName(end)
        period.lblEndDate.text = displayDate(end)
        period.lblPeriodDays.text = daysText(period.root.context, daysBetween(start, end))
        period.vwRail.doOnLayout {
            it.pivotX = if (it.layoutDirection == View.LAYOUT_DIRECTION_RTL) it.width.toFloat() else 0f
            it.scaleX = 0f
            it.animate().scaleX(1f).setDuration(520).start()
        }
    }

    /** "Dec 15" in the device language (read out for the history date column). */
    fun monthDay(date: Date): String =
        DateFormat.format(DateFormat.getBestDateTimePattern(Locale.getDefault(), "MMMd"), date).toString()

    /** Adds the red " *" of a required field to its label. */
    fun markRequired(label: TextView) {
        val star = SpannableString(" *")
        star.setSpan(ForegroundColorSpan(ContextCompat.getColor(label.context, R.color.sc_danger)), 0, star.length, 0)
        label.append(star)
    }

    /** Step 1 (Notice) or 2 (Schools): done = PrimaryColor, current = brand bold, next = grey. */
    fun showStep(steps: LayoutNoticeStepsBinding, current: Int) {
        val context = steps.root.context
        listOf(steps.viewNbStep1 to steps.lblNbStep1, steps.viewNbStep2 to steps.lblNbStep2)
            .forEachIndexed { i, (bar, label) ->
                val step = i + 1
                val barColor = when {
                    step < current -> R.color.PrimaryColor
                    step == current -> R.color.sc_primary_strong
                    else -> R.color.sc_tile_stroke
                }
                bar.backgroundTintList = ContextCompat.getColorStateList(context, barColor)
                styleStepLabel(label, step == current, step < current)
            }
    }

    private fun styleStepLabel(label: TextView, current: Boolean, done: Boolean) {
        val context = label.context
        label.typeface = ResourcesCompat.getFont(
            context, if (current) R.font.app_font_bold else R.font.app_font_medium
        )
        label.setTextColor(
            ContextCompat.getColor(
                context, when {
                    current -> R.color.sc_primary_strong
                    done -> R.color.sc_ink
                    else -> R.color.sc_ink_secondary
                }
            )
        )
    }

    fun fileType(type: String?): FileType =
        FileType.values().firstOrNull { it.name.equals(type, ignoreCase = true) } ?: FileType.OTHER

    /** Glide model for a picked path (content:// / file:// URI, http URL or a local file). */
    fun glideModel(path: String): Any = when {
        path.startsWith("content://") || path.startsWith("file://") -> Uri.parse(path)
        path.startsWith("http://") || path.startsWith("https://") -> path
        else -> File(path)
    }

    /**
     * Shows a file in a tile: photos and videos as a thumbnail in [thumb]; other files as the file-type icon
     * in [icon] (audio → file-audio, the rest → file-doc). Exactly one of the two is visible afterwards.
     */
    fun bindFileTile(thumb: ImageView, icon: ImageView, type: FileType, path: String) {
        val media = type == FileType.IMAGE || type == FileType.VIDEO
        thumb.visibility = if (media) View.VISIBLE else View.GONE
        icon.visibility = if (media) View.GONE else View.VISIBLE
        if (media) {
            Glide.with(thumb).load(glideModel(path)).centerCrop()
                .placeholder(R.drawable.sc_nb_soft_r12).error(R.drawable.sc_nb_soft_r12).into(thumb)
        } else {
            Glide.with(thumb).clear(thumb)
            icon.setImageResource(
                if (type == FileType.AUDIO) R.drawable.ic_sc_nb_file_audio_duo else R.drawable.ic_sc_nb_file_doc_duo
            )
        }
    }

    /**
     * Uploaded files and the types [inViewer] open in the common viewer, together with the other [files] it can show;
     * any other picked file opens in an app that can show it.
     */
    fun openFile(
        context: Context, files: List<FileItem>, file: FileItem,
        inViewer: Set<FileType> = setOf(FileType.IMAGE, FileType.VIDEO)
    ) {
        val uploaded = file.path.startsWith("http://") || file.path.startsWith("https://")
        if (uploaded || file.type in inViewer) {
            val shown = files.filter { uploaded || it.type in inViewer }
            Constant.commonFileList.clear()
            Constant.commonFileList.addAll(shown.map { CommonFileData(type = it.type.name, path = it.path) })
            Constant.selectedFileIndex = shown.indexOf(file).coerceAtLeast(0)
            context.startActivity(Intent(context, FilesViewActivity::class.java))
        } else {
            openInOtherApp(context, file)
        }
    }

    private fun openInOtherApp(context: Context, file: FileItem) {
        val uri: Uri = if (file.path.startsWith("content://") || file.path.startsWith("file://")) {
            Uri.parse(file.path)
        } else {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(file.path))
        }
        val mime = context.contentResolver.getType(uri)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                MimeTypeMap.getFileExtensionFromUrl(file.path).lowercase()
            ) ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(Intent.createChooser(intent, null))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, context.getString(R.string.something_went_wrong_please_try_again_later), Toast.LENGTH_SHORT).show()
        }
    }
}
