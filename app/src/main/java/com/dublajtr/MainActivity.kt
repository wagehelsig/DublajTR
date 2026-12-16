package com.dublajtr

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val captureRequest = 4102
    private val audioPermissionRequest = 4103
    private lateinit var status: TextView
    private lateinit var start: Button
    private lateinit var stop: Button

    private val bg = Color.rgb(9, 16, 31)
    private val panel = Color.rgb(19, 30, 51)
    private val accent = Color.rgb(54, 211, 181)
    private val muted = Color.rgb(157, 174, 198)
    private val white = Color.rgb(241, 247, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(22), dp(22), dp(22), dp(18))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val mark = TextView(this).apply {
            text = "◖))"
            textSize = 22f
            setTextColor(bg)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(accent, 16)
        }
        brandRow.addView(mark, LinearParams(54, 54))
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
            addView(label("DublajTR", 23f, white, true))
            addView(label("CANLI ÇEVİRİ ASİSTANI", 10f, muted, true))
        }
        brandRow.addView(brandText, LinearLayout.LayoutParams(0, -2, 1f))
        brandRow.addView(label("BETA", 11f, accent, true).apply {
            setPadding(dp(12), dp(7), dp(12), dp(7))
            background = rounded(Color.rgb(22, 65, 66), 30)
        })
        content.addView(brandRow)
        content.addView(space(28))

        content.addView(label("Videoları kendi dilinde dinle.", 27f, white, true))
        content.addView(space(7))
        content.addView(label("Yabancı konuşmayı yakalar, Türkçeye çevirir ve seslendirir.", 14f, muted))
        content.addView(space(22))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(19), dp(19), dp(19), dp(19))
            background = rounded(panel, 22)
        }
        hero.addView(label("ÇEVİRİ AKIŞI", 11f, accent, true))
        hero.addView(space(17))
        val flow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        flow.addView(flowChip("EN", "Kaynak"))
        flow.addView(label("  →  ", 19f, muted, true))
        flow.addView(flowChip("TR", "Seslendirme"))
        hero.addView(flow)
        hero.addView(space(17))
        hero.addView(label("Şu anki sürüm: İngilizce → Türkçe", 13f, white, true))
        hero.addView(space(5))
        hero.addView(label("İlk kullanımda çeviri modeli internet üzerinden indirilir.", 12f, muted))
        content.addView(hero)
        content.addView(space(20))

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(15), dp(17), dp(15))
            background = rounded(Color.rgb(14, 24, 42), 18)
        }
        statusCard.addView(label("DURUM", 10f, muted, true))
        status = label("●  Hazır · Başlatmanı bekliyor", 14f, white, true)
        statusCard.addView(space(7))
        statusCard.addView(status)
        content.addView(statusCard)
        content.addView(space(18))

        start = Button(this).apply {
            text = "  ▶   Türkçe dublajı başlat"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(bg)
            background = rounded(accent, 16)
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setOnClickListener { requestCapturePermission() }
        }
        content.addView(start, LinearParams(-1, 58))
        content.addView(space(10))
        stop = Button(this).apply {
            text = "Durdur"
            isAllCaps = false
            textSize = 14f
            setTextColor(white)
            background = rounded(Color.rgb(38, 51, 72), 16)
            setOnClickListener {
                stopService(Intent(this@MainActivity, AudioCaptureService::class.java))
                status.text = "●  Durduruldu"
                start.isEnabled = true
            }
        }
        content.addView(stop, LinearParams(-1, 50))
        content.addView(space(24))

        val note = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = rounded(panel, 18)
        }
        note.addView(label("NASIL KULLANILIR?", 11f, accent, true))
        note.addView(space(8))
        note.addView(label("1. Başlat'a dokun ve ekran sesi paylaşımına izin ver.\n2. YouTube veya başka bir medya uygulamasında video oynat.\n3. DublajTR uygun sesi algıladığında Türkçe konuşmayı başlatır.", 13f, white))
        content.addView(note)
        content.addView(space(18))
        content.addView(label("DublajTR Studio  ·  Sürüm 0.3.0", 11f, muted).apply { gravity = Gravity.CENTER })
        content.addView(space(12))

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun flowChip(code: String, caption: String): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(15), dp(10), dp(15), dp(10))
            background = rounded(Color.rgb(29, 47, 68), 14)
            addView(label(code, 19f, accent, true))
            addView(label(caption, 10f, muted))
        }
        return box
    }

    private fun label(textValue: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = textValue
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun LinearParams(width: Int, height: Int) = LinearLayout.LayoutParams(width, dp(height))

    private fun requestCapturePermission() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), audioPermissionRequest)
        } else requestProjection()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == audioPermissionRequest && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) requestProjection()
    }

    private fun requestProjection() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        @Suppress("DEPRECATION")
        startActivityForResult(manager.createScreenCaptureIntent(), captureRequest)
    }

    @Deprecated("Deprecated by Android API; kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == captureRequest && resultCode == RESULT_OK && data != null) {
            val service = Intent(this, AudioCaptureService::class.java).apply {
                putExtra("resultCode", resultCode)
                putExtra("projectionData", data)
            }
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
            status.text = "●  Çalışıyor · Medya sesi dinleniyor"
            start.isEnabled = false
        }
    }
}
