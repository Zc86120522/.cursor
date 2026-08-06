package com.cursor.bgpopupprobe

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.appcompat.app.AppCompatActivity
import com.cursor.bgpopupprobe.databinding.ActivityPipProbeBinding

class PipProbeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPipProbeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPipProbeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (Build.VERSION.SDK_INT >= 31) {
            setPictureInPictureParams(buildParams(autoEnter = true))
        }

        binding.btnEnterPip.setOnClickListener {
            if (Build.VERSION.SDK_INT >= 26) {
                enterPictureInPictureMode(buildParams(autoEnter = false))
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT in 26..30) {
            enterPictureInPictureMode(buildParams(autoEnter = false))
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    }

    private fun buildParams(autoEnter: Boolean): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= 31) {
            builder.setAutoEnterEnabled(autoEnter)
        }
        return builder.build()
    }
}
