package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AdhanReliability
import com.example.util.KeepAliveService

/** Aviso na Home enquanto o telefone puder calar o adhan com a app fechada. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AdhanWarningCard(adhanEnabled: Boolean) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ummah_prefs", 0) }
    var dismissed by remember { mutableStateOf(prefs.getBoolean("adhan_warning_dismissed", false)) }
    // Volta a verificar quando a pessoa regressa das definições do telefone
    val focused = LocalWindowInfo.current.isWindowFocused
    val unrestricted = remember(focused) { AdhanReliability.batteryUnrestricted(context) }
    if (!adhanEnabled || dismissed || unrestricted) return

    val colors = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth().testTag("adhan_warning_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Adhan com a app fechada",
                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer
            )
            Text(
                "O telefone pode calar o adhan para poupar bateria. Permita que a Ummah funcione sem restrições.",
                fontSize = 13.sp, color = colors.onPrimaryContainer
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    prefs.edit().putBoolean("adhan_warning_dismissed", true).apply()
                    dismissed = true
                }) { Text("Agora não", color = colors.onPrimaryContainer) }
                Button(onClick = { AdhanReliability.askBatteryExemption(context) }) { Text("Permitir") }
            }
        }
    }
}

/** Estado do adhan em Definições: o que falta permitir e quando toca. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AdhanStatusCard(adhanEnabled: Boolean, advanceMinutes: Int) {
    val context = LocalContext.current
    val focused = LocalWindowInfo.current.isWindowFocused
    val notifications = remember(focused) { AdhanReliability.notificationsAllowed(context) }
    val exact = remember(focused) { AdhanReliability.exactAlarmsAllowed(context) }
    val battery = remember(focused) { AdhanReliability.batteryUnrestricted(context) }
    val next = remember(focused, adhanEnabled, advanceMinutes) { AdhanReliability.nextAlarm(context) }
    val last = remember(focused) { AdhanReliability.lastAlarm(context) }
    val colors = MaterialTheme.colorScheme

    Card(
        Modifier.fillMaxWidth().testTag("adhan_status_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Adhan com a app fechada", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
            StatusRow("Notificações", notifications) { AdhanReliability.openNotificationSettings(context) }
            StatusRow("Alarmes à hora exata", exact) { AdhanReliability.openExactAlarmSettings(context) }
            StatusRow("Bateria sem restrições", battery) { AdhanReliability.askBatteryExemption(context) }
            var keepAlive by remember { mutableStateOf(KeepAliveService.enabled(context)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Manter o adhan ativo", fontSize = 14.sp, color = colors.onSurface)
                    Text(
                        "Mostra uma notificação fixa para o telefone não fechar a app.",
                        fontSize = 12.sp, color = colors.onSurfaceVariant
                    )
                }
                Switch(
                    checked = keepAlive,
                    onCheckedChange = { keepAlive = it; KeepAliveService.setEnabled(context, it) },
                    modifier = Modifier.testTag("keep_alive_switch")
                )
            }
            Text(
                "Em alguns telefones (ZTE, Tecno, Infinix, itel, Xiaomi, Oppo, Vivo, Huawei) é preciso ligar também o arranque automático da Ummah.",
                fontSize = 12.sp, color = colors.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { AdhanReliability.openAutoStartSettings(context) },
                modifier = Modifier.fillMaxWidth().testTag("adhan_autostart_btn")
            ) { Text("Abrir arranque automático") }
            Text("Próximo alarme: ${next ?: "nenhum"}", fontSize = 13.sp, color = colors.onSurface)
            Text("Último alarme recebido: ${last ?: "ainda nenhum"}", fontSize = 13.sp, color = colors.onSurface)
        }
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (ok) Icons.Default.CheckCircle else Icons.Default.Error,
            if (ok) "Permitido" else "Falta permitir",
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(label, Modifier.weight(1f), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
        if (!ok) TextButton(onClick = onFix) { Text("Permitir") }
    }
}
