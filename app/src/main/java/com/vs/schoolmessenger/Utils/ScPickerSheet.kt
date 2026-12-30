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
 * A sheet with its own look passes a [layoutId] with the same view ids.
 */
abstract class ScPickerSheet(
    context: Context,
    layoutId: Int = R.layout.sc_picker_sheet
) : Dialog(localized(context), R.style.ScPickerSheet) {

    protected val locale: Locale = localeOf(context)

    protected val lblTop: TextView
    protected val lblBig: TextView
    protected val chips: FlexboxLayout

    init {
        setContentView(layoutId)
        lblTop = findViewById(R.id.lblPickerTop)
        lblBig = findViewById(R.id.lblPickerBig)
        chips = findViewById(R.id.flxPickerChips)
        findViewById<View>(R.id.btnPickerCancel).setOnClickListener { cancel() }
        findViewById<View>(R.id.btnPickerOk).setOnClickListener {
            if (!isReady()) return@setOnClickListener
            onOk()
            dismiss()
        }
    }

    protected abstract fun onOk()

    /** Asked when OK is tapped. On false the sheet stays open, and has told what is missing. */
    protected open fun isReady() = true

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
        /** The app's language with western digits, as the rest of the app shows dates. */
        fun localeOf(context: Context): Locale =
            Locale.forLanguageTag("${languageOf(context)}-u-nu-latn")

        private fun languageOf(context: Context): String = SharedPreference.getLanguage(context) ?: "en"

        private fun localized(context: Context): Context =
            ContextThemeWrapper(context, R.style.ScPickerSheet).apply {
                // without the digits setting: Android 7 finds no translated texts for a language tag that has it
                applyOverrideConfiguration(Configuration().apply { setLocale(Locale.forLanguageTag(languageOf(context))) })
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
