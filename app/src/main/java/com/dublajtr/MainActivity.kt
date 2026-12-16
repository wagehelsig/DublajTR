package com.dublajtr

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity

class MainActivity : Activity() {
    private val captureRequest = 4102
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = TextView(this).apply { text = "DublajTR"; textSize = 30f; gravity = Gravity.CENTER }
        val info = TextView(this).apply {
            text = "Yabancı videoları Türkçe dinleme projesi\n\nİlk sürüm: Android iç ses yakalama altyapısı. Çeviri ve Türkçe seslendirme sonraki aşamada eklenecek."
            textSize = 16f; gravity = Gravity.CENTER
        }
        val start = Button(this).apply {
            text = "Ses yakalamayı başlat"
            setOnClickListener {
                val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                @Suppress("DEPRECATION")
                startActivityForResult(manager.createScreenCaptureIntent(), captureRequest)
            }
        }
        val stop = Button(this).apply {
            text = "Durdur"
            setOnClickListener { stopService(Intent(this@MainActivity, AudioCaptureService::class.java)) }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(32, 48, 32, 48)
            addView(title); addView(info); addView(start); addView(stop)
        }
        setContentView(layout)
    }
    @Deprecated("Deprecated by Android API; kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == captureRequest && resultCode == RESULT_OK && data != null) {
            val service = Intent(this, AudioCaptureService::class.java).apply {
                putExtra("resultCode", resultCode); putExtra("projectionData", data)
            }
            startForegroundService(service)
        }
    }
}
