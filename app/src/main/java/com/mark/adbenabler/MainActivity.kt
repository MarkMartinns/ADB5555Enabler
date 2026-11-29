package com.mark.adbenabler

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mark.adbenabler.ui.AdbViewModel
import com.mark.adbenabler.ui.theme.Accent
import com.mark.adbenabler.ui.theme.AdbTheme
import com.mark.adbenabler.ui.theme.Background
import com.mark.adbenabler.ui.theme.Border
import com.mark.adbenabler.ui.theme.Danger
import com.mark.adbenabler.ui.theme.Pending
import com.mark.adbenabler.ui.theme.Success
import com.mark.adbenabler.ui.theme.Surface
import com.mark.adbenabler.ui.theme.SurfaceElevated
import com.mark.adbenabler.ui.theme.TextMuted
import com.mark.adbenabler.ui.theme.TextPrimary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AdbTheme {
                Dashboard()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Dashboard(model: AdbViewModel = viewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var manualHost by rememberSaveable { mutableStateOf("127.0.0.1") }
    var manualConnPort by rememberSaveable { mutableStateOf("") }
    var pairPort by rememberSaveable { mutableStateOf("") }
    var pairCode by rememberSaveable { mutableStateOf("") }

    var showPairing by rememberSaveable { mutableStateOf(!state.paired) }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showConsole by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.detectedPairingPort) {
        state.detectedPairingPort?.let { p ->
            if (pairPort.isBlank()) pairPort = p.toString()
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            model.setBackgroundService(true)
        } else {
            Toast.makeText(context, "Permissão de notificação necessária para o serviço.", Toast.LENGTH_SHORT).show()
        }
    }

    val statusColor by animateColorAsState(
        targetValue = when {
            state.busy -> Pending
            state.port5555Open -> Success
            state.detectedConnectPort != null -> Accent
            else -> Danger
        },
        label = "statusColor"
    )

    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val btnScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "btnScale"
    )

    val activePort = manualConnPort.ifBlank { state.detectedConnectPort?.toString().orEmpty() }
    val activeHost = manualHost.ifBlank { state.detectedConnectHost ?: "127.0.0.1" }

    Surface(color = Background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "ADB 5555",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Surface(color = Accent.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                            Text(
                                "v2.1",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text("AUTO ENABLER · SEM ROOT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                Box(
                    Modifier
                        .size(10.dp)
                        .graphicsLayer { alpha = if (state.busy || state.port5555Open) pulseAlpha else 1f }
                        .background(statusColor, CircleShape)
                )
                IconButton(onClick = { showHelp = !showHelp }) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = "Ajuda", tint = TextMuted)
                }
            }

            // Hero Status Card
            Card(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = Surface)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = if (state.port5555Open) Icons.Rounded.CheckCircle else Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                state.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(state.message, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            label = if (state.port5555Open) "5555 ABERTA" else "5555 FECHADA",
                            color = if (state.port5555Open) Success else Danger
                        )
                        StatusPill(
                            label = when {
                                state.detectedConnectPort != null -> "ADB Wi-Fi :${state.detectedConnectPort}"
                                state.adbWifiEnabled -> "ADB Wi-Fi ON"
                                else -> "ADB Wi-Fi OFF"
                            },
                            color = if (state.detectedConnectPort != null) Accent else TextMuted
                        )
                        state.vpnIp?.let { vpn ->
                            StatusPill(label = "VPN $vpn", color = Success)
                        }
                    }

                    HorizontalDivider(color = Border)

                    val connectTarget = "${state.vpnIp ?: state.localIp}:5555"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("adb", "adb connect $connectTarget"))
                                Toast.makeText(context, "Copiado: adb connect $connectTarget", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "adb connect $connectTarget",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar", tint = Accent, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Primary Action Button — always triggers ADB tcpip:5555
            val primaryColor = when {
                state.busy -> Pending
                state.port5555Open -> Success
                else -> Accent
            }
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    model.enable(activeHost, activePort)
                },
                enabled = !state.busy,
                interactionSource = interaction,
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = Color(0xFF061014)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .graphicsLayer { scaleX = btnScale; scaleY = btnScale }
            ) {
                if (state.busy) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color(0xFF061014), strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Abrindo porta 5555…", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    val btnLabel = when {
                        state.port5555Open -> "Porta 5555 Aberta · Reabrir"
                        activePort.isNotBlank() -> "Abrir Porta 5555 (porta $activePort)"
                        else -> "Abrir Porta 5555"
                    }
                    Text(btnLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = { openDevSettings(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Abrir Opções do Desenvolvedor")
            }

            // Automation Card
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = Surface),
                border = BorderStroke(1.dp, Border)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                        Text("Automação", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Auto-ativar ao ligar ADB Wi-Fi", style = MaterialTheme.typography.bodyMedium)
                            Text("Detecta a porta TLS via mDNS e abre a 5555 sozinho", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Switch(checked = state.autoEnable, onCheckedChange = { model.setAutoEnable(it) })
                    }

                    HorizontalDivider(color = Border)

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Monitorar em segundo plano", style = MaterialTheme.typography.bodyMedium)
                            Text("Mantém serviço leve para liberar 5555 sem abrir o app", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Switch(
                            checked = state.backgroundService,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        return@Switch
                                    }
                                }
                                model.setBackgroundService(wantEnable)
                            }
                        )
                    }
                }
            }

            // Pairing Card (Collapsible)
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = Surface),
                border = BorderStroke(1.dp, Border)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPairing = !showPairing },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pareamento", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            StatusPill(
                                label = if (state.paired) "Autorizado" else "Necessário 1ª vez",
                                color = if (state.paired) Success else Pending
                            )
                        }
                        Icon(
                            if (showPairing) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = TextMuted
                        )
                    }

                    AnimatedVisibility(showPairing) {
                        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            state.detectedPairingPort?.let { p ->
                                StatusPill(label = "Porta de pareamento detectada: $p", color = Accent)
                            }

                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    model.showQuickPairingNotification()
                                    openDevSettings(context)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Parear via Notificação (sem tela dividida)")
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = pairPort,
                                    onValueChange = { pairPort = it.filter(Char::isDigit).take(5) },
                                    label = { Text("Porta") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    enabled = !state.busy,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = pairCode,
                                    onValueChange = { pairCode = it.filter(Char::isDigit).take(6) },
                                    label = { Text("Código (6 dígitos)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    enabled = !state.busy,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }

                            Button(
                                onClick = {
                                    model.pair(state.detectedPairingHost ?: manualHost, pairPort, pairCode)
                                    pairCode = ""
                                },
                                enabled = !state.busy && pairCode.length == 6 && pairPort.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Parear agora")
                            }
                        }
                    }
                }
            }

            // Advanced Manual Override
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = Surface),
                border = BorderStroke(1.dp, Border)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvanced = !showAdvanced },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Avançado (Porta/IP manual)", style = MaterialTheme.typography.titleSmall, color = TextMuted)
                        Icon(
                            if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = TextMuted
                        )
                    }

                    AnimatedVisibility(showAdvanced) {
                        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = manualHost,
                                onValueChange = { manualHost = it },
                                label = { Text("IP do celular (padrão 127.0.0.1)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = manualConnPort,
                                onValueChange = { manualConnPort = it.filter(Char::isDigit).take(5) },
                                label = { Text("Porta de conexão manual (opcional)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Help
            AnimatedVisibility(showHelp) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                    border = BorderStroke(1.dp, Border)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Como funciona a v2.0", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Accent)
                        Text(
                            "1. Na 1ª vez, toque em 'Parear via Notificação', abra Depuração sem fio -> Parear com código e digite os 6 dígitos direto na notificação.\n" +
                                "2. Depois de pareado, sempre que você ligar a Depuração sem fio, o app detecta a porta TLS via mDNS e libera a porta 5555 automaticamente.\n" +
                                "3. Ative 'Monitorar em segundo plano' se quiser que isso ocorra mesmo com o app fechado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }

            // Console
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = Color(0xFF07090D)),
                border = BorderStroke(1.dp, Border)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showConsole = !showConsole },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
                            Text("Console (${state.logs.size})", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium, color = Accent)
                        }
                        if (showConsole && state.logs.isNotEmpty()) {
                            TextButton(onClick = { model.clearLogs() }) {
                                Text("Limpar", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    AnimatedVisibility(showConsole) {
                        Text(
                            text = state.logs.ifEmpty { listOf("Pronto. Aguardando eventos…") }.joinToString("\n"),
                            modifier = Modifier.padding(top = 8.dp),
                            color = Color(0xFFB3C3C0),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun openDevSettings(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
    }.onFailure {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}
