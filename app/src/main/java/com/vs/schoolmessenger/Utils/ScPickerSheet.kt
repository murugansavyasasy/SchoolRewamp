package com.vs.schoolmessenger.Utils

import android.app.Dialog
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.text.TextUtils
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import com.google.android.flexbox.FlexboxLayout
import com.vs.schoolmessenger.R
import java.util.Calendar
import java.util.Locale

/**
 * Bottom sheet shared by every date and time picker: a small and a big heading, the picker itself, Cancel / OK.
 * Many screens switch to English while a picker is open, so the language is read from the app's settings.
 * Cancel, Back and a tap outside all end in the cancel listener, as with Android's own pickers.
 */
abstract class ScPickerSheet(context: Context) : Dialog(localized(context), R.style.ScPickerSheet) {

    /** The app's language with western digits, as the rest of the app shows dates. */
    protected val locale: Locale = localeOf(context)

    protected val lblTop: TextView
    protected val lblBig: TextView
    protected val chips: FlexboxLayout

    init {
        setContentView(R.layout.sc_picker_sheet)
        lblTop = findViewById(R.id.lblPickerTop)
        lblBig = findViewById(R.id.lblPickerBig)
        chips = findViewById(R.id.flxPickerChips)
        findViewById<View>(R.id.btnPickerCancel).setOnClickListener { cancel() }
        findViewById<View>(R.id.btnPickerOk).setOnClickListener {
            onOk()
            dismiss()
        }
    }

    protected abstract fun onOk()

    protected fun setBody(view: View) {
        findViewById<FrameLayout>(R.id.frmPickerBody).addView(view)
    }

    protected fun hideHeading() {
        findViewById<View>(R.id.lnrPickerHeading).visibility = View.GONE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setCanceledOnTouchOutside(true)
        window?.apply {
            setGravity(Gravity.BOTTOM)
            // full width on phones, a centred sheet on tablets
            val screen = context.resources.displayMetrics.widthPixels
            val widest = context.resources.getDimensionPixelSize(R.dimen.sc_picker_max_w)
            setLayout(minOf(screen, widest), ViewGroup.LayoutParams.WRAP_CONTENT)
            decorView.setPadding(0, 0, 0, 0)
            decorView.layoutDirection = TextUtils.getLayoutDirectionFromLocale(locale)
        }
    }

    companion object {
        private fun localeOf(context: Context): Locale =
            Locale.forLanguageTag("${SharedPreference.getLanguage(context) ?: "en"}-u-nu-latn")

        private fun localized(context: Context): Context =
            ContextThemeWrapper(context, R.style.ScPickerSheet).apply {
                applyOverrideConfiguration(Configuration().apply { setLocale(localeOf(context)) })
            }

        /** Start of the day [millis] falls on. */
        fun day(millis: Long): Calendar = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
}
