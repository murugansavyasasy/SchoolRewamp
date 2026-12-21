package com.vs.schoolmessenger.Utils

import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat

/**
 * Resolves colour resources from code without a hardcoded hex value (every colour lives in
 * res/values/colors.xml). Initialised once in MyApp.onCreate().
 */
object AppColors {
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    @ColorInt
    fun get(@ColorRes id: Int): Int = ContextCompat.getColor(appContext, id)
}
