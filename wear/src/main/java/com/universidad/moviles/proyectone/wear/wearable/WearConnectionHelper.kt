package com.universidad.moviles.proyectone.wear.wearable

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.gms.wearable.Wearable

object WearConnectionHelper {

    private val mainHandler = Handler(Looper.getMainLooper())

    fun checkConnection(context: Context, callback: (Boolean, String) -> Unit) {
        checkConnectionWithRetry(context, 1, callback)
    }

    fun checkConnectionWithRetry(
        context: Context,
        attempts: Int,
        callback: (Boolean, String) -> Unit
    ) {
        tryWearNodes(context, attempts, 0, callback)
    }

    private fun tryWearNodes(
        context: Context,
        maxAttempts: Int,
        attempt: Int,
        callback: (Boolean, String) -> Unit
    ) {
        val nodeClient = Wearable.getNodeClient(context)
        nodeClient.localNode
            .addOnSuccessListener { local ->
                nodeClient.connectedNodes
                    .addOnSuccessListener { nodes ->
                        val remote = nodes.filter { it.id != local.id }
                        if (remote.isNotEmpty()) {
                            val names = remote.joinToString { it.displayName }
                            mainHandler.post { callback(true, names) }
                        } else if (attempt + 1 < maxAttempts) {
                            mainHandler.postDelayed({
                                tryWearNodes(context, maxAttempts, attempt + 1, callback)
                            }, 2000)
                        } else {
                            tryEmulatorBridge(callback)
                        }
                    }
                    .addOnFailureListener { error ->
                        mainHandler.post { callback(false, error.message ?: "Error") }
                    }
            }
            .addOnFailureListener { error ->
                mainHandler.post { callback(false, error.message ?: "Error") }
            }
    }

    private fun tryEmulatorBridge(callback: (Boolean, String) -> Unit) {
        if (!EmulatorPeerBridge.isEmulator()) {
            mainHandler.post {
                callback(
                    false,
                    "Empareja en Android Studio: Device Manager → Pair Wearable"
                )
            }
            return
        }

        Thread {
            EmulatorPeerBridge.ensureServerRunning { }
            val peerIp = EmulatorPeerBridge.findPeerIp()
            val localIp = EmulatorPeerBridge.getLocalWlanIp()
            mainHandler.post {
                if (peerIp != null) {
                    callback(true, "Emulador $localIp ↔ $peerIp")
                } else {
                    callback(
                        false,
                        "Abre ambos emuladores y ejecuta ./scripts/pair_emulators.sh"
                    )
                }
            }
        }.start()
    }

    fun getRemoteNodeIds(context: Context, callback: (List<String>, String?) -> Unit) {
        val nodeClient = Wearable.getNodeClient(context)
        nodeClient.localNode
            .addOnSuccessListener { local ->
                nodeClient.connectedNodes
                    .addOnSuccessListener { nodes ->
                        val remoteIds = nodes
                            .filter { it.id != local.id }
                            .map { it.id }
                        if (remoteIds.isNotEmpty()) {
                            callback(remoteIds, null)
                        } else if (EmulatorPeerBridge.isEmulator()) {
                            callback(emptyList(), null)
                        } else {
                            callback(emptyList(), "No hay dispositivo emparejado")
                        }
                    }
                    .addOnFailureListener { error ->
                        callback(emptyList(), error.message)
                    }
            }
            .addOnFailureListener { error ->
                callback(emptyList(), error.message)
            }
    }

    fun findEmulatorPeerIp(callback: (String?) -> Unit) {
        Thread {
            EmulatorPeerBridge.ensureServerRunning { }
            callback(EmulatorPeerBridge.findPeerIp())
        }.start()
    }
}
