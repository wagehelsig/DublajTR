package com.dublajtr

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioPlaybackCaptureConfiguration
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.util.Log
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.concurrent.thread

class AudioCaptureService : Service(), TextToSpeech.OnInitListener {
    private var projection: MediaProjection? = null
    @Volatile private var running = false
    private var recorder: AudioRecord? = null
    private var voskModel: Model? = null
    private var recognizer: Recognizer? = null
    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false
    private var lastSpoken = ""
    private val translators = mutableMapOf<String, Translator>()

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) tts?.language = Locale("tr", "TR")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotification()
        val code = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val data = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra("projectionData", Intent::class.java)
                   else intent?.getParcelableExtra("projectionData")
        if (code != Activity.RESULT_OK || data == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(code, data)
            startCapture()
        } catch (e: Exception) {
            Log.e("DublajTR", "Projection initialization failed", e)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun createNotification() {
        val channelId = "dublajtr_capture"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "DublajTR Türkçe dublaj", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("DublajTR çalışıyor")
            .setContentText("Uygun medya sesi dinleniyor ve Türkçe seslendiriliyor.")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(7, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(7, notification)
    }

    private fun copyAssetFolder(assetPath: String, destination: File) {
        val entries = assets.list(assetPath) ?: emptyArray()
        if (entries.isEmpty()) {
            destination.parentFile?.mkdirs()
            assets.open(assetPath).use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
            return
        }
        destination.mkdirs()
        for (entry in entries) copyAssetFolder("$assetPath/$entry", File(destination, entry))
    }

    private fun startCapture() {
        val p = projection ?: return
        thread(name = "DublajTR-Recognizer") {
            try {
                val modelDir = File(filesDir, "vosk-model")
                if (!File(modelDir, "am/final.mdl").exists()) copyAssetFolder("vosk-model", modelDir)
                voskModel = Model(modelDir.absolutePath)
                recognizer = Recognizer(voskModel, 16000.0f)
                val minBytes = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                if (minBytes <= 0) throw IllegalStateException("AudioRecord buffer size unavailable")
                val config = AudioPlaybackCaptureConfiguration.Builder(p)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_GAME)
                    .build()
                val format = AudioFormat.Builder().setSampleRate(16000)
                    .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
                val audio = AudioRecord.Builder().setAudioFormat(format)
                    .setBufferSizeInBytes(minBytes * 2)
                    .setAudioPlaybackCaptureConfig(config).build()
                recorder = audio
                running = true
                audio.startRecording()
                val shorts = ShortArray(minBytes / 2)
                val bytes = ByteArray(shorts.size * 2)
                while (running) {
                    val count = audio.read(shorts, 0, shorts.size)
                    if (count > 0) {
                        for (i in 0 until count) {
                            val value = shorts[i].toInt()
                            bytes[i * 2] = (value and 0xff).toByte()
                            bytes[i * 2 + 1] = ((value shr 8) and 0xff).toByte()
                        }
                        if (recognizer?.acceptWaveForm(bytes, count * 2) == true) {
                            val phrase = JSONObject(recognizer?.result ?: "{}").optString("text").trim()
                            if (phrase.length > 2 && phrase != lastSpoken) {
                                lastSpoken = phrase
                                translateAndSpeak(phrase)
                            }
                        }
                    } else if (count < 0) {
                        Log.e("DublajTR", "AudioRecord read error: $count")
                        break
                    }
                }
            } catch (e: Exception) {
                Log.e("DublajTR", "Speech pipeline failed", e)
                stopSelf()
            }
        }
    }

    private fun translateAndSpeak(text: String) {
        LanguageIdentification.getClient().identifyLanguage(text)
            .addOnSuccessListener { languageTag ->
                val source = if (languageTag == "und") TranslateLanguage.ENGLISH
                    else TranslateLanguage.fromLanguageTag(languageTag) ?: TranslateLanguage.ENGLISH
                if (source == TranslateLanguage.TURKISH) return@addOnSuccessListener
                val translator = translators.getOrPut(source) {
                    val options = TranslatorOptions.Builder().setSourceLanguage(source)
                        .setTargetLanguage(TranslateLanguage.TURKISH).build()
                    Translation.getClient(options)
                }
                translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
                    .addOnSuccessListener {
                        translator.translate(text).addOnSuccessListener { translated ->
                            if (translated.isNotBlank() && ttsReady) {
                                tts?.speak(translated, TextToSpeech.QUEUE_FLUSH, null, "dublaj-" + System.currentTimeMillis())
                            }
                        }.addOnFailureListener { Log.e("DublajTR", "Translation failed", it) }
                    }.addOnFailureListener { Log.e("DublajTR", "Translation model download failed", it) }
            }.addOnFailureListener { Log.e("DublajTR", "Language identification failed", it) }
    }

    override fun onDestroy() {
        running = false
        try { recorder?.stop() } catch (_: Exception) {}
        recorder?.release()
        recorder = null
        try { recognizer?.close() } catch (_: Exception) {}
        recognizer = null
        try { voskModel?.close() } catch (_: Exception) {}
        voskModel = null
        translators.values.forEach { try { it.close() } catch (_: Exception) {} }
        translators.clear()
        tts?.stop()
        tts?.shutdown()
        tts = null
        projection?.stop()
        projection = null
        super.onDestroy()
    }
}
