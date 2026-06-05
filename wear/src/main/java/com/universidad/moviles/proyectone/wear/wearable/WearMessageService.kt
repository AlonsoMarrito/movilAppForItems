package com.universidad.moviles.proyectone.wear.wearable

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService

class WearMessageService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == WearMessagePaths.MESSAGE_PATH) {
            val text = String(messageEvent.data, Charsets.UTF_8)
            WearMessageHelper.deliverMessage(text)
        }
    }
}
