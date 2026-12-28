package com.mark.adbenabler.data

import android.content.Context
import android.provider.Settings
import io.github.muntashirakon.adb.AdbPairingRequiredException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.TimeUnit

class AdbRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        // v2.2.0: a monitorização em segundo plano passa a estar ligada por
        // defeito (antes o default era false e a 5555 nunca reabria sozinha).
        // Migração única: instalações existentes ficam com o serviço ligado.
        if (!prefs.getBoolean(KEY_MIGRATED_V22, false)) {
            prefs.edit()
                .putBoolean(KEY_BG_SERVICE, true)
                .putBoolean(KEY_MIGRATED_V22, true)
                .apply()
        }
    }

    fun localIp(): String = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.name.startsWith("tun") && !it.name.startsWith("ipsec") }
            .sortedBy { if (it.name.startsWith("wlan")) 0 else 1 }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress }?.hostAddress ?: "Sem IPv4"
    }.getOrDefault("Indisponível")

    fun vpnIp(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { nif ->
                nif.inetAddresses.toList().filterIsInstance<Inet4Address>().map { nif.name to it.hostAddress }
            }
            .firstOrNull { (name, ip) ->
                ip != null && (ip.startsWith("10.10.10.") || name.startsWith("ipsec") || name.startsWith("tun") || name.startsWith("wg"))
            }?.second
    }.getOrNull()

    fun isAdbWifiEnabled(): Boolean = runCatching {
        Settings.Global.getInt(context.contentResolver, "adb_wifi_enabled", 0) == 1
    }.getOrDefault(false)

    suspend fun isPort5555Open(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            Socket().use { it.connect(InetSocketAddress("127.0.0.1", 5555), 250) }
            true
        }.getOrDefault(false)
    }

    fun isPaired(): Boolean = prefs.getBoolean(KEY_PAIRED, false)
    fun markPaired(value: Boolean) = prefs.edit().putBoolean(KEY_PAIRED, value).apply()

    fun isAutoEnable(): Boolean = prefs.getBoolean(KEY_AUTO_ENABLE, true)
    fun setAutoEnable(value: Boolean) = prefs.edit().putBoolean(KEY_AUTO_ENABLE, value).apply()

    fun isBackgroundService(): Boolean = prefs.getBoolean(KEY_BG_SERVICE, true)
    fun setBackgroundService(value: Boolean) = prefs.edit().putBoolean(KEY_BG_SERVICE, value).apply()

    private fun validHosts(preferredHost: String?): List<String> {
        val deviceIps = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .mapNotNull { it.hostAddress }
                .toSet()
        }.getOrDefault(emptySet())

        return buildList {
            if (!preferredHost.isNullOrBlank() && (preferredHost == "127.0.0.1" || preferredHost in deviceIps)) {
                add(preferredHost)
            }
            if ("127.0.0.1" !in this) add("127.0.0.1")
            val lan = localIp()
            if (lan in deviceIps && lan !in this) add(lan)
        }
    }

    private fun parsePort(value: String): Int = (value.toIntOrNull() ?: 0).also {
        require(it in 1..65535) { "Informe uma porta válida (1–65535)." }
    }

    suspend fun pair(address: String, pairingPort: String, code: String) = withContext(Dispatchers.IO) {
        val cleanCode = code.trim()
        require(cleanCode.matches(Regex("[0-9]{6}"))) { "O código deve ter 6 dígitos." }
        val port = parsePort(pairingPort.trim())
        val hosts = validHosts(address.trim().ifBlank { null })

        var paired = false
        var lastError: Throwable? = null
        for (h in hosts) {
            val ok = runCatching {
                AdbIdentity(context).use { manager ->
                    manager.pair(h, port, cleanCode)
                }
            }.onFailure { lastError = it }.getOrDefault(false)
            if (ok) {
                paired = true
                break
            }
        }
        check(paired) {
            lastError?.message ?: "Pareamento recusado. Gere um novo código na Depuração sem fio e tente novamente."
        }
        markPaired(true)
    }

    private fun sendTcpip5555(manager: AdbIdentity, log: (String) -> Unit) {
        manager.openStream("tcpip:5555").use { stream ->
            val timer = java.util.Timer(true)
            timer.schedule(object : java.util.TimerTask() {
                override fun run() { runCatching { stream.close() } }
            }, 3000)
            runCatching {
                stream.openInputStream().use { input ->
                    val buffer = ByteArray(512)
                    val count = input.read(buffer)
                    if (count > 0) log(String(buffer, 0, count).trim())
                }
            }
            timer.cancel()
        }
    }

    suspend fun enable5555(preferredHost: String?, connectPort: String?, log: (String) -> Unit) = withContext(Dispatchers.IO) {
        val explicitPort = connectPort?.trim()?.takeIf { it.isNotEmpty() }?.let { parsePort(it) }
        val hosts = validHosts(preferredHost?.trim()?.ifBlank { null })

        var authenticated = false
        var lastError: Throwable? = null

        if (explicitPort != null) {
            for (h in hosts) {
                try {
                    AdbIdentity(context).use { manager ->
                        log("Conectando em $h:$explicitPort…")
                        if (manager.connect(h, explicitPort)) {
                            authenticated = true
                            markPaired(true)
                            log("Autenticado. Enviando tcpip:5555…")
                            sendTcpip5555(manager, log)
                        }
                    }
                    if (authenticated) break
                } catch (e: Throwable) {
                    lastError = e
                }
            }
        }

        if (!authenticated) {
            try {
                AdbIdentity(context).use { manager ->
                    log("Buscando porta ADB Wi-Fi automaticamente (TLS)…")
                    val ok = manager.connectTls(context, 5_000L) || manager.autoConnect(context, 5_000L)
                    if (ok) {
                        authenticated = true
                        markPaired(true)
                        log("Conectado automaticamente. Enviando tcpip:5555…")
                        sendTcpip5555(manager, log)
                    }
                }
            } catch (e: AdbPairingRequiredException) {
                lastError = IllegalStateException(
                    "Pareamento necessário. Faça o pareamento na seção Pareamento e tente novamente.",
                    e
                )
            } catch (e: Throwable) {
                lastError = e
            }
        }

        check(authenticated) {
            lastError?.message ?: if (explicitPort == null) {
                "Não foi possível conectar ao ADB Wi-Fi. Verifique se a Depuração sem fio está ligada (ou informe a porta em Avançado) e se o app já está pareado."
            } else {
                "Não foi possível autenticar na porta $explicitPort. Faça o pareamento primeiro."
            }
        }

        var tcpReady = false
        repeat(16) {
            if (!tcpReady) {
                delay(250)
                tcpReady = isPort5555Open()
            }
        }
        check(tcpReady) { "A porta 5555 não respondeu após tcpip:5555." }

        val confirmed = runCatching {
            AdbIdentity(context).use { manager ->
                manager.setTimeout(2, TimeUnit.SECONDS)
                manager.connect("127.0.0.1", 5555)
            }
        }.getOrDefault(false)

        check(confirmed) { "Porta 5555 aberta, mas não confirmou autenticação ADB." }
        log("Porta 5555 ativa e autenticada!")
    }

    companion object {
        private const val PREFS_NAME = "adb_enabler_prefs"
        private const val KEY_PAIRED = "paired"
        private const val KEY_AUTO_ENABLE = "auto_enable"
        private const val KEY_BG_SERVICE = "bg_service"
        private const val KEY_MIGRATED_V22 = "migrated_v22_bg_default_on"
    }
}
