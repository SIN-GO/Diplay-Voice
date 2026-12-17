package com.shilapi.xcertplay

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService

/** One explicitly started session. Never restart on boot or after process death. */
class VoiceWakeService : Service(), RecognitionListener {
    private val handler = Handler(Looper.getMainLooper())
    private val notifications by lazy { getSystemService(NotificationManager::class.java)!! }
    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var speech: SpeechService? = null
    private var active = false
    private val home get() = Intent(this, DiPlayActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra("page", "home")

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != START) {
            end()
            return START_NOT_STICKY
        }
        if (active) return START_NOT_STICKY
        active = true
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                notifications.createNotificationChannel(NotificationChannel(CHANNEL, "小派后台监听", NotificationManager.IMPORTANCE_LOW))
                notifications.createNotificationChannel(NotificationChannel(RESULT, "小派唤醒提示", NotificationManager.IMPORTANCE_HIGH))
            }
            startForeground(ID, notice("正在加载离线模型", true))
            if (!notifications.areNotificationsEnabled() ||
                (Build.VERSION.SDK_INT >= 26 && notifications.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE)) {
                end()
                return START_NOT_STICKY
            }
            handler.postDelayed({ end() }, 900000L)
            StorageService.unpack(applicationContext, "cn", "mandarin", { loaded ->
                if (!active) loaded.close() else {
                    model = loaded
                    try {
                        val rec = Recognizer(loaded, 16000f)
                        recognizer = rec
                        val service = SpeechService(rec, 16000f)
                        speech = service
                        check(service.startListening(this, 900000))
                        WakeSession.running = true
                        startForeground(ID, notice("正在监听 · 最长 15 分钟", true))
                    } catch (_: Exception) { end("麦克风不可用，已停止监听") }
                }
            }, { end("模型不可用，已停止监听") })
        } catch (_: Exception) { end("无法开始后台监听") }
        catch (_: LinkageError) { end("当前设备不支持离线引擎") }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun notice(text: String, recording: Boolean): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, if (recording) CHANNEL else RESULT) else Notification.Builder(this)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val destination = if (recording) Intent(this, VoiceActivity::class.java) else home
        builder.setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Diplay-Voice").setContentText(text)
            .setOngoing(recording).setAutoCancel(!recording)
            .setContentIntent(PendingIntent.getActivity(this, if (recording) 1 else 2, destination, flags))
        if (recording) builder.addAction(android.R.drawable.ic_media_pause, "停止监听",
            PendingIntent.getService(this, 3, Intent(this, VoiceWakeService::class.java).setAction("stop"), flags))
        return builder.build()
    }

    override fun onResult(value: String) {
        if (!active) return
        val text = runCatching { JSONObject(value).optString("text") }.getOrNull() ?: return
        when (VoiceCommands.background(text)) {
            VoiceAction.STOP -> end()
            VoiceAction.DIPLAY -> {
                val launched = (Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(this)) &&
                    runCatching { startActivity(home) }.isSuccess
                end(if (launched) null else "已识别，点此打开 Diplay-Voice")
            }
            else -> Unit
        }
    }
    override fun onPartialResult(value: String) = Unit
    override fun onFinalResult(value: String) = Unit
    override fun onError(error: Exception) = end("录音中断，已停止监听")
    override fun onTimeout() = end()

    @android.annotation.SuppressLint("MissingPermission")
    private fun end(message: String? = null) {
        if (active && message != null && notifications.areNotificationsEnabled())
            runCatching { notifications.notify(ID + 1, notice(message, false)) }
        active = false
        stopSelf()
    }
    override fun onDestroy() {
        active = false
        WakeSession.running = false
        handler.removeCallbacksAndMessages(null)
        speech?.cancel()
        speech?.shutdown()
        recognizer?.close()
        model?.close()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
    companion object {
        const val START = "com.shilapi.xcertplay.START_WAKE"
        private const val ID = 48312
        private const val CHANNEL = "voice-wake"
        private const val RESULT = "voice-result"
    }
}
