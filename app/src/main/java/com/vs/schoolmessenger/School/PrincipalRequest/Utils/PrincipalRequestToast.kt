package com.vs.schoolmessenger.School.PrincipalRequest.Utils

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import com.vs.schoolmessenger.R

// Dark toast of the design (bottom, 16dp side margins, ~2.6 s). The message is the API "message".
object PrincipalRequestToast {

    private const val TAG = "principal_request_toast"
    private const val SHOW_MS = 2600L

    fun show(activity: Activity, message: String?) {
        if (message.isNullOrBlank() || activity.isFinishing) return
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        root.findViewWithTag<View>(TAG)?.let { root.removeView(it) }

        val view = LayoutInflater.from(activity).inflate(R.layout.layout_principal_request_toast, root, false)
        view.tag = TAG
        view.findViewById<TextView>(R.id.lblToast).text = message
        val side = PrincipalRequestStyle.dp(activity, 16f)
        val params = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        ).apply { setMargins(side, 0, side, PrincipalRequestStyle.dp(activity, 24f) + bottomInset(root)) }
        root.addView(view, params)
        view.alpha = 0f
        view.animate().alpha(1f).setDuration(150).start()

        Handler(Looper.getMainLooper()).postDelayed({
            view.animate().alpha(0f).setDuration(150).withEndAction { root.removeView(view) }.start()
        }, SHOW_MS)
    }

    // Keep it above the navigation bar (screens draw edge to edge)
    private fun bottomInset(root: View): Int {
        val insets = androidx.core.view.ViewCompat.getRootWindowInsets(root) ?: return 0
        return insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()).bottom
    }
}
