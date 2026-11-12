package com.mark.adbenabler

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mark.adbenabler.ui.AdbViewModel
import com.mark.adbenabler.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AdbTheme { Dashboard() } }
    }
}

@Composable private fun Dashboard(model: AdbViewModel = viewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    var host by rememberSaveable { mutableStateOf("127.0.0.1") }
    var pairPort by rememberSaveable { mutableStateOf("") }
    var connectionPort by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var help by rememberSaveable { mutableStateOf(false) }
    var console by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tint by animateColorAsState(if (state.busy) Pending else if (state.ready) Success else Accent, label = "status")
    val pulse = rememberInfiniteTransition(label = "pulse")
    val alpha by pulse.animateFloat(0.35f, 1f, infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "alpha")
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .96f else 1f, spring(dampingRatio = .65f), label = "press")
    Surface(color = Background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ADB 5555", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("ENABLER", style = MaterialTheme.typography.labelMedium, color = Accent)
                }
                Box(Modifier.size(9.dp).graphicsLayer { this.alpha = if (state.busy || state.ready) alpha else 1f }.background(tint, CircleShape))
                IconButton(onClick = { help = !help }) { Icon(Icons.Rounded.HelpOutline, "Ajuda") }
            }
            Surface(shape = MaterialTheme.shapes.small, color = Accent.copy(alpha = .08f)) {
                Text("SEM ROOT · Android 11 ou superior", Modifier.padding(12.dp), color = Accent, style = MaterialTheme.typography.labelMedium)
            }
            Card(border = BorderStroke(1.dp, tint.copy(alpha = .20f)), colors = CardDefaults.cardColors(containerColor = Surface)) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(if (state.ready) Icons.Rounded.CheckCircle else Icons.Rounded.Wifi, null, tint = tint, modifier = Modifier.size(32.dp))
                    Text(state.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB5BBC8))
                    HorizontalDivider(color = Color.White.copy(alpha = .07f))
                    Text("IP local  ·  "+state.ip, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); model.act(false, host, pairPort, connectionPort, code) }, enabled = !state.busy, interactionSource = interaction, shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.buttonColors(containerColor = tint), modifier = Modifier.fillMaxWidth().height(88.dp).graphicsLayer { scaleX = scale; scaleY = scale }) {
                if (state.busy) { CircularProgressIndicator(Modifier.size(24.dp), color = Color.Black, strokeWidth = 2.dp) }
                else { Icon(Icons.Rounded.PowerSettingsNew, null, Modifier.size(30.dp)); Spacer(Modifier.width(12.dp)); Text("Ativar porta 5555", style = MaterialTheme.typography.titleMedium) }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Surface)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Conexão autorizada", style = MaterialTheme.typography.titleMedium)
                    Text("As portas de pareamento e conexão são diferentes. Copie cada uma da tela do Android.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFB5BBC8))
                    OutlinedTextField(host, { host = it }, label = { Text("IP deste celular") }, singleLine = true, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(connectionPort, { connectionPort = it.filter(Char::isDigit).take(5) }, label = { Text("Porta de conexão sem fio") }, singleLine = true, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(pairPort, { pairPort = it.filter(Char::isDigit).take(5) }, label = { Text("Porta de pareamento") }, singleLine = true, enabled = !state.busy, modifier = Modifier.weight(1f))
                        OutlinedTextField(code, { code = it.filter(Char::isDigit).take(6) }, label = { Text("Código de 6 dígitos") }, singleLine = true, enabled = !state.busy, modifier = Modifier.weight(1f))
                    }
                    OutlinedButton(onClick = { model.act(true, host, pairPort, connectionPort, code); code = "" }, enabled = !state.busy && code.length == 6 && pairPort.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Parear com o Android") }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Surface)) {
                Column(Modifier.padding(20.dp)) {
                    TextButton(onClick = { help = !help }) { Icon(Icons.Rounded.Info, null); Spacer(Modifier.width(10.dp)); Text("Como ativar sem root") }
                    AnimatedVisibility(help) { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("1. Ative as Opções do desenvolvedor tocando sete vezes em Número da versão nas informações do software.\n\n2. Conecte-se ao Wi-Fi e ative Depuração sem fio nas Opções do desenvolvedor.\n\n3. Abra este app e Configurações em tela dividida. No Android, toque em Parear dispositivo com código. Copie a porta e os seis dígitos. Mantenha o diálogo aberto até concluir o pareamento.\n\n4. Volte à tela principal de Depuração sem fio e copie a porta de Endereço IP e porta para Porta de conexão sem fio. Essa porta não é a de pareamento.\n\n5. Toque em Ativar porta 5555. Se o loopback falhar, use o IP do próprio celular. Após reiniciar, pode ser necessário repetir a ativação.", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }.onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }) { Text("Abrir opções do desenvolvedor") }
                        Text("Conecte somente computadores de confiança. A porta aceita clientes autorizados no Android; não encaminhe 5555 no roteador.", style = MaterialTheme.typography.bodySmall)
                    } }
                }
            }
            Surface(color = Color.Black, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(16.dp)) {
                    TextButton(onClick = { console = !console }) { Text(if (console) "− Console" else "+ Console", color = Accent, fontFamily = FontFamily.Monospace) }
                    AnimatedVisibility(console) { Text(state.logs.ifEmpty { listOf("Pronto. Nenhum comando executado.") }.joinToString("\n"), color = Color(0xFFAAB9B7), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}
