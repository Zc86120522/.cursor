package com.cursor.bgpopupprobe

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

class ProbeWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = ProbeEngine()

    private inner class ProbeEngine : Engine() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
        }
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) handler.postDelayed(this, 1000L)
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                handler.post(drawRunnable)
                // Probe: can wallpaper engine start activity on this ROM?
                handler.postDelayed({
                    if (!this.visible) return@postDelayed
                    try {
                        val intent = android.content.Intent(
                            this@ProbeWallpaperService,
                            ProbeResultActivity::class.java
                        ).apply {
                            putExtra(ProbeResultActivity.EXTRA_SOURCE, "wallpaper_engine_startActivity")
                            putExtra(ProbeResultActivity.EXTRA_AT, System.currentTimeMillis())
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                    } catch (t: Throwable) {
                        ProbeActions.toast(
                            this@ProbeWallpaperService,
                            "壁纸引擎拉起失败(预期多机型会失败): ${t.message}"
                        )
                    }
                }, 2500L)
            } else {
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            visible = false
            handler.removeCallbacks(drawRunnable)
            super.onSurfaceDestroyed(holder)
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                canvas?.drawColor(Color.parseColor("#1F4B3A"))
                canvas?.drawText("后台弹窗探针壁纸", 80f, 240f, paint)
                canvas?.drawText("可见时会尝试 startActivity", 80f, 320f, paint)
            } catch (_: Throwable) {
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Throwable) {
                    }
                }
            }
        }
    }
}
