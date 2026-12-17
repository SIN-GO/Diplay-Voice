package com.shilapi.xcertplay

import com.shilapi.xcertplay.airplay.CarPlayMediaButton

internal object VoiceBridge {
    fun send(action: VoiceAction): Boolean {
        val controller = CarPlayBackgroundSession.snapshot()?.controller ?: return false
        return when (action) {
            VoiceAction.SIRI -> controller.requestSiri()
            VoiceAction.PLAY -> controller.sendMediaButton(CarPlayMediaButton.PLAY)
            VoiceAction.PAUSE -> controller.sendMediaButton(CarPlayMediaButton.PAUSE)
            VoiceAction.NEXT -> controller.sendMediaButton(CarPlayMediaButton.NEXT)
            VoiceAction.PREVIOUS -> controller.sendMediaButton(CarPlayMediaButton.PREVIOUS)
            else -> false
        }
    }
}
