package com.mark.adbenabler.service

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.mark.adbenabler.data.AdbMdnsDiscovery
import com.mark.adbenabler.data.AdbRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PairingReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val results = RemoteInput.getResultsFromIntent(intent) ?: return
        val code = results.getCharSequence(AdbAutoEnableService.KEY_PAIR_CODE)?.toString()?.trim() ?: return
        val passedHost = intent.getStringExtra(AdbAutoEnableService.EXTRA_PAIR_HOST) ?: "127.0.0.1"
        val passedPort = intent.getIntExtra(AdbAutoEnableService.EXTRA_PAIR_PORT, 0)

        val pendingResult = goAsync()
        val repo = AdbRepository(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        CoroutineScope(Dispatchers.IO).launch {
            val discovery = AdbMdnsDiscovery(context)
            try {
                var targetHost = passedHost
                var targetPort = passedPort
                discovery.start()
                if (targetPort <= 0) {
                    repeat(15) {
                        val s = discovery.state.value
                        if (s.pairingPort != null) {
                            targetHost = s.pairingHost ?: targetHost
                            targetPort = s.pairingPort
                            return@repeat
                        }
                        delay(200)
                    }
                }
                check(targetPort > 0) { "Porta de pareamento não detectada. Abra 'Parear com código'." }
                repo.pair(targetHost, targetPort.toString(), code)

                // Espera a porta de conexão mDNS e abre logo a 5555.
                var connectPort = discovery.state.value.connectPort
                var tries = 0
                while (connectPort == null && tries < 25) {
                    delay(200)
                    connectPort = discovery.state.value.connectPort
                    tries++
                }
                if (connectPort != null) {
                    runCatching { repo.enable5555(discovery.state.value.connectHost, connectPort.toString()) {} }
                }
                // Garante o serviço de fundo a correr para os próximos boots.
                runCatching { AdbAutoEnableService.start(context) }

                val okNotif = NotificationCompat.Builder(context, AdbAutoEnableService.PAIR_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                    .setContentTitle("Pareamento concluído!")
                    .setContentText("ADB autorizado. Porta 5555 pronta para ativação automática.")
                    .setAutoCancel(true)
                    .build()
                nm.notify(AdbAutoEnableService.PAIR_NOTIFICATION_ID, okNotif)
            } catch (e: Exception) {
                val errNotif = NotificationCompat.Builder(context, AdbAutoEnableService.PAIR_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_notify_error)
                    .setContentTitle("Falha no pareamento")
                    .setContentText(e.message ?: "Verifique o código e tente novamente.")
                    .setAutoCancel(true)
                    .build()
                nm.notify(AdbAutoEnableService.PAIR_NOTIFICATION_ID, errNotif)
            } finally {
                discovery.stop()
                pendingResult.finish()
            }
        }
    }
}
