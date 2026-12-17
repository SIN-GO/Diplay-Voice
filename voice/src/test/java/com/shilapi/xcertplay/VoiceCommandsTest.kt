package com.shilapi.xcertplay

import org.junit.Assert.*
import org.junit.Test

class VoiceCommandsTest {
    @Test fun backgroundIsRestricted() {
        assertEquals(VoiceAction.DIPLAY, VoiceCommands.background("你好小派，打开投屏"))
        assertEquals(VoiceAction.STOP, VoiceCommands.background("你好小派停止监听"))
        for (line in listOf("你好小派打开微信", "打开投屏", "你好小派下一首", "你好小派不要打开投屏"))
            assertNull(VoiceCommands.background(line))
    }
    @Test fun wakeAndLaunch() {
        for (name in listOf("DiPlay", "投屏", "车联", "迪派", "CarPlay", "头平", "车连", "底牌", "嫡派", "比拍")) {
            val words = VoiceCommands.afterWake("你好 小派，请帮我打开 $name！")
            assertEquals(VoiceAction.DIPLAY, VoiceCommands.parse(words!!))
        }
    }
    @Test fun rejectUnclearOrUnsolicitedCommands() {
        for (line in listOf("打开投屏", "你好小迪打开地图", "他说你好小派打开投屏", ""))
            assertNull(VoiceCommands.afterWake(line))
        for (line in listOf("不要打开微信", "打开地图然后播放", "打开设置", "打开底牌然后退出", ""))
            assertNull(VoiceCommands.parse(line))
    }
    @Test fun everyPhraseHasOneMeaning() {
        VoiceAction.entries.forEach { action ->
            action.phrases.forEach { assertEquals(action, VoiceCommands.parse(it)) }
        }
    }
}


