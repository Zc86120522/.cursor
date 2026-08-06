package com.cursor.bgpopupprobe

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object ProbeCatalog {

    fun build(context: Context, host: MainActivity): List<ProbeItem> {
        val items = mutableListOf<ProbeItem>()

        items += deviceInfoItem()
        items += notificationItem(context, host)
        items += overlayItem(context)
        items += fsiItem(context)
        items += exactAlarmItem(context)
        items += batteryItem(context)
        items += pipItem(context)
        items += wallpaperItem(context)
        items += oemBgPopupItem(context)
        items += oemLockShowItem(context)
        items += oemStartupItem(context)
        items += tryLaunchTipsItem()
        items += gradeLegendItem()

        return items
    }

    private fun deviceInfoItem(): ProbeItem {
        val detail = buildString {
            appendLine("厂商: ${OemBrand.label()}")
            appendLine("Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}")
            appendLine("指纹: ${Build.FINGERPRINT}")
        }.trim()
        return ProbeItem(
            id = "device",
            title = "设备信息",
            grade = "INFO",
            status = ProbeStatus.NA,
            detail = detail
        )
    }

    private fun notificationItem(context: Context, host: MainActivity): ProbeItem {
        val ok = StandardPermissionChecker.notificationsEnabled(context)
        return ProbeItem(
            id = "notification",
            title = "通知 POST_NOTIFICATIONS",
            grade = "A",
            status = if (ok) ProbeStatus.GRANTED else ProbeStatus.DENIED,
            detail = if (ok) "已允许发通知（推荐后台提醒路径）" else "未允许；后台提醒会失败",
            actionLabel = if (ok) "发一条测试通知" else "申请/去设置",
            action = {
                if (Build.VERSION.SDK_INT >= 33 &&
                    !StandardPermissionChecker.hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                ) {
                    host.requestNotificationsPermission()
                } else if (!ok) {
                    openNotificationSettings(context)
                } else {
                    ProbeActions.sendNormalNotification(context)
                }
            }
        )
    }

    private fun overlayItem(context: Context): ProbeItem {
        val ok = StandardPermissionChecker.canDrawOverlays(context)
        return ProbeItem(
            id = "overlay",
            title = "悬浮窗 SYSTEM_ALERT_WINDOW",
            grade = "A",
            status = if (ok) ProbeStatus.GRANTED else ProbeStatus.DENIED,
            detail = if (ok) {
                "已授权。Android 15+ 需先真正显示可见 overlay 再 startActivity"
            } else {
                "未授权。官方 BAL 豁免之一"
            },
            actionLabel = if (ok) "显示悬浮窗并试拉起" else "去开启悬浮窗",
            action = {
                if (!ok) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } else {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, OverlayProbeService::class.java)
                    )
                }
            }
        )
    }

    private fun fsiItem(context: Context): ProbeItem {
        val status = StandardPermissionChecker.canUseFullScreenIntent(context)
        return ProbeItem(
            id = "fsi",
            title = "全屏 Intent USE_FULL_SCREEN_INTENT",
            grade = "A/B",
            status = status,
            detail = when (status) {
                ProbeStatus.GRANTED -> "可用（锁屏/熄屏强提醒）"
                ProbeStatus.DENIED -> "不可用；API34+ 可能需特殊应用访问"
                else -> "未知"
            },
            actionLabel = if (status == ProbeStatus.DENIED) "去设置" else "发送全屏通知",
            action = {
                if (status == ProbeStatus.DENIED && Build.VERSION.SDK_INT >= 34) {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Throwable) {
                        OemPermissionChecker.openAppDetails(context)
                    }
                } else {
                    ProbeActions.sendFullScreenNotification(context)
                }
            }
        )
    }

    private fun exactAlarmItem(context: Context): ProbeItem {
        val status = StandardPermissionChecker.canScheduleExactAlarms(context)
        return ProbeItem(
            id = "exact_alarm",
            title = "精确闹钟 SCHEDULE_EXACT_ALARM",
            grade = "A",
            status = status,
            detail = "用于定时触发后台提醒",
            actionLabel = if (status == ProbeStatus.DENIED) "去设置" else "20秒后闹钟触发",
            action = {
                if (status == ProbeStatus.DENIED && Build.VERSION.SDK_INT >= 31) {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } else {
                    ProbeActions.scheduleExactAlarm(context, 20_000L)
                }
            }
        )
    }

    private fun batteryItem(context: Context): ProbeItem {
        val ok = StandardPermissionChecker.ignoringBatteryOptimizations(context)
        return ProbeItem(
            id = "battery",
            title = "忽略电池优化",
            grade = "A",
            status = if (ok) ProbeStatus.GRANTED else ProbeStatus.DENIED,
            detail = "减少后台被杀，间接保证提醒能发出",
            actionLabel = "去设置",
            action = {
                try {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: Throwable) {
                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            }
        )
    }

    private fun pipItem(context: Context): ProbeItem {
        val status = StandardPermissionChecker.pictureInPictureAllowed(context)
        return ProbeItem(
            id = "pip",
            title = "画中画 Picture-in-Picture",
            grade = "B",
            status = status,
            detail = "只能从前台进入；不能从冷后台主动弹设置任务",
            actionLabel = if (status == ProbeStatus.DENIED) "去画中画设置" else "打开 PiP 页",
            action = {
                if (status == ProbeStatus.DENIED) {
                    try {
                        val intent = Intent("android.settings.PICTURE_IN_PICTURE_SETTINGS").apply {
                            data = Uri.parse("package:${context.packageName}")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Throwable) {
                        OemPermissionChecker.openAppDetails(context)
                    }
                } else {
                    context.startActivity(
                        Intent(context, PipProbeActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        )
    }

    private fun wallpaperItem(context: Context): ProbeItem {
        val live = StandardPermissionChecker.isLiveWallpaper(context)
        return ProbeItem(
            id = "wallpaper",
            title = "动态壁纸（当前是否为本应用）",
            grade = "B/D",
            status = if (live) ProbeStatus.GRANTED else ProbeStatus.DENIED,
            detail = if (live) {
                "当前动态壁纸是本探针。可测壁纸进程下 startActivity 是否仍被拦"
            } else {
                "未设为本壁纸。新系统上壁纸拉 BAL 多已封堵；小米另有动态壁纸服务管控"
            },
            actionLabel = "打开壁纸预览",
            action = { ProbeActions.openLiveWallpaperPreview(context) }
        )
    }

    private fun oemBgPopupItem(context: Context): ProbeItem {
        val (status, how) = when {
            OemBrand.isXiaomi() -> OemPermissionChecker.checkXiaomiBgPopup(context) to "小米 AppOps 10021"
            OemBrand.isHuawei() || OemBrand.isHonor() ->
                OemPermissionChecker.checkHuaweiBgPopup(context) to "华为/荣耀 AppOpsEx 100000"
            OemBrand.isVivo() -> OemPermissionChecker.checkVivoBgPopup(context) to "vivo Provider"
            OemBrand.isOppo() -> {
                // No reliable API; weak proxy note
                ProbeStatus.UNKNOWN to "OPPO 无稳定公开检测（勿把悬浮窗当成后台弹出）"
            }
            else -> ProbeStatus.UNKNOWN to "非华米 OV，或无需 OEM 额外开关（以试拉起为准）"
        }
        return ProbeItem(
            id = "oem_bg_popup",
            title = "厂商「后台弹出界面/后台弹窗」",
            grade = "A",
            status = status,
            detail = how,
            actionLabel = "去厂商权限页",
            action = {
                when {
                    OemBrand.isXiaomi() -> OemPermissionChecker.openXiaomiPermEditor(context)
                    OemBrand.isOppo() -> OemPermissionChecker.openOppoSafeCenter(context)
                    OemBrand.isHuawei() || OemBrand.isHonor() -> {
                        if (!OemPermissionChecker.openHuaweiStartup(context)) {
                            OemPermissionChecker.openAppDetails(context)
                        }
                    }
                    else -> OemPermissionChecker.openAppDetails(context)
                }
            }
        )
    }

    private fun oemLockShowItem(context: Context): ProbeItem {
        return if (OemBrand.isXiaomi()) {
            val status = OemPermissionChecker.checkXiaomiLockShow(context)
            ProbeItem(
                id = "oem_lock_show",
                title = "小米「锁屏显示」",
                grade = "A",
                status = status,
                detail = "AppOps 10020；锁屏弹页常需与后台弹出一起开",
                actionLabel = "去权限页",
                action = { OemPermissionChecker.openXiaomiPermEditor(context) }
            )
        } else {
            ProbeItem(
                id = "oem_lock_show",
                title = "锁屏显示（厂商项）",
                grade = "A",
                status = ProbeStatus.UNKNOWN,
                detail = "非小米机：请在应用权限里查找锁屏显示/锁屏通知相关项；Activity 已声明 showWhenLocked",
                actionLabel = "应用详情",
                action = { OemPermissionChecker.openAppDetails(context) }
            )
        }
    }

    private fun oemStartupItem(context: Context): ProbeItem {
        return ProbeItem(
            id = "oem_startup",
            title = "自启动 / 关联启动 / 后台活动",
            grade = "A",
            status = ProbeStatus.UNKNOWN,
            detail = "无统一检测 API。华为/荣耀：应用启动管理手动开三项；小米/OPPO：自启动",
            actionLabel = "去启动管理/详情",
            action = {
                when {
                    OemBrand.isXiaomi() -> OemPermissionChecker.openXiaomiPermEditor(context)
                    OemBrand.isHuawei() || OemBrand.isHonor() ->
                        OemPermissionChecker.openHuaweiStartup(context)
                    OemBrand.isOppo() -> OemPermissionChecker.openOppoSafeCenter(context)
                    else -> OemPermissionChecker.openAppDetails(context)
                }
            }
        )
    }

    private fun tryLaunchTipsItem(): ProbeItem {
        return ProbeItem(
            id = "try_launch",
            title = "真机试拉起说明",
            grade = "TEST",
            status = ProbeStatus.NA,
            detail = "用顶部「5秒后试拉起」：按下后立即 Home。成功会打开「后台拉起成功」页。也可用通知/全屏 Intent/悬浮窗/闹钟对照。"
        )
    }

    private fun gradeLegendItem(): ProbeItem {
        return ProbeItem(
            id = "legend",
            title = "分级说明",
            grade = "INFO",
            status = ProbeStatus.NA,
            detail = "A=推荐落地 B=有业务再用 C=只保活不弹页 D=已封堵/高风险。本 APK 把 A/B 检测与试拉起编在一起，方便对照机型。"
        )
    }

    private fun openNotificationSettings(context: Context) {
        val intent = Intent().apply {
            when {
                Build.VERSION.SDK_INT >= 26 -> {
                    action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                else -> {
                    action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    data = Uri.parse("package:${context.packageName}")
                }
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

object ProbeActions {

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = context.getSystemService(android.app.NotificationManager::class.java)
            val channel = android.app.NotificationChannel(
                "probe_channel",
                context.getString(R.string.probe_channel_name),
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.probe_channel_desc)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun resultPendingIntent(context: Context, source: String): PendingIntent {
        val intent = Intent(context, ProbeResultActivity::class.java).apply {
            putExtra(ProbeResultActivity.EXTRA_SOURCE, source)
            putExtra(ProbeResultActivity.EXTRA_AT, System.currentTimeMillis())
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val options = if (Build.VERSION.SDK_INT >= 34) {
            android.app.ActivityOptions.makeBasic().apply {
                setPendingIntentCreatorBackgroundActivityStartMode(
                    android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
            }.toBundle()
        } else null
        return PendingIntent.getActivity(
            context,
            source.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            options
        )
    }

    fun sendNormalNotification(context: Context) {
        ensureChannel(context)
        val n = NotificationCompat.Builder(context, "probe_channel")
            .setSmallIcon(R.drawable.ic_probe)
            .setContentTitle("探针通知")
            .setContentText("点击测试 PendingIntent 拉起")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(resultPendingIntent(context, "notification_click"))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1001, n)
        toast(context, "已发送普通通知")
    }

    fun sendFullScreenNotification(context: Context) {
        ensureChannel(context)
        val pi = resultPendingIntent(context, "fullscreen_intent")
        val n = NotificationCompat.Builder(context, "probe_channel")
            .setSmallIcon(R.drawable.ic_probe)
            .setContentTitle("全屏 Intent 探针")
            .setContentText("熄屏时可能直接拉起；亮屏多为横幅")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1002, n)
        toast(context, "已发送全屏 Intent 通知（可灭屏测试）")
    }

    fun scheduleExactAlarm(context: Context, delayMs: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, ProbeAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            2001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val trigger = SystemClock.elapsedRealtime() + delayMs
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, pi)
            toast(context, "已设置 ${delayMs / 1000}s 后闹钟触发（请按 Home）")
        } catch (t: Throwable) {
            toast(context, "设置闹钟失败: ${t.message}")
        }
    }

    fun delayedDirectLaunch(context: Context, delayMs: Long = 5000L) {
        toast(context, "请立刻按 Home，${delayMs / 1000}s 后直接 startActivity")
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                val intent = Intent(context, ProbeResultActivity::class.java).apply {
                    putExtra(ProbeResultActivity.EXTRA_SOURCE, "delayed_direct_startActivity")
                    putExtra(ProbeResultActivity.EXTRA_AT, System.currentTimeMillis())
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (t: Throwable) {
                toast(context, "直接拉起失败(可能被 BAL/OEM 拦截): ${t.message}")
            }
        }, delayMs)
    }

    fun openLiveWallpaperPreview(context: Context) {
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(context, ProbeWallpaperService::class.java)
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            try {
                val intent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } catch (t: Throwable) {
                toast(context, "无法打开壁纸选择器: ${t.message}")
            }
        }
    }

    fun toast(context: Context, msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, msg, Toast.LENGTH_LONG).show()
        }
    }
}
