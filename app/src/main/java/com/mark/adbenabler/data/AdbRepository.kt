package com.mark.adbenabler.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.NetworkInterface
import java.net.Inet4Address

class AdbRepository(private val context: Context) {
    fun localIp(): String = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.name.startsWith("tun") && !it.name.startsWith("ipsec") }
            .sortedBy { if (it.name.startsWith("wlan")) 0 else 1 }
            .flatMap { it.inetAddresses.toList() }.filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress }?.hostAddress ?: "Sem endereço IPv4"
    }.getOrDefault("Rede indisponível")

    suspend fun portOpen(): Boolean = withContext(Dispatchers.IO) {
        runCatching { java.net.Socket().use { it.connect(java.net.InetSocketAddress("127.0.0.1", 5555), 500); true } }.getOrDefault(false)
    }
    private fun host(value: String): String {
        val valid = value == "127.0.0.1" || NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }.any { it.hostAddress == value }
        require(valid) { "Use 127.0.0.1 ou um endereço IP deste celular." }
        return value
    }
    private fun port(value: String): Int = (value.toIntOrNull() ?: 0).also {
        require(it in 1..65535) { "Informe uma porta entre 1 e 65535." }
    }
    suspend fun pair(address: String, pairingPort: String, code: String) = withContext(Dispatchers.IO) {
        require(code.matches(Regex("[0-9]{6}"))) { "O código deve conter seis dígitos." }
        AdbIdentity(context).use { manager ->
            check(manager.pair(host(address), port(pairingPort), code)) { "Pareamento recusado. Abra um novo código no Android e tente novamente." }
        }
    }
    suspend fun enable(address: String, connectPort: String, log: (String) -> Unit) = withContext(Dispatchers.IO) {
        val local = host(address)
        val connectionPort = port(connectPort)
        AdbIdentity(context).use { manager ->
            log("Conectando ao ADB autorizado…")
            check(manager.connect(local, connectionPort)) { "Não foi possível autenticar. Faça o pareamento primeiro." }
            log("Autenticado. Solicitando tcpip:5555…")
            manager.openStream("tcpip:5555").use { stream ->
                val timer = java.util.Timer(true)
                timer.schedule(object : java.util.TimerTask() { override fun run() { runCatching { stream.close() } } }, 10000)
                runCatching { stream.openInputStream().use { input ->
                    val buffer = ByteArray(1024)
                    val count = input.read(buffer)
                    if (count > 0) log(String(buffer, 0, count).trim())
                } }
                timer.cancel()
            }
        }
        var ready = false
        repeat(8) {
            if (!ready) {
                kotlinx.coroutines.delay(700)
                ready = runCatching { AdbIdentity(context).use { it.setTimeout(2, java.util.concurrent.TimeUnit.SECONDS); it.connect("127.0.0.1", 5555) } }.getOrDefault(false)
            }
        }
        check(ready) { "A porta 5555 não confirmou autenticação ADB. Confira a autorização e tente novamente; alguns fabricantes restringem esta operação." }
        log("Porta 5555 confirmada por conexão ADB autenticada.")
    }
}
