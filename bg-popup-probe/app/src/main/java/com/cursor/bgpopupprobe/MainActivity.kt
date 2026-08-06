package com.cursor.bgpopupprobe

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cursor.bgpopupprobe.databinding.ActivityMainBinding
import com.cursor.bgpopupprobe.databinding.ItemProbeBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val adapter = ProbeAdapter()

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            refresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ProbeActions.ensureChannel(this)

        binding.probeList.layoutManager = LinearLayoutManager(this)
        binding.probeList.adapter = adapter

        binding.btnRefresh.setOnClickListener { refresh() }
        binding.btnShare.setOnClickListener { shareReport() }
        binding.btnDelayLaunch.setOnClickListener { ProbeActions.delayedDirectLaunch(this) }
        binding.btnNotify.setOnClickListener { ProbeActions.sendNormalNotification(this) }
        binding.btnFsi.setOnClickListener { ProbeActions.sendFullScreenNotification(this) }
        binding.btnOverlay.setOnClickListener {
            if (StandardPermissionChecker.canDrawOverlays(this)) {
                androidx.core.content.ContextCompat.startForegroundService(
                    this,
                    Intent(this, OverlayProbeService::class.java)
                )
            } else {
                startActivity(
                    Intent(
                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:$packageName")
                    )
                )
            }
        }
        binding.btnPip.setOnClickListener {
            startActivity(Intent(this, PipProbeActivity::class.java))
        }
        binding.btnWallpaper.setOnClickListener { ProbeActions.openLiveWallpaperPreview(this) }
        binding.btnAlarm.setOnClickListener { ProbeActions.scheduleExactAlarm(this, 20_000L) }

        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    fun requestNotificationsPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun refresh() {
        binding.deviceSummary.text =
            "${OemBrand.label()}\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        adapter.submit(ProbeCatalog.build(this, this))
    }

    private fun shareReport() {
        val report = buildString {
            appendLine("后台弹窗探针报告")
            appendLine("time=${System.currentTimeMillis()}")
            appendLine(binding.deviceSummary.text)
            appendLine("---")
            adapter.currentItems().forEach { item ->
                appendLine("[${item.grade}] ${item.title} => ${item.status}")
                appendLine(item.detail)
                appendLine()
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "后台弹窗探针报告")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        startActivity(Intent.createChooser(intent, "导出报告"))
    }
}

class ProbeAdapter : RecyclerView.Adapter<ProbeAdapter.VH>() {
    private val items = mutableListOf<ProbeItem>()

    fun submit(data: List<ProbeItem>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    fun currentItems(): List<ProbeItem> = items.toList()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemProbeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    class VH(private val binding: ItemProbeBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ProbeItem) {
            binding.itemTitle.text = "[${item.grade}] ${item.title}"
            binding.itemDetail.text = item.detail
            binding.itemStatus.text = when (item.status) {
                ProbeStatus.GRANTED -> "允许"
                ProbeStatus.DENIED -> "拒绝"
                ProbeStatus.UNKNOWN -> "未知"
                ProbeStatus.NA -> "—"
            }
            val color = when (item.status) {
                ProbeStatus.GRANTED -> Color.parseColor("#1B7F4E")
                ProbeStatus.DENIED -> Color.parseColor("#B42318")
                ProbeStatus.UNKNOWN -> Color.parseColor("#B86E00")
                ProbeStatus.NA -> Color.parseColor("#667085")
            }
            binding.itemStatus.setTextColor(color)
            binding.itemAction.isVisible = item.action != null
            binding.itemAction.text = item.actionLabel ?: "操作"
            binding.itemAction.setOnClickListener { item.action?.invoke() }
        }
    }
}
