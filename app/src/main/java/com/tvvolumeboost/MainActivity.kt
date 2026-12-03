package com.tvvolumeboost

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.media.audiofx.LoudnessEnhancer
import android.os.Bundle
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private var enhancer: LoudnessEnhancer? = null
    private lateinit var status: TextView
    private lateinit var amount: TextView
    private lateinit var slider: SeekBar
    private var enabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.keepScreenOn = true
        createNotificationChannel()
        requestNotificationPermissionIfNeeded()
        buildUi()
    }


    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Volume booster",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Status notifications for TV Volume Boost"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_NOTIFICATIONS
            )
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36, 24, 36, 24)
            setBackgroundColor(0xFF101827.toInt())
        }

        val heading = TextView(this).apply {
            text = "TV SOUND BOOST"
            textSize = 30f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        root.addView(heading, matchWrap())

        status = TextView(this).apply {
            text = "Effect is OFF"
            textSize = 18f
            setTextColor(0xFFB9C7D8.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 8)
        }
        root.addView(status, matchWrap())

        amount = TextView(this).apply {
            text = "Boost: 0 dB"
            textSize = 24f
            setTextColor(0xFF67C7FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 8)
        }
        root.addView(amount, matchWrap())

        slider = SeekBar(this).apply {
            max = MAX_GAIN_MB
            progress = 0
            isEnabled = false
            contentDescription = "Boost amount"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    amount.text = "Boost: %.1f dB".format(progress / 100f)
                    applyGain(progress)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        root.addView(slider, LinearLayout.LayoutParams(520, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 12
            bottomMargin = 20
        })

        val toggle = Button(this).apply {
            text = "ENABLE BOOST"
            textSize = 18f
            setOnClickListener { toggleEffect() }
        }
        root.addView(toggle, LinearLayout.LayoutParams(360, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 8
        })

        val note = TextView(this).apply {
            text = "Works only if your TV box supports global audio effects. Raise slowly to avoid distortion."
            textSize = 14f
            setTextColor(0xFFB9C7D8.toInt())
            gravity = Gravity.CENTER
            setPadding(12, 22, 12, 0)
        }
        root.addView(note, matchWrap())

        setContentView(root)
        toggle.requestFocus()
    }

    private fun toggleEffect() {
        if (enabled) {
            disableEffect()
            return
        }
        try {
            // Session 0 requests an effect on the global output mix. Device firmware may reject it.
            enhancer = LoudnessEnhancer(0).apply {
                setTargetGain(slider.progress)
                enabled = true
            }
            enabled = true
            slider.isEnabled = true
            status.text = "Effect is ON"
            (status.parent as? View)?.announceForAccessibility("Volume boost enabled")
        } catch (e: Exception) {
            enhancer = null
            enabled = false
            status.text = "Not supported by this TV box"
            Toast.makeText(this, "Global audio boost is unavailable on this device.", Toast.LENGTH_LONG).show()
        }
    }

    private fun applyGain(gainMb: Int) {
        try {
            enhancer?.setTargetGain(gainMb)
        } catch (_: Exception) {
            status.text = "Audio effect stopped or unsupported"
        }
    }

    private fun disableEffect() {
        try {
            enhancer?.enabled = false
            enhancer?.release()
        } catch (_: Exception) {
        }
        enhancer = null
        enabled = false
        slider.isEnabled = false
        status.text = "Effect is OFF"
    }

    // Do not release the global effect in onStop(): users need it to remain active
    // while switching to YouTube or another media app. Android may still kill the
    // process under memory pressure; a foreground service is a future hardening step.
    override fun onDestroy() {
        disableEffect()
        super.onDestroy()
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    companion object {
        // 600 millibels = 6 dB. Kept conservative to reduce clipping risk.
        private const val MAX_GAIN_MB = 600
        private const val NOTIFICATION_CHANNEL_ID = "volume_boost_status"
        private const val REQUEST_NOTIFICATIONS = 4101
    }
}
