package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AdhanAlarmScheduler
import com.example.util.AppLog
import com.example.util.LogHeartbeatReceiver
import kotlinx.coroutines.delay

/** Registo do adhan, do mais recente para o mais antigo, para partilhar quando algo falha. */
@Composable
fun LogsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var version by remember { mutableIntStateOf(0) }
    var heartbeat by remember { mutableStateOf(LogHeartbeatReceiver.enabled(context)) }
    val lines = remember(version) { AppLog.read(context).asReversed() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            version++
        }
    }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(colors.background).testTag("logs_screen")) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = colors.primary)
            }
            Text("Logs do adhan", Modifier.weight(1f), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
        }
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Anotar a cada 5 minutos", Modifier.weight(1f), fontWeight = FontWeight.Bold, color = colors.onBackground)
            Switch(checked = heartbeat, onCheckedChange = { heartbeat = it; LogHeartbeatReceiver.setEnabled(context, it); version++ })
        }
        Text(
            "Mostra quanto falta para o adhan. Com o telefone em repouso, o Android pode espaçar para 10 a 15 min.",
            fontSize = 12.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp)
        )
        Button(
            onClick = { AdhanAlarmScheduler.scheduleTest(context, 2); version++ },
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp).testTag("logs_test_btn")
        ) { Text("Testar: tocar daqui a 2 minutos") }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, AppLog.read(context).takeLast(600).joinToString("\n"))
                    context.startActivity(Intent.createChooser(send, "Partilhar logs"))
                },
                modifier = Modifier.weight(1f)
            ) { Text("Partilhar") }
            OutlinedButton(onClick = { AppLog.clear(context); version++ }, modifier = Modifier.weight(1f)) { Text("Limpar") }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (lines.isEmpty()) item { Text("Ainda sem registos.", color = colors.onSurfaceVariant) }
            items(lines) { line ->
                val warning = listOf("ERRO", "ATENÇÃO", "BURACO", "BLOQUEADO", "FECHADA", "SEM alarmes").any { it in line }
                Text(
                    line, fontSize = 11.sp, fontFamily = FontFamily.Monospace, lineHeight = 15.sp,
                    color = if (warning) colors.error else colors.onBackground,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
            }
        }
    }
}
