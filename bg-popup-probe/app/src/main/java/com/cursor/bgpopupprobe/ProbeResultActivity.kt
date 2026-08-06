package com.cursor.bgpopupprobe

import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.cursor.bgpopupprobe.databinding.ActivityProbeResultBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProbeResultActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SOURCE = "source"
        const val EXTRA_AT = "at"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        val binding = ActivityProbeResultBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val source = intent.getStringExtra(EXTRA_SOURCE) ?: "unknown"
        val at = intent.getLongExtra(EXTRA_AT, System.currentTimeMillis())
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(at))
        binding.resultDetail.text = buildString {
            appendLine("来源: $source")
            appendLine("时间: $time")
            appendLine("设备: ${OemBrand.label()}")
            appendLine("系统: Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}")
            appendLine()
            appendLine("若你看到本页，说明本次拉起路径在当前 ROM 上可用。")
            appendLine("请对照主页权限状态记录：通知 / 悬浮窗 / 厂商后台弹出 / 锁屏显示。")
        }
    }
}
