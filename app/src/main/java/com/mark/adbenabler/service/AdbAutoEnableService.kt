package com.mark.adbenabler.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.mark.adbenabler.MainActivity
import com.mark.adbenabler.data.AdbMdnsDiscovery
import com.mark.adbenabler.data.AdbRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AdbAutoEnableService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: AdbRepository
    private lateinit var discovery: AdbMdnsDiscovery
    private var wifiObserver: ContentObserver? = null

    private var lastAttemptPort: Int? = null
    private var lastAttemptAt: Long = 0L
    private var lastPairingNotifAt: Long = 0L

    override fun onCreate() {
        super.onCreate()
        repository = AdbRepository(this)
        discovery = AdbMdnsDiscovery(this)
        ensureChannel(this)

        val notif = buildMonitorNotification(this, "Monitorando ADB Wi-Fi (mDNS)…")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notif)
        }

        wifiObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val enabled = repository.isAdbWifiEnabled()
                Log.i(TAG, "adb_wifi_enabled changed -> $enabled")
                if (enabled) {
                    updateMonitorNotification(this@AdbAutoEnableService, "ADB Wi-Fi ligado — detectando porta…")
                    // Reinicia a descoberta mDNS: após boot/reativação o
                    // serviço pode ter arrancado antes do adbd anunciar.
                    discovery.stop()
                    discovery.start()
                } else {
                    lastAttemptPort = null
                }
            }
        }
        runCatching {
            contentResolver.registerContentObserver(
                Settings.Global.getUriFor("adb_wifi_enabled"),
                false,
                wifiObserver!!
            )
        }

        discovery.start()
        scope.launch {
            discovery.state.collectLatest { mdns ->
                // Pareamento próprio guiado: se o Android anunciar o serviço
                // de pairing e a app ainda não estiver pareada, mostra a
                // notificação para digitar o código de 6 dígitos.
                val pairingPort = mdns.pairingPort
                if (pairingPort != null && !repository.isPaired()) {
                    val now = System.currentTimeMillis()
                    if (now - lastPairingNotifAt > 60_000L) {
                        lastPairingNotifAt = now
                        Log.i(TAG, "Pairing service detected ${mdns.pairingHost}:$pairingPort; showing pairing notification")
                        showPairingNotification(this@AdbAutoEnableService, mdns.pairingHost, pairingPort)
                    }
                }
                val port = mdns.connectPort ?: return@collectLatest
                tryEnable(mdns.connectHost, port)
            }
        }
        // Retry periódico: se uma tentativa falhar (ex.: adbd ainda a arrancar
        // após boot), volta a tentar sem depender de nova mudança mDNS.
        scope.launch {
            while (true) {
                kotlinx.coroutines.delay(30_000L)
                val mdns = discovery.state.value
                val port = mdns.connectPort
                if (port != null && repository.isAutoEnable() && !repository.isPort5555Open()) {
                    tryEnable(mdns.connectHost, port)
                }
            }
        }
    }

    private suspend fun tryEnable(host: String?, port: Int) {
        if (!repository.isAutoEnable()) return
        if (repository.isPort5555Open()) {
            updateMonitorNotification(this, "Porta 5555 ativa")
            return
        }
        val now = System.currentTimeMillis()
        if (lastAttemptPort == port && now - lastAttemptAt < 10_000L) return
        lastAttemptPort = port
        lastAttemptAt = now

        Log.i(TAG, "Auto-enabling port 5555 from mDNS $host:$port")
        runCatching {
            repository.enable5555(host, port.toString()) { msg -> Log.i(TAG, msg) }
            updateMonitorNotification(this, "Porta 5555 liberada automaticamente!")
        }.onFailure { err ->
            Log.w(TAG, "Auto-enable failed: ${err.message}")
            if (!repository.isPaired() || (err.message?.contains("autenticar", ignoreCase = true) == true) ||
                (err.message?.contains("Pareamento", ignoreCase = true) == true)
            ) {
                repository.markPaired(false)
                updateMonitorNotification(this, "Pareamento necessário para liberar 5555")
                val mdns = discovery.state.value
                if (now - lastPairingNotifAt > 60_000L) {
                    lastPairingNotifAt = now
                    showPairingNotification(this, mdns.pairingHost, mdns.pairingPort)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        super.onDestroy()
        wifiObserver?.let { runCatching { contentResolver.unregisterContentObserver(it) } }
        discovery.stop()
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "AdbEnabler"
        const val CHANNEL_ID = "adb_monitor_channel"
        const val PAIR_CHANNEL_ID = "adb_pairing_channel"
        const val NOTIFICATION_ID = 5555
        const val PAIR_NOTIFICATION_ID = 5556
        const val KEY_PAIR_CODE = "key_pair_code"
        const val EXTRA_PAIR_HOST = "extra_pair_host"
        const val EXTRA_PAIR_PORT = "extra_pair_port"

        fun start(context: Context) {
            val intent = Intent(context, AdbAutoEnableService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AdbAutoEnableService::class.java))
        }

        fun ensureChannel(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "ADB Monitor", NotificationManager.IMPORTANCE_LOW).apply {
                        description = "Monitora a depuração sem fio para liberar a porta 5555 automaticamente"
                    }
                )
            }
            if (nm.getNotificationChannel(PAIR_CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(PAIR_CHANNEL_ID, "Pareamento ADB", NotificationManager.IMPORTANCE_HIGH).apply {
                        description = "Permite digitar o código de pareamento sem fio pela notificação"
                    }
                )
            }
        }

        fun buildMonitorNotification(context: Context, statusText: String): Notification {
            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setContentTitle("ADB 5555 Enabler")
                .setContentText(statusText)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(openApp)
                .build()
        }

        fun updateMonitorNotification(context: Context, statusText: String) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, buildMonitorNotification(context, statusText))
        }

        fun showPairingNotification(context: Context, host: String?, port: Int?) {
            ensureChannel(context)
            val remoteInput = RemoteInput.Builder(KEY_PAIR_CODE)
                .setLabel("Código de 6 dígitos")
                .build()

            val replyIntent = Intent(context, PairingReplyReceiver::class.java).apply {
                putExtra(EXTRA_PAIR_HOST, host ?: "127.0.0.1")
                putExtra(EXTRA_PAIR_PORT, port ?: 0)
            }
            val replyPendingIntent = PendingIntent.getBroadcast(
                context,
                100,
                replyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            val action = NotificationCompat.Action.Builder(
                android.R.drawable.ic_menu_send,
                "Inserir código",
                replyPendingIntent
            ).addRemoteInput(remoteInput).build()

            val portHint = if (port != null && port > 0) "Porta detectada: $port" else "Abra Parear com código e digite aqui"
            val notif = NotificationCompat.Builder(context, PAIR_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Parear ADB sem fio")
                .setContentText(portHint)
                .addAction(action)
                .setAutoCancel(true)
                .build()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(PAIR_NOTIFICATION_ID, notif)
        }
    }
}
