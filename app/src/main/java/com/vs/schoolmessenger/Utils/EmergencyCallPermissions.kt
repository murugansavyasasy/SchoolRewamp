package com.vs.schoolmessenger.Utils

import android.app.Activity
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log

// The settings that let an emergency voice announcement open the call screen by itself.
// Used by the dashboard prompts (BaseActivity) and the Settings tab entry.
object EmergencyCallPermissions {

    private const val TAG = "EmergencyCallPermissions"

    // Full screen intent: opens the call screen when the phone is locked or idle.
    // Granted automatically below Android 14; off by default on 14+.
    fun isFullScreenIntentAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        return context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    }

    // Display over other apps: opens the call screen while the phone is in use
    fun isOverlayAllowed(context: Context): Boolean = Settings.canDrawOverlays(context)

    // Not battery optimized: the phone does not delay or freeze the app's FCM messages
    fun isBatteryUnrestricted(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    // The settings we can read. Autostart / lock screen pop-ups are phone-maker settings
    // that apps cannot read, so they are not part of this check.
    fun isAllAllowed(context: Context): Boolean =
        isFullScreenIntentAllowed(context) && isOverlayAllowed(context) &&
                isBatteryUnrestricted(context)

    fun openFullScreenIntentSettings(activity: Activity) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                activity.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:${activity.packageName}")
                    )
                )
                return
            }
        } catch (_: ActivityNotFoundException) {
        }
        activity.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
        )
    }

    fun openOverlaySettings(activity: Activity) {
        try {
            activity.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${activity.packageName}")
                )
            )
        } catch (e: ActivityNotFoundException) {
            activity.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
        }
    }

    // Opens the system battery optimization list (the user picks the app and chooses
    // "Don't optimize"). The one-tap REQUEST_IGNORE_BATTERY_OPTIMIZATIONS dialog is not used:
    // Google Play only allows that permission for a few app types.
    fun openBatterySettings(activity: Activity) {
        if (!startFirst(activity, listOf(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)))) {
            openAppDetails(activity)
        }
    }

    // ---- Phone-maker (OEM) settings: Xiaomi, Oppo/Realme, Vivo/iQOO, Huawei/Honor ----

    private val manufacturer get() = Build.MANUFACTURER.lowercase()

    private fun isXiaomi() = manufacturer in listOf("xiaomi", "redmi", "poco")
    private fun isOppo() = manufacturer in listOf("oppo", "realme", "oneplus")
    private fun isVivo() = manufacturer in listOf("vivo", "iqoo")
    private fun isHuawei() = manufacturer in listOf("huawei", "honor")

    // These phones stop closed apps from receiving messages unless Autostart is on
    fun isAutostartSettingNeeded(): Boolean = isXiaomi() || isOppo() || isVivo() || isHuawei()

    // Xiaomi and Vivo keep "Show on lock screen" / background pop-ups in a separate screen
    fun isLockScreenPopupSettingNeeded(): Boolean = isXiaomi() || isVivo()

    fun openAutostartSettings(activity: Activity) {
        val intents = when {
            isXiaomi() -> listOf(
                component("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
            )

            isOppo() -> listOf(
                component("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                component("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                component("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")
            )

            isVivo() -> listOf(
                component("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
                component("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
                component("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")
            )

            isHuawei() -> listOf(
                component("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                component("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")
            )

            else -> emptyList()
        }
        if (!startFirst(activity, intents)) {
            openAppDetails(activity)
        }
    }

    fun openLockScreenPopupSettings(activity: Activity) {
        val intents = when {
            isXiaomi() -> listOf(
                Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                    setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                    putExtra("extra_pkgname", activity.packageName)
                },
                Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                    setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.AppPermissionsEditorActivity")
                    putExtra("extra_pkgname", activity.packageName)
                }
            )

            isVivo() -> listOf(
                component("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity")
                    .putExtra("packagename", activity.packageName)
            )

            else -> emptyList()
        }
        if (!startFirst(activity, intents)) {
            openAppDetails(activity)
        }
    }

    private fun component(pkg: String, cls: String) =
        Intent().setComponent(ComponentName(pkg, cls))

    // Phone-maker screens move between OS versions, so try each known one in turn
    private fun startFirst(activity: Activity, intents: List<Intent>): Boolean {
        for (intent in intents) {
            try {
                activity.startActivity(intent)
                return true
            } catch (e: Exception) {
                // ActivityNotFoundException or SecurityException (screen not exported)
                Log.d(TAG, "Settings screen not available: ${intent.component ?: intent.action}")
            }
        }
        return false
    }

    private fun openAppDetails(activity: Activity) {
        activity.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${activity.packageName}")
            )
        )
    }
}
