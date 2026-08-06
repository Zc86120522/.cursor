package com.cursor.bgpopupprobe

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService

class ProbeTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, ProbeResultActivity::class.java).apply {
            putExtra(ProbeResultActivity.EXTRA_SOURCE, "qs_tile_click")
            putExtra(ProbeResultActivity.EXTRA_AT, System.currentTimeMillis())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= 34) {
            val pi = PendingIntent.getActivity(
                this,
                4001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
