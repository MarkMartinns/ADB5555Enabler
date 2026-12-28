package com.mark.adbenabler.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.mark.adbenabler.data.AdbRepository

/**
 * Arranca o serviço de monitorização no boot (e após atualização da app),
 * para a porta 5555 reabrir sozinha sempre que o telemóvel reiniciar,
 * sem ser preciso abrir a app.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON" -> {
                val repository = AdbRepository(context)
                if (repository.isBackgroundService()) {
                    Log.i(TAG, "Boot/update recebido (${intent.action}); a arrancar AdbAutoEnableService")
                    runCatching { AdbAutoEnableService.start(context) }
                        .onFailure { Log.w(TAG, "Falha ao arrancar serviço no boot: ${it.message}") }
                } else {
                    Log.i(TAG, "Boot recebido mas monitorização em segundo plano está desligada")
                }
            }
        }
    }

    companion object {
        private const val TAG = "AdbEnabler"
    }
}
