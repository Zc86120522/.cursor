package com.cursor.bgpopupprobe

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat

class OverlayProbeService : Service() {

    private var wm: WindowManager? = null
    private var view: LinearLayout? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ProbeActions.ensureChannel(this)
        val notification: Notification = NotificationCompat.Builder(this, "probe_channel")
            .setContentTitle("悬浮窗探针运行中")
            .setContentText("可见 overlay 后尝试拉起 Activity")
            .setSmallIcon(R.drawable.ic_probe)
            .setOngoing(true)
            .build()
        startForeground(3001, notification)

        showOverlay()
        // Android 15+: ensure visible overlay exists before startActivity
        Handler(Looper.getMainLooper()).postDelayed({
            tryLaunch()
        }, 800)
        return START_NOT_STICKY
    }

    private fun showOverlay() {
        if (view != null) return
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#E61F4B3A"))
            setPadding(28, 28, 28, 28)
            val title = TextView(context).apply {
                text = "探针悬浮窗（可见）"
                setTextColor(Color.WHITE)
                textSize = 16f
            }
            val btn = Button(context).apply {
                text = "点我拉起"
                setOnClickListener { tryLaunch() }
            }
            val close = Button(context).apply {
                text = "关闭"
                setOnClickListener { stopSelf() }
            }
            addView(title)
            addView(btn)
            addView(close)
        }
        val type = if (Build.VERSION.SDK_INT >= 26) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 24
            y = 180
        }
        wm?.addView(layout, params)
        view = layout
    }

    private fun tryLaunch() {
        try {
            startActivity(
                Intent(this, ProbeResultActivity::class.java).apply {
                    putExtra(ProbeResultActivity.EXTRA_SOURCE, "overlay_visible_then_startActivity")
                    putExtra(ProbeResultActivity.EXTRA_AT, System.currentTimeMillis())
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (t: Throwable) {
            ProbeActions.toast(this, "悬浮窗路径拉起失败: ${t.message}")
        }
    }

    override fun onDestroy() {
        view?.let {
            try {
                wm?.removeView(it)
            } catch (_: Throwable) {
            }
        }
        view = null
        super.onDestroy()
    }
}
