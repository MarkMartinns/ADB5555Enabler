package com.mark.adbenabler.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mark.adbenabler.data.AdbMdnsDiscovery
import com.mark.adbenabler.data.AdbRepository
import com.mark.adbenabler.service.AdbAutoEnableService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DashboardState(
    val busy: Boolean = false,
    val port5555Open: Boolean = false,
    val adbWifiEnabled: Boolean = false,
    val paired: Boolean = false,
    val autoEnable: Boolean = true,
    val backgroundService: Boolean = false,
    val title: String = "Verificando…",
    val message: String = "Analisando estado da porta 5555 e Depuração sem fio.",
    val localIp: String = "…",
    val vpnIp: String? = null,
    val detectedConnectHost: String? = null,
    val detectedConnectPort: Int? = null,
    val detectedPairingHost: String? = null,
    val detectedPairingPort: Int? = null,
    val logs: List<String> = emptyList()
)

class AdbViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AdbRepository(application)
    private val discovery = AdbMdnsDiscovery(application)

    private val mutable = MutableStateFlow(
        DashboardState(
            paired = repository.isPaired(),
            autoEnable = repository.isAutoEnable(),
            backgroundService = repository.isBackgroundService()
        )
    )
    val state = mutable.asStateFlow()

    private var lastAutoTriedPort: Int? = null
    private var lastAutoTriedAt: Long = 0L

    init {
        discovery.start()
        if (repository.isBackgroundService()) {
            runCatching { AdbAutoEnableService.start(application) }
        }

        viewModelScope.launch {
            discovery.state.collectLatest { mdns ->
                mutable.update {
                    it.copy(
                        detectedConnectHost = mdns.connectHost,
                        detectedConnectPort = mdns.connectPort,
                        detectedPairingHost = mdns.pairingHost,
                        detectedPairingPort = mdns.pairingPort
                    )
                }
                if (mdns.connectPort == null) {
                    lastAutoTriedPort = null
                } else {
                    tryAutoEnable(mdns.connectHost, mdns.connectPort)
                }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                val portOpen = repository.isPort5555Open()
                val adbWifi = repository.isAdbWifiEnabled()
                val ip = repository.localIp()
                val vpn = repository.vpnIp()

                mutable.update { current ->
                    val (newTitle, newMsg) = if (current.busy) {
                        current.title to current.message
                    } else if (portOpen) {
                        "Porta 5555 ativa" to "ADB TCP/IP pronto. O notebook pode conectar na porta 5555."
                    } else if (current.detectedConnectPort != null) {
                        "ADB Wi-Fi detectado (:${current.detectedConnectPort})" to
                            "Toque em Ativar ou deixe a automação liberar a porta 5555."
                    } else if (adbWifi) {
                        "ADB Wi-Fi ligado" to "Aguardando serviço mDNS local do Android…"
                    } else {
                        "Porta 5555 fechada" to "Ligue a Depuração sem fio para liberar a porta 5555 automaticamente."
                    }

                    current.copy(
                        port5555Open = portOpen,
                        adbWifiEnabled = adbWifi,
                        localIp = ip,
                        vpnIp = vpn,
                        paired = repository.isPaired(),
                        title = newTitle,
                        message = newMsg
                    )
                }
                delay(2000)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        discovery.stop()
    }

    private fun appendLog(text: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        Log.i("AdbEnabler", text)
        mutable.update { it.copy(logs = (it.logs + "[$ts] $text").takeLast(80)) }
    }

    fun clearLogs() {
        mutable.update { it.copy(logs = emptyList()) }
    }

    fun setAutoEnable(enabled: Boolean) {
        repository.setAutoEnable(enabled)
        mutable.update { it.copy(autoEnable = enabled) }
        appendLog(if (enabled) "Auto-ativação ativada." else "Auto-ativação desativada.")
        if (enabled) {
            val s = mutable.value
            val port = s.detectedConnectPort
            if (port != null && !s.port5555Open) {
                tryAutoEnable(s.detectedConnectHost, port)
            }
        }
    }

    fun setBackgroundService(enabled: Boolean) {
        repository.setBackgroundService(enabled)
        mutable.update { it.copy(backgroundService = enabled) }
        val app = getApplication<Application>()
        if (enabled) {
            AdbAutoEnableService.start(app)
            appendLog("Monitoramento em segundo plano iniciado.")
        } else {
            AdbAutoEnableService.stop(app)
            appendLog("Monitoramento em segundo plano parado.")
        }
    }

    private fun tryAutoEnable(host: String?, port: Int) {
        val s = mutable.value
        if (!s.autoEnable || s.busy || s.port5555Open) return
        val now = System.currentTimeMillis()
        if (lastAutoTriedPort == port && now - lastAutoTriedAt < 12_000L) return

        lastAutoTriedPort = port
        lastAutoTriedAt = now
        appendLog("ADB Wi-Fi detectado automaticamente ($host:$port). Liberando porta 5555…")
        enable(host ?: "127.0.0.1", port.toString())
    }

    fun pair(host: String, pairingPort: String, code: String) {
        if (mutable.value.busy) return
        mutable.update {
            it.copy(
                busy = true,
                title = "Pareando…",
                message = "Validando código de 6 dígitos com o Android."
            )
        }
        viewModelScope.launch {
            try {
                repository.pair(host, pairingPort, code)
                appendLog("Pareamento autorizado com sucesso!")
                mutable.update {
                    it.copy(
                        paired = true,
                        title = "Pareamento concluído",
                        message = "Dispositivo autorizado. Agora a porta 5555 pode ser ativada automaticamente."
                    )
                }
                val detected = mutable.value.detectedConnectPort
                if (mutable.value.autoEnable && detected != null && !mutable.value.port5555Open) {
                    mutable.update { it.copy(busy = false) }
                    enable(mutable.value.detectedConnectHost ?: "127.0.0.1", detected.toString())
                    return@launch
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val msg = e.message ?: e.javaClass.simpleName
                appendLog("Falha no pareamento: $msg")
                mutable.update { it.copy(title = "Erro no pareamento", message = msg) }
            } finally {
                mutable.update { it.copy(busy = false) }
            }
        }
    }

    fun enable(host: String, connectionPort: String = "") {
        if (mutable.value.busy) return
        val cleanPort = connectionPort.trim().ifBlank { null }
        mutable.update {
            it.copy(
                busy = true,
                title = "Ativando porta 5555…",
                message = if (cleanPort == null) {
                    "Buscando porta ADB Wi-Fi e enviando tcpip:5555…"
                } else {
                    "Conectando via TLS local e abrindo TCP/IP 5555."
                }
            )
        }
        viewModelScope.launch {
            try {
                repository.enable5555(host, cleanPort, ::appendLog)
                val open = repository.isPort5555Open()
                mutable.update {
                    it.copy(
                        port5555Open = open,
                        paired = true,
                        title = "Porta 5555 ativa",
                        message = "Pronto! Porta 5555 liberada e autenticada."
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val msg = e.message ?: e.javaClass.simpleName
                appendLog("Falha ao ativar 5555: $msg")
                mutable.update { it.copy(title = "Precisa de atenção", message = msg) }
            } finally {
                mutable.update { it.copy(busy = false) }
            }
        }
    }

    fun showQuickPairingNotification() {
        val s = mutable.value
        AdbAutoEnableService.showPairingNotification(
            getApplication(),
            s.detectedPairingHost ?: "127.0.0.1",
            s.detectedPairingPort
        )
        appendLog("Notificação de pareamento rápido exibida.")
    }
}
