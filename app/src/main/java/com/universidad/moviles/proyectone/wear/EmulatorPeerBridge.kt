package com.universidad.moviles.proyectone.wear

import android.os.Build
import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Puente TCP entre emuladores en la red Wi-Fi virtual compartida (Emulator 36.5+).
 * Se usa cuando Wear Data Layer no tiene nodos emparejados.
 */
object EmulatorPeerBridge {

    private const val TAG = "ProyectOneWear"
    private const val PORT = 8765
    private val executor = Executors.newCachedThreadPool()
    private val serverStarted = AtomicBoolean(false)

    fun isEmulator(): Boolean {
        return Build.FINGERPRINT.contains("generic") ||
            Build.FINGERPRINT.contains("emulator") ||
            Build.FINGERPRINT.contains("sdk_gphone") ||
            Build.FINGERPRINT.contains("sdk_gwear") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.PRODUCT.contains("sdk")
    }

    fun ensureServerRunning(onMessage: (String) -> Unit) {
        if (!serverStarted.compareAndSet(false, true)) return
        executor.execute {
            try {
                ServerSocket(PORT).use { server ->
                    Log.d(TAG, "Puente emulador escuchando en puerto $PORT")
                    while (true) {
                        val client = server.accept()
                        executor.execute { handleClient(client, onMessage) }
                    }
                }
            } catch (error: Exception) {
                Log.e(TAG, "Error en servidor puente emulador", error)
                serverStarted.set(false)
            }
        }
    }

    private fun handleClient(client: Socket, onMessage: (String) -> Unit) {
        client.use { socket ->
            val line = BufferedReader(InputStreamReader(socket.getInputStream())).readLine()
            if (!line.isNullOrBlank()) {
                Log.d(TAG, "Puente emulador recibió: $line")
                onMessage(line)
            }
        }
    }

    fun getLocalWlanIp(): String? {
        return try {
            val wlan = NetworkInterface.getByName("wlan0") ?: return null
            wlan.inetAddresses.toList()
                .filterIsInstance<Inet4Address>()
                .firstOrNull { !it.isLoopbackAddress }
                ?.hostAddress
        } catch (_: Exception) {
            null
        }
    }

    fun findPeerIp(): String? {
        val localIp = getLocalWlanIp() ?: return null
        for (candidate in (2..31)) {
            val ip = "10.0.2.$candidate"
            if (ip == localIp) continue
            if (canConnect(ip)) return ip
        }
        return null
    }

    fun canConnect(ip: String): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, PORT), 800)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun send(message: String, peerIp: String, onResult: (Boolean, String) -> Unit) {
        executor.execute {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(peerIp, PORT), 3000)
                    PrintWriter(socket.getOutputStream(), true).println(message)
                }
                Log.d(TAG, "Puente emulador envió a $peerIp: $message")
                onResult(true, "Mensaje enviado (emulador)")
            } catch (error: Exception) {
                Log.w(TAG, "Puente emulador falló hacia $peerIp", error)
                onResult(false, error.message ?: "Error de red entre emuladores")
            }
        }
    }
}
