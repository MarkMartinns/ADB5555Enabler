package com.mark.adbenabler.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.Executors

data class MdnsState(
    val connectHost: String? = null,
    val connectPort: Int? = null,
    val pairingHost: String? = null,
    val pairingPort: Int? = null,
    val discovering: Boolean = false
)

class AdbMdnsDiscovery(context: Context) {

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val callbackExecutor = Executors.newSingleThreadExecutor()

    private val _state = MutableStateFlow(MdnsState())
    val state: StateFlow<MdnsState> = _state.asStateFlow()

    private var connectDiscoveryListener: NsdManager.DiscoveryListener? = null
    private var pairingDiscoveryListener: NsdManager.DiscoveryListener? = null
    private var started = false

    @Synchronized
    fun start() {
        if (started) return
        started = true
        _state.update { it.copy(discovering = true) }

        connectDiscoveryListener = createDiscoveryListener(SERVICE_CONNECT, isConnect = true)
        pairingDiscoveryListener = createDiscoveryListener(SERVICE_PAIRING, isConnect = false)

        runCatching {
            nsdManager.discoverServices(SERVICE_CONNECT, NsdManager.PROTOCOL_DNS_SD, connectDiscoveryListener)
        }
        runCatching {
            nsdManager.discoverServices(SERVICE_PAIRING, NsdManager.PROTOCOL_DNS_SD, pairingDiscoveryListener)
        }
    }

    @Synchronized
    fun stop() {
        if (!started) return
        started = false
        connectDiscoveryListener?.let { runCatching { nsdManager.stopServiceDiscovery(it) } }
        pairingDiscoveryListener?.let { runCatching { nsdManager.stopServiceDiscovery(it) } }
        connectDiscoveryListener = null
        pairingDiscoveryListener = null
        _state.value = MdnsState()
    }

    private fun createDiscoveryListener(serviceType: String, isConnect: Boolean): NsdManager.DiscoveryListener {
        return object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                resolve(serviceInfo, isConnect)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                _state.update { current ->
                    if (isConnect) current.copy(connectHost = null, connectPort = null)
                    else current.copy(pairingHost = null, pairingPort = null)
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
    }

    private fun resolve(serviceInfo: NsdServiceInfo, isConnect: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                nsdManager.registerServiceInfoCallback(
                    serviceInfo,
                    callbackExecutor,
                    object : NsdManager.ServiceInfoCallback {
                        override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {}
                        override fun onServiceUpdated(updated: NsdServiceInfo) {
                            if (handleResolved(updated, isConnect)) {
                                runCatching { nsdManager.unregisterServiceInfoCallback(this) }
                            }
                        }
                        override fun onServiceLost() {}
                        override fun onServiceInfoCallbackUnregistered() {}
                    }
                )
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                        handleResolved(resolved, isConnect)
                    }
                })
            }
        }
    }

    private fun handleResolved(info: NsdServiceInfo, isConnect: Boolean): Boolean {
        val port = info.port
        if (port !in 1..65535) return false

        val localAddresses = localDeviceIpv4Set()
        val candidateHosts = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                info.hostAddresses.filterIsInstance<Inet4Address>().forEach { add(it.hostAddress) }
            }
            @Suppress("DEPRECATION")
            (info.host as? Inet4Address)?.hostAddress?.let { add(it) }
        }.filterNotNull()

        val matchedHost = candidateHosts.firstOrNull { it == "127.0.0.1" || it in localAddresses }
            ?: return false

        _state.update { current ->
            if (isConnect) current.copy(connectHost = matchedHost, connectPort = port)
            else current.copy(pairingHost = matchedHost, pairingPort = port)
        }
        return true
    }

    private fun localDeviceIpv4Set(): Set<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .mapNotNull { it.hostAddress }
            .toSet()
    }.getOrDefault(emptySet())

    companion object {
        const val SERVICE_CONNECT = "_adb-tls-connect._tcp."
        const val SERVICE_PAIRING = "_adb-tls-pairing._tcp."
    }
}
