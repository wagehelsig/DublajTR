package com.dublajtr

import android.app.*
import android.content.Intent
import android.media.*
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import kotlin.concurrent.thread

class AudioCaptureService : Service() {
    private var projection: MediaProjection? = null
    @Volatile private var running = false
    private var recorder: AudioRecord? = null
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotification()
        val code = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra("projectionData", Intent::class.java)
                   else @Suppress("DEPRECATION") intent?.getParcelableExtra("projectionData")
        if (code != Activity.RESULT_OK || data == null) { stopSelf(); return START_NOT_STICKY }
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = manager.getMediaProjection(code, data)
        startCapture()
        return START_NOT_STICKY
    }

    private fun createNotification() {
        val channelId = "dublajtr_capture"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "DublajTR ses yakalama", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("DublajTR çalışıyor")
            .setContentText("Medya sesi yakalama etkin. Durdurmak için uygulamayı açın.")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        startForeground(7, notification)
    }

    private fun startCapture() {
        val p = projection ?: return
        val min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) { stopSelf(); return }
        val config = AudioPlaybackCaptureConfiguration.Builder(p)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .build()
        val format = AudioFormat.Builder().setSampleRate(16000)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
        recorder = AudioRecord.Builder().setAudioFormat(format)
            .setBufferSizeInBytes(min * 2).setAudioPlaybackCaptureConfig(config).build()
        running = true
        thread(name = "DublajTR-AudioCapture") {
            val buffer = ShortArray(min)
            try {
                recorder?.startRecording()
                while (running) {
                    val count = recorder?.read(buffer, 0, buffer.size) ?: 0
                    if (count < 0) break
                }
            } catch (e: Exception) { Log.e("DublajTR", "Audio capture failed", e) }
            stopSelf()
        }
    }

    override fun onDestroy() {
        running = false
        try { recorder?.stop() } catch (_: Exception) {}
        recorder?.release(); recorder = null
        projection?.stop(); projection = null
        super.onDestroy()
    }
}
