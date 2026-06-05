package com.universidad.moviles.proyectone.wear.wearable

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.google.android.gms.wearable.Wearable

object WearMessageHelper {

    private const val TAG = "ProyectOneWear"

    const val SENDER_PHONE = "PHONE"
    const val SENDER_WATCH = "WATCH"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingMessages = mutableListOf<String>()
    var onMessageReceived: ((String) -> Unit)? = null

    fun formatOutgoing(sender: String, text: String): String = "$sender|$text"

    fun parseIncoming(payload: String): String? {
        val prefix = "$SENDER_PHONE|"
        return if (payload.startsWith(prefix)) payload.removePrefix(prefix) else null
    }

    fun deliverMessage(text: String) {
        synchronized(pendingMessages) {
            pendingMessages.add(text)
        }
        Log.d(TAG, "Mensaje recibido en reloj: $text")
        mainHandler.post {
            onMessageReceived?.invoke(text)
        }
    }

    fun drainPendingMessages(): List<String> {
        synchronized(pendingMessages) {
            val copy = pendingMessages.toList()
            pendingMessages.clear()
            return copy
        }
    }

    fun sendToPhone(context: Context, message: String, onResult: (Boolean, String) -> Unit) {
        WearConnectionHelper.getRemoteNodeIds(context) { nodeIds, error ->
            if (error != null && !EmulatorPeerBridge.isEmulator()) {
                onResult(false, error)
                return@getRemoteNodeIds
            }
            if (nodeIds.isNotEmpty()) {
                Log.d(TAG, "Enviando al celular por Wear API (${nodeIds.size} nodo(s)): $message")
                sendToNodes(context, nodeIds, message, onResult)
                return@getRemoteNodeIds
            }
            if (EmulatorPeerBridge.isEmulator()) {
                sendViaEmulatorBridge(message, onResult)
                return@getRemoteNodeIds
            }
            Log.w(TAG, "Envío cancelado: sin nodos de celular conectados")
            onResult(false, "No hay celular conectado. Empareja los emuladores.")
        }
    }

    private fun sendViaEmulatorBridge(message: String, onResult: (Boolean, String) -> Unit) {
        EmulatorPeerBridge.ensureServerRunning { payload ->
            deliverMessage(payload)
        }
        WearConnectionHelper.findEmulatorPeerIp { peerIp ->
            if (peerIp == null) {
                onResult(false, "No se encontró el otro emulador en la red virtual")
            } else {
                EmulatorPeerBridge.send(message, peerIp, onResult)
            }
        }
    }

    private fun sendToNodes(
        context: Context,
        nodeIds: List<String>,
        message: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val messageClient = Wearable.getMessageClient(context)
        var pending = nodeIds.size
        var sentAny = false
        var lastError = ""

        nodeIds.forEach { nodeId ->
            messageClient.sendMessage(
                nodeId,
                WearMessagePaths.MESSAGE_PATH,
                message.toByteArray(Charsets.UTF_8)
            ).addOnSuccessListener {
                sentAny = true
                pending--
                if (pending == 0) {
                    onResult(sentAny, if (sentAny) "Mensaje enviado" else lastError)
                }
            }.addOnFailureListener { error ->
                lastError = error.message ?: "Error al enviar"
                pending--
                if (pending == 0) {
                    onResult(sentAny, if (sentAny) "Mensaje enviado" else lastError)
                }
            }
        }
    }

    fun showToast(context: Context, text: String) {
        mainHandler.post {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }
}
