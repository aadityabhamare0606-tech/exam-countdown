package com.lakshya.exam.reminder

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Some phone makers stop apps in the background, so reminders come late or never.
 * We only show a fix on those brands, and open their own "Auto-start" screen.
 */
object BrandFix {
    private val SCREENS: Map<String, List<Pair<String, String>>> = mapOf(
        "xiaomi" to listOf("com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        "oppo" to listOf(
            "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            "com.coloros.safecenter" to "com.coloros.safecenter.startupapp.StartupAppListActivity",
            "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
        ),
        "vivo" to listOf(
            "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager",
        ),
        "huawei" to listOf(
            "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            "com.hihonor.systemmanager" to "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        ),
        "oneplus" to listOf("com.oneplus.security" to "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"),
        "asus" to listOf("com.asus.mobilemanager" to "com.asus.mobilemanager.autostart.AutoStartActivity"),
    )

    /** Brand name to show, or null if this phone doesn't need the fix. */
    fun brand(): String? {
        val m = (Build.MANUFACTURER + " " + Build.BRAND).lowercase()
        return when {
            "xiaomi" in m || "redmi" in m || "poco" in m -> "Xiaomi"
            "realme" in m -> "realme"
            "oppo" in m -> "OPPO"
            "vivo" in m || "iqoo" in m -> "vivo"
            "huawei" in m || "honor" in m -> "Huawei"
            "oneplus" in m -> "OnePlus"
            "asus" in m -> "Asus"
            else -> null
        }
    }

    private fun key(b: String) = when (b) { "Xiaomi" -> "xiaomi"; "realme", "OPPO" -> "oppo"; "vivo" -> "vivo"; "Huawei" -> "huawei"; "OnePlus" -> "oneplus"; else -> "asus" }

    fun done(ctx: Context) = ctx.getSharedPreferences("lakshya", Context.MODE_PRIVATE).getBoolean("brandfix", false)

    fun open(ctx: Context) {
        ctx.getSharedPreferences("lakshya", Context.MODE_PRIVATE).edit().putBoolean("brandfix", true).apply()
        val b = brand() ?: return
        for ((p, a) in SCREENS[key(b)].orEmpty()) {
            if (runCatching { ctx.startActivity(Intent().setClassName(p, a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
        }
        runCatching {
            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
