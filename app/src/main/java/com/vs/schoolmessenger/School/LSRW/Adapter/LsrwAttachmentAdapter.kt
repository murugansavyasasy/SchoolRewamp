package com.vs.schoolmessenger.School.LSRW.Adapter

import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.HomeWorkReportModel.FilePath
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwFileType
import com.vs.schoolmessenger.Utils.Constant
import java.net.HttpURLConnection
import java.net.URL

/** LSRW task detail and submission attachments (lsrw_attachment_tile): preview by file type, name from the URL, size by HEAD. */
class LsrwAttachmentAdapter(
    private val files: List<FilePath>,
    private val color: Int,
    private val tint: Int,
    private val grid: Boolean = false, // false: swipeable strip, true: fills the columns of a grid
    private val onOpen: (Int) -> Unit
) : RecyclerView.Adapter<LsrwAttachmentAdapter.Holder>() {

    // Sizes already asked for (url -> text, "" when the server sends none), so scrolling makes no new request
    private val sizes = HashMap<String, String>()

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val preview: ImageView = view.findViewById(R.id.imgAttachPreview)
        val sign: ImageView = view.findViewById(R.id.imgAttachSign)
        val type: TextView = view.findViewById(R.id.lblAttachType)
        val name: TextView = view.findViewById(R.id.lblAttachName)
        val size: TextView = view.findViewById(R.id.lblAttachSize)
    }

    override fun getItemCount() = files.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.lsrw_attachment_tile, parent, false)
        if (grid) {
            val height = if (files.size == 1) R.dimen.two_twenty else R.dimen.one_twenty
            (view.findViewById<View>(R.id.imgAttachPreview).parent as View).layoutParams.height =
                parent.resources.getDimensionPixelSize(height)
            (view.layoutParams as ViewGroup.MarginLayoutParams).apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
                bottomMargin = parent.resources.getDimensionPixelSize(R.dimen.ten)
            }
            return Holder(view)
        }
        // Up to 3 files fill the row; with more, the 4th shows its edge so the strip reads as swipeable
        val res = parent.resources
        val gap = res.getDimensionPixelSize(R.dimen.ten)
        val row = res.displayMetrics.widthPixels - 2 * res.getDimensionPixelSize(R.dimen.sc_page_gutter)
        val third = (row - 2 * gap) / 3
        val width = if (files.size > 3) third * 9 / 10 else third
        view.layoutParams.width = minOf(width, res.getDimensionPixelSize(R.dimen.one_sixty))
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val file = files[position]
        val label = typeLabel(holder.itemView, file)
        val fileName = file.url.substringBefore("?").substringAfterLast("/")
        holder.name.text = fileName
        holder.itemView.contentDescription = "$label, $fileName"
        holder.itemView.setOnClickListener {
            val at = holder.bindingAdapterPosition
            if (at != RecyclerView.NO_POSITION) onOpen(at)
        }

        val glide = Glide.with(holder.preview)
        glide.clear(holder.preview)
        holder.preview.setImageDrawable(ColorDrawable(tint))
        holder.type.setTextColor(color)
        holder.type.text = label
        holder.type.visibility = View.GONE
        holder.sign.visibility = View.GONE
        when (file.type) {
            Constant.IMAGE -> glide.load(file.url).placeholder(ColorDrawable(tint)).error(ColorDrawable(tint))
                .listener(object : RequestListener<Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?, model: Any?, target: Target<Drawable?>, isFirstResource: Boolean
                    ): Boolean {
                        holder.type.visibility = View.VISIBLE // no picture: say what the file is
                        return false
                    }

                    override fun onResourceReady(
                        resource: Drawable, model: Any, target: Target<Drawable?>?,
                        dataSource: DataSource, isFirstResource: Boolean
                    ): Boolean = false
                }).into(holder.preview)
            Constant.AUDIO -> showSign(holder, R.drawable.ic_sc_lw_wave)
            Constant.VIDEO -> showSign(holder, R.drawable.ic_sc_lw_play)
            else -> holder.type.visibility = View.VISIBLE
        }
        bindSize(holder.size, file.url)
    }

    private fun showSign(holder: Holder, icon: Int) {
        holder.sign.setImageResource(icon)
        holder.sign.setColorFilter(color)
        holder.sign.visibility = View.VISIBLE
    }

    private fun bindSize(view: TextView, url: String) {
        view.tag = url
        view.text = sizes[url].orEmpty()
        if (sizes.containsKey(url)) return
        sizes[url] = ""
        val context = view.context.applicationContext
        Thread {
            val text = try {
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.requestMethod = Constant.HEAD
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                val bytes =
                    if (connection.responseCode == HttpURLConnection.HTTP_OK) connection.contentLengthLong else 0L
                connection.disconnect()
                if (bytes > 0) Formatter.formatShortFileSize(context, bytes) else ""
            } catch (e: Exception) {
                ""
            }
            view.post {
                sizes[url] = text
                // The tile may show another file by now: then refresh the tile this size belongs to
                if (view.tag == url) view.text = text else notifyItemChanged(files.indexOfFirst { it.url == url })
            }
        }.start()
    }

    private fun typeLabel(view: View, file: FilePath): String {
        val ctx = view.context
        return when (file.type) {
            Constant.IMAGE -> ctx.getString(R.string.img)
            Constant.VIDEO -> ctx.getString(R.string.vid)
            Constant.AUDIO -> ctx.getString(R.string.aud)
            Constant.PDF -> ctx.getString(R.string.pdf)
            else -> LsrwFileType.extension(file.url).ifEmpty { file.type }.take(5) // DOCX, RTF, PPT ...
        }
    }
}
