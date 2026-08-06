package com.cursor.bgpopupprobe

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ProbeAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // Prefer notification path from alarm; also attempt direct launch for comparison.
        ProbeActions.sendFullScreenNotification(context)
        try {
            context.startActivity(
                Intent(context, ProbeResultActivity::class.java).apply {
                    putExtra(ProbeResultActivity.EXTRA_SOURCE, "exact_alarm_direct_startActivity")
                    putExtra(ProbeResultActivity.EXTRA_AT, System.currentTimeMillis())
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (t: Throwable) {
            ProbeActions.toast(context, "闹钟直接拉起失败，已发全屏通知: ${t.message}")
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        ProbeActions.sendNormalNotification(context)
    }
}
