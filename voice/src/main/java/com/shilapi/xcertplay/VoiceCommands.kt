package com.shilapi.xcertplay

internal enum class VoiceAction(vararg val phrases: String) {
    DIPLAY("打开迪派", "打开迪培", "打开迪配", "打开车连", "打开头平", "打开投平", "打开头屏", "打开车载投屏", "打开投屏", "打开车联", "打开diplay", "启动diplay", "打开carplay", "打开卡普雷"),
    MAP("打开高德地图", "打开高德", "打开地图"),
    MUSIC("打开网易云音乐", "打开网易云"),
    WECHAT("打开微信"),
    HOME("返回车机主页", "回到车机桌面"),
    PLAY("播放", "播放音乐", "继续播放"),
    PAUSE("暂停", "暂停音乐", "暂停播放"),
    NEXT("下一首", "下一曲"),
    PREVIOUS("上一首", "上一曲"),
    SIRI("打开siri", "打开西里", "呼叫西里", "打开希瑞", "打开苹果助手", "打开手机应用"),
    STOP("停止监听", "退出语音控制", "取消")
}

internal object WakeSession {
    @Volatile var running = false
}

internal object VoiceCommands {
    private val wakeWords = listOf("你好小派", "你好小拍", "你好小牌", "你好小π")
    private val punctuation = Regex("[，。！？、,.!?\\s]+")
    fun clean(text: String) = text.lowercase().replace(punctuation, "")
    fun afterWake(text: String): String? {
        val line = clean(text)
        val wake = wakeWords.firstOrNull { line.startsWith(it) } ?: return null
        return line.removePrefix(wake)
    }
    private val diPlaySounds = Regex("打开[迪底嫡敌地第弟的低滴比毕][派牌拍排]")
    fun background(text: String): VoiceAction? {
        val words = afterWake(text) ?: return null
        return parse(words)?.takeIf { it == VoiceAction.DIPLAY || it == VoiceAction.STOP }
    }

    fun parse(command: String): VoiceAction? {
        val name = clean(command).removePrefix("请").removePrefix("帮我")
        if (diPlaySounds.matches(name)) return VoiceAction.DIPLAY
        return VoiceAction.entries.firstOrNull { name in it.phrases }
    }
}



