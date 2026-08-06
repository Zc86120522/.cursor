package com.cursor.bgpopupprobe

import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object OemBrand {
    private val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
    private val brand = Build.BRAND.orEmpty().lowercase()

    fun isXiaomi(): Boolean =
        listOf("xiaomi", "redmi", "poco").any { manufacturer.contains(it) || brand.contains(it) }

    fun isHuawei(): Boolean =
        listOf("huawei").any { manufacturer.contains(it) || brand.contains(it) }

    fun isHonor(): Boolean =
        listOf("honor").any { manufacturer.contains(it) || brand.contains(it) }

    fun isOppo(): Boolean =
        listOf("oppo", "realme", "oneplus").any { manufacturer.contains(it) || brand.contains(it) }

    fun isVivo(): Boolean =
        listOf("vivo", "iqoo").any { manufacturer.contains(it) || brand.contains(it) }

    fun label(): String = "${Build.MANUFACTURER}/${Build.BRAND} ${Build.MODEL}"
}

object OemPermissionChecker {

    fun checkXiaomiBgPopup(context: Context): ProbeStatus =
        checkAppOps(context, 10021)

    fun checkXiaomiLockShow(context: Context): ProbeStatus =
        checkAppOps(context, 10020)

    fun checkHuaweiBgPopup(context: Context): ProbeStatus {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val cls = Class.forName("com.huawei.android.app.AppOpsManagerEx")
            val method = cls.getDeclaredMethod(
                "checkHwOpNoThrow",
                AppOpsManager::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                String::class.java
            )
            val result = method.invoke(null, appOps, 100000, Process.myUid(), context.packageName) as Int
            if (result == AppOpsManager.MODE_ALLOWED) ProbeStatus.GRANTED else ProbeStatus.DENIED
        } catch (_: Throwable) {
            ProbeStatus.UNKNOWN
        }
    }

    fun checkVivoBgPopup(context: Context): ProbeStatus {
        return try {
            val uri = Uri.parse("content://com.vivo.permissionmanager.provider.permission/start_bg_activity")
            context.contentResolver.query(
                uri,
                null,
                "pkgname = ?",
                arrayOf(context.packageName),
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex("currentstate")
                    if (idx >= 0) {
                        return if (c.getInt(idx) == 0) ProbeStatus.GRANTED else ProbeStatus.DENIED
                    }
                }
            }
            ProbeStatus.UNKNOWN
        } catch (_: Throwable) {
            ProbeStatus.UNKNOWN
        }
    }

    private fun checkAppOps(context: Context, op: Int): ProbeStatus {
        return try {
            val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val method = ops.javaClass.getMethod(
                "checkOpNoThrow",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                String::class.java
            )
            val result = method.invoke(ops, op, Process.myUid(), context.packageName) as Int
            if (result == AppOpsManager.MODE_ALLOWED) ProbeStatus.GRANTED else ProbeStatus.DENIED
        } catch (_: Throwable) {
            ProbeStatus.UNKNOWN
        }
    }

    fun openAppDetails(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openXiaomiPermEditor(context: Context): Boolean {
        val intents = listOf(
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"
                )
                putExtra("extra_pkgname", context.packageName)
            },
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.AppPermissionsEditorActivity"
                )
                putExtra("extra_pkgname", context.packageName)
            }
        )
        return startFirstResolvable(context, intents)
    }

    fun openOppoSafeCenter(context: Context): Boolean {
        val intents = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.coloros.safecenter",
                    "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.oppo.safe",
                    "com.oppo.safe.permission.startup.StartupAppListActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.coloros.safecenter",
                    "com.coloros.safecenter.permission.floatwindow.FloatWindowListActivity"
                )
            )
        )
        return startFirstResolvable(context, intents)
    }

    fun openHuaweiStartup(context: Context): Boolean {
        val intents = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"
                )
            )
        )
        return startFirstResolvable(context, intents)
    }

    private fun startFirstResolvable(context: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                try {
                    context.startActivity(intent)
                    return true
                } catch (_: Throwable) {
                    // try next
                }
            }
        }
        openAppDetails(context)
        return false
    }
}

object StandardPermissionChecker {

    fun notificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun canDrawOverlays(context: Context): Boolean =
        Settings.canDrawOverlays(context)

    fun ignoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun canUseFullScreenIntent(context: Context): ProbeStatus {
        if (Build.VERSION.SDK_INT < 34) return ProbeStatus.GRANTED
        return try {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.canUseFullScreenIntent()) ProbeStatus.GRANTED else ProbeStatus.DENIED
        } catch (_: Throwable) {
            ProbeStatus.UNKNOWN
        }
    }

    fun canScheduleExactAlarms(context: Context): ProbeStatus {
        if (Build.VERSION.SDK_INT < 31) return ProbeStatus.GRANTED
        return try {
            val am = context.getSystemService(android.app.AlarmManager::class.java)
            if (am.canScheduleExactAlarms()) ProbeStatus.GRANTED else ProbeStatus.DENIED
        } catch (_: Throwable) {
            ProbeStatus.UNKNOWN
        }
    }

    fun pictureInPictureAllowed(context: Context): ProbeStatus {
        return try {
            val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= 29) {
                ops.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                ops.checkOpNoThrow(
                    AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                    Process.myUid(),
                    context.packageName
                )
            }
            if (mode == AppOpsManager.MODE_ALLOWED) ProbeStatus.GRANTED else ProbeStatus.DENIED
        } catch (_: Throwable) {
            ProbeStatus.UNKNOWN
        }
    }

    fun isLiveWallpaper(context: Context): Boolean {
        return try {
            val info = WallpaperManager.getInstance(context).wallpaperInfo
            info?.packageName == context.packageName
        } catch (_: Throwable) {
            false
        }
    }

    fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
