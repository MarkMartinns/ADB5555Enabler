package com.mark.adbenabler.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mark.adbenabler.data.AdbRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

 data class DashboardState(val busy: Boolean = false, val ready: Boolean = false, val title: String = "Aguardando conexão", val message: String = "Pareie este app com a depuração sem fio para abrir a porta 5555.", val ip: String = "", val logs: List<String> = emptyList())
class AdbViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AdbRepository(application)
    private val mutable = MutableStateFlow(DashboardState())
    val state = mutable.asStateFlow()
    init { viewModelScope.launch { while (true) { mutable.update { it.copy(ip = repository.localIp()) }; if (mutable.value.ready && !mutable.value.busy && !repository.portOpen()) mutable.update { it.copy(ready = false, title = "Porta desconectada", message = "A porta 5555 deixou de responder. Ative novamente quando necessário.") }; delay(5000) } } }
    private fun log(text: String) { mutable.update { it.copy(logs = (it.logs + text).takeLast(80)) } }
    fun act(pair: Boolean, host: String, pairingPort: String, connectionPort: String, code: String) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, ready = false, title = "Processando…", message = "Aguarde a resposta do Android.") }
        viewModelScope.launch {
            try {
                if (pair) { repository.pair(host.trim(), pairingPort.trim(), code.trim()); log("Pareamento autorizado.") }
                else repository.enable(host.trim(), connectionPort.trim(), ::log)
                mutable.update { it.copy(ready = !pair, title = if (pair) "Pareamento concluído" else "Porta 5555 pronta", message = if (pair) "Informe a porta de conexão da tela principal de Depuração sem fio e toque em ativar." else "Ativação confirmada. O Android pode fechar a porta após reiniciar.") }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                val message = e.message ?: e.javaClass.simpleName
                log("Falha: " + message)
                mutable.update { it.copy(ready = false, title = "Precisa de atenção", message = message) }
            } finally { mutable.update { it.copy(busy = false) } }
        }
    }
}
