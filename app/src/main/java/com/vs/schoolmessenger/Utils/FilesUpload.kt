package com.vs.schoolmessenger.Utils

import android.app.Activity
import com.vs.schoolmessenger.AWS.AwsUploadingPreSigned
import com.vs.schoolmessenger.AWS.UploadCallback
import com.vs.schoolmessenger.util.VimeoVideoUpload

/**
 * Uploads picked files one by one: videos to Vimeo, the rest to AWS in the folder of the opened menu.
 * Shows the progress. [onFailed] runs when a file did not arrive.
 */
class FilesUpload(
    private val activity: Activity, private val schoolId: String?, private val onFailed: () -> Unit
) {
    private val aws = AwsUploadingPreSigned()
    private val addresses = mutableMapOf<String, String>() // picked path to address; kept when it is sent again

    /** Where the file of this [path] is now; the path itself when it was not uploaded. */
    fun addressOf(path: String) = addresses[path] ?: path

    fun start(files: List<FileItem>, onReady: () -> Unit) {
        val left = files.filterNot { it.path.isBlank() || it.path.startsWith("http") || it.path in addresses }
        if (left.isNotEmpty()) ProgressDialogHelper.show(activity)
        uploadNext(left, 0, onReady)
    }

    private fun uploadNext(files: List<FileItem>, index: Int, onReady: () -> Unit) {
        val file = files.getOrNull(index)
        if (file == null) {
            ProgressDialogHelper.dismiss()
            onReady()
            return
        }
        ProgressDialogHelper.updateProgress(index * 100 / files.size)
        upload(file) { address ->
            if (address.isNullOrBlank()) {
                ProgressDialogHelper.dismiss()
                onFailed()
            } else {
                addresses[file.path] = address
                uploadNext(files, index + 1, onReady)
            }
        }
    }

    /** [onDone] gets the address of the uploaded file, null when it failed. */
    private fun upload(file: FileItem, onDone: (String?) -> Unit) {
        fun finish(address: String?) = activity.runOnUiThread { if (!activity.isDestroyed) onDone(address) }
        if (file.type == FileType.VIDEO) {
            VimeoVideoUpload.uploadVideo(
                activity, Constant.quiz, Constant.quiz, file.path, object : VimeoVideoUpload.UploadCompletionListener {
                    override fun onUploadComplete(success: Boolean, iframe: String?, link: String?) =
                        finish(link.takeIf { success })

                    override fun onFailure(errorMessage: String?) = finish(null)
                })
        } else {
            aws.getPreSignedUrl(
                file.path, schoolId, Constant.quiz, activity,
                SharedPreference.getCountryId(activity) ?: 0, false, object : UploadCallback {
                    override fun onUploadSuccess(response: String?, isFileUploaded: String?) = finish(isFileUploaded)
                    override fun onUploadError(error: String?) = finish(null)
                })
        }
    }
}
