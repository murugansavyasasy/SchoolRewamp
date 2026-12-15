package com.vs.schoolmessenger.School.MessageFromManagement.Adapter

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.RelativeLayout
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.facebook.shimmer.ShimmerFrameLayout
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.Parent.Attachment.Model.AttachmentFile
import com.vs.schoolmessenger.Parent.Communication.UnifiedVoiceAdapter.ShimmerViewHolder
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ShimmerUtil


class AttachmentMediaAdapter(

    private var GetFilePathDetailsData: List<AttachmentFile>?,
    private var context: Context,
    private var isLoading: Boolean

) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1

    override fun getItemViewType(position: Int): Int {
        return if (isLoading) TYPE_SHIMMER else TYPE_DATA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val shimmerView = ShimmerUtil.wrapWithShimmer(parent, R.layout.staff_file_path_item)
            ShimmerViewHolder(shimmerView)
        } else {
            val view =
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.staff_file_path_item, parent, false)
            DataViewHolder(view, context)
        }
    }

    override fun getItemCount(): Int {
        return if (isLoading) 20
        else GetFilePathDetailsData?.size ?: 0

    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder) {
            // Bind actual data when loading is complete

            holder.bind(GetFilePathDetailsData!![position], position, this)

        }
    }

    class DataViewHolder(
        itemView: View,
        private val context: Context,
    ) :
        RecyclerView.ViewHolder(itemView) {
        private val DefaultImage: ImageView = itemView.findViewById(R.id.ImgPDF)
        private val WebViewThumbnail: WebView =
            itemView.findViewById(R.id.wvWebViewThumbnail)
        private val loadingBar: ProgressBar = itemView.findViewById(R.id.loadingBar)
        private val fileItem: RelativeLayout = itemView.findViewById(R.id.fileItem)

        @SuppressLint("ClickableViewAccessibility")
        fun bind(
            data: AttachmentFile?,
            position: Int,
            adapter: AttachmentMediaAdapter,
        ) {

            Log.d("GetFileDetails", data.toString())
            if (data?.url.isNullOrEmpty()) {
                Log.e("FilePathAdapter", "Invalid URL at position $position")
                return
            }
            when (data?.type?.uppercase()) {
                Constant.IMAGE -> {
                    Glide.with(context)
                        .load(data.url)
                        .placeholder(R.drawable.image_placeholder)
                        .into(DefaultImage)
                    DefaultImage.visibility = View.VISIBLE
                }

                Constant.PDF -> {
                    openDocumentInWebView(data.url, "")
                }

                Constant.DOC, Constant.DOCX -> {
                    openDocumentInWebView(data.url, "")
                }

                Constant.TXT -> {
                    openDocumentInWebView(data.url, "")
                }

                Constant.PPT, Constant.PPTX -> {
                    openDocumentInWebView(data.url, "")
                }

                Constant.EXCEL -> {
                    openDocumentInWebView(data.url, "")
                }

                Constant.VIDEO -> {
                    DefaultImage.setImageResource(R.drawable.video_icon_2)
                }

                // Same audio icon as the homework file grid (HomeWorkChildAdapter); no web thumbnail.
                // Tap opens FilesViewActivity, which plays it (FileViewerAdapter AUDIO branch).
                Constant.AUDIO -> {
                    WebViewThumbnail.visibility = View.GONE
                    loadingBar.visibility = View.GONE
                    DefaultImage.setImageResource(R.drawable.audio_icon2)
                    DefaultImage.visibility = View.VISIBLE
                }
            }

            fileItem.setOnClickListener {
                data?.let {
                    Constant.commonFileList.isEmpty()
                    Constant.commonFileList = adapter.GetFilePathDetailsData?.map {
                        CommonFileData(type = it.type, path = it.url)
                    }?.toMutableList() ?: mutableListOf()
                    Constant.selectedFileIndex = position
                    val intent = Intent(context, FilesViewActivity::class.java)
                    context.startActivity(intent)
                }
            }

            WebViewThumbnail.setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_UP) {
                    fileItem.performClick()
                }
                true
            }

        }

        private fun openDocumentInWebView(urlPath: String, type: String) {
            loadingBar.visibility = View.VISIBLE
            var googleDocsUrl = ""

            if (type == Constant.VIDEO) {
                googleDocsUrl = urlPath
            } else {
                googleDocsUrl = "${Constant.google_g_view_embedded}$urlPath"
            }

            DefaultImage.visibility = View.GONE
            WebViewThumbnail.visibility = View.VISIBLE

            WebViewThumbnail.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
            }

            WebViewThumbnail.webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    loadingBar.visibility = View.VISIBLE
                }

                override fun onPageFinished(view: WebView, url: String) {
                    loadingBar.visibility = View.GONE
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError
                ) {
                    loadingBar.visibility = View.GONE
                    Log.e("WebViewError", "Error loading: ${error.description}")
                }
            }


            WebViewThumbnail.loadUrl(googleDocsUrl)
        }


        class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val shimmerLayout: ShimmerFrameLayout =
                itemView.findViewById(R.id.shimmer_view_container)

            init {
                shimmerLayout.startShimmer()
            }
        }
    }
}