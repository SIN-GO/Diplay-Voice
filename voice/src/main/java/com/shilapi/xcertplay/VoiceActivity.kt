package com.shilapi.xcertplay

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService

class VoiceActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var prompt: EditText
    private var model: Model? = null
    private var speech: SpeechService? = null
    private var recognizer: Recognizer? = null
    private var generation = 0
    private var visible = false
    private var loading = false
    private var windowMode = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.rgb(12, 26, 39))
            val pad = (24 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        fun label(value: String, size: Float) = TextView(this).apply {
            text = value
            textSize = size
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            panel.addView(this)
        }
        fun button(name: String, run: () -> Unit) {
            panel.addView(Button(this).apply {
                text = name
                textSize = 18f
                setOnClickListener { run() }
            }, LinearLayout.LayoutParams(-1, -2))
        }
        label("小派语音   /   DiPlay", 26f)
        status = label("仅在此页面前台识别，离开即停止", 19f)
        status.setTextColor(Color.rgb(105, 232, 202))
        label("试说「你好小派，打开投屏」或「你好小派，打开高德地图」", 16f)
        button("开始离线监听") { startVoice() }
        if (android.os.Build.VERSION.SDK_INT >= 26 &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            button("小窗待命 · 15 分钟") { startVoice(true) }
        }
        val prefs = getSharedPreferences("voice", MODE_PRIVATE)
        val auto = CheckBox(this).apply {
            text = "下次打开小派时自动监听 60 秒"
            isChecked = prefs.getBoolean("auto", false)
            setOnCheckedChangeListener { _, enabled -> prefs.edit().putBoolean("auto", enabled).apply() }
        }
        panel.addView(auto)
        button("停止监听") { stopVoice(); status.text = "已停止" }
        prompt = EditText(this).apply {
            hint = "也可输入指令，例如 打开投屏"
            setSingleLine()
            panel.addView(this, LinearLayout.LayoutParams(-1, -2))
        }
        button("执行文字指令") { stopVoice(); command(prompt.text.toString()) }
        button("智能解析（可选）") { stopVoice(); SmartCommand.ask(this, prompt.text.toString(), ::execute) }
        setContentView(ScrollView(this).apply { addView(panel) })
        if (auto.isChecked) status.post { if (visible) startVoice() }
    }

    override fun onResume() { super.onResume(); visible = true }
    override fun onStop() {
        visible = false
        stopVoice()
        status.text = "已停止监听"
        super.onStop()
    }

    override fun onDestroy() {
        model?.close()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code != 7) return
        if (results.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            status.post { if (visible) startVoice(windowMode) else status.text = "请点开始监听" }
        } else status.text = "未授权麦克风，可使用文字指令"
    }

    private fun startVoice(small: Boolean = false) {
        if (loading) return
        windowMode = small
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 7)
            return
        }
        stopVoice()
        val id = generation
        status.text = "正在加载中文模型…"
        val cached = model
        if (cached != null) return listen(cached, id)
        try {
            loading = true
            StorageService.unpack(this, "cn", "mandarin", { loaded ->
                loading = false
                if (generation != id || !visible) loaded.close()
                else {
                    model = loaded
                    listen(loaded, id)
                }
            }, {
                loading = false
                if (id == generation) status.text = "模型加载失败，请安装含中文模型的版本"
            })
        } catch (_: LinkageError) {
            loading = false
            status.text = "当前设备不支持此语音引擎"
        }
    }

    private fun listen(loaded: Model, id: Int) {
        try {
            val rec = Recognizer(loaded, 16000f)
            recognizer = rec
            val service = SpeechService(rec, 16000f)
            speech = service
            check(service.startListening(object : RecognitionListener {
                override fun onPartialResult(value: String) = Unit
                override fun onResult(value: String) {
                    if (generation != id || !visible) return
                    val text = JSONObject(value).optString("text")
                    val words = VoiceCommands.afterWake(text) ?: return
                    if (words.isEmpty()) {
                        status.text = "请连说「你好小派，打开投屏」"
                        return
                    }
                    stopVoice()
                    prompt.setText(words)
                    command(words)
                }
                override fun onFinalResult(value: String) = Unit
                override fun onTimeout() = end("监听已结束")
                override fun onError(error: Exception) = end("录音失败，请检查麦克风")
                private fun end(note: String) {
                    if (generation == id) { stopVoice(); status.text = note }
                }
            }, if (windowMode) 900000 else 60000))
            status.text = if (windowMode) "正在监听 · 15 分钟" else "正在离线监听 · 最长 60 秒"
            if (windowMode && android.os.Build.VERSION.SDK_INT >= 26) {
                if (!enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().build()))
                    status.text = "小窗不可用 · 当前页面监听 15 分钟"
            }
        } catch (_: Exception) {
            stopVoice()
            status.text = "无法录音，请检查麦克风是否被占用"
        }
    }

    private fun stopVoice() {
        generation++
        speech?.cancel()
        speech?.shutdown()
        speech = null
        recognizer?.close()
        recognizer = null
    }

    private fun command(text: String) {
        val action = VoiceCommands.parse(VoiceCommands.afterWake(text) ?: text)
        if (action == null) status.text = "未识别指令，可修改文字后重试"
        else execute(action)
    }

    private fun execute(action: VoiceAction) {
        if (!visible) return
        fun launch(vararg packages: String) {
            val intent = packages.firstNotNullOfOrNull { target ->
                if (target == packageName) Intent().setClassName(this, "com.shilapi.xcertplay.DiPlayActivity")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                else packageManager.getLaunchIntentForPackage(target)
            }
            if (intent == null) status.text = "未找到可启动的应用，请检查安装状态"
            else startActivity(intent)
        }
        try {
            when (action) {
                VoiceAction.DIPLAY -> if (packageName == "com.singo.diplay.voice")
                    launch("com.shihab.diplay", "com.shilapi.xcertplay", "com.shihab.diplay.hudtest")
                    else launch(packageName)
                VoiceAction.MAP -> launch("com.autonavi.amapauto", "com.autonavi.minimap")
                VoiceAction.MUSIC -> launch("com.netease.cloudmusic")
                VoiceAction.WECHAT -> launch("com.tencent.mm")
                VoiceAction.HOME -> startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
                VoiceAction.STOP -> status.text = "已停止监听"
                else -> if (VoiceBridge.send(action)) {
                    Toast.makeText(this, if (action == VoiceAction.SIRI) "请向 Siri 说出需求" else "已发送媒体指令", Toast.LENGTH_SHORT).show()
                    finish()
                } else status.text = "需要集成版和已连接的 CarPlay"
            }
        } catch (_: RuntimeException) { status.text = "车机未能执行此操作" }
    }
}
