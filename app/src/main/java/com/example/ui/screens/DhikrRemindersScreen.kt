package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.DhikrReminder
import com.example.util.DhikrReminders
import com.example.util.DhikrService

/** Acrescenta a entrada "Lembretes de dhikr" por cima das configurações. */
@Composable
fun WithDhikrReminders(dhikrs: List<String>, content: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    if (open) {
        BackHandler { open = false }
        RemindersScreen(dhikrs) { open = false }
    } else {
        Column(Modifier.fillMaxSize()) {
            OutlinedButton(
                onClick = { open = true },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .testTag("settings_dhikr_reminders")
            ) {
                Icon(Icons.Default.NotificationsActive, null)
                Spacer(Modifier.width(10.dp))
                Text("Lembretes de dhikr", fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(1f)) { content() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemindersScreen(dhikrs: List<String>, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var version by remember { mutableIntStateOf(0) }
    val reminders = remember(version) { DhikrReminders.list(context) }
    var editing by remember { mutableStateOf<DhikrReminder?>(null) }

    Column(Modifier.fillMaxSize().background(colors.background)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = colors.primary) }
            Text("Lembretes de dhikr", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (reminders.isEmpty()) {
                Text("Ainda não tem lembretes. Por exemplo, um às 08:00 e outro às 18:00.", color = colors.onBackground)
            }
            reminders.forEach { reminder ->
                Surface(
                    onClick = { editing = reminder },
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(reminder.time, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                            Text("${reminder.dhikr} · ${reminder.target}x", fontSize = 13.sp)
                            Text(
                                if (reminder.days == 127) "Todos os dias"
                                else "DSTQQSS".filterIndexed { day, _ -> reminder.days and (1 shl day) != 0 }
                                    .toList().joinToString(" "),
                                fontSize = 12.sp, color = colors.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = reminder.enabled,
                            onCheckedChange = {
                                DhikrReminders.save(context, reminder.copy(enabled = it))
                                version++
                            }
                        )
                    }
                }
            }
            Button(
                onClick = {
                    val id = (reminders.maxOfOrNull { it.id } ?: 0) + 1
                    editing = DhikrReminder(id, if (reminders.isEmpty()) 8 else 18, 0, dhikr = dhikrs.first())
                },
                modifier = Modifier.fillMaxWidth().testTag("add_dhikr_reminder")
            ) { Text("Novo lembrete") }
        }
    }

    editing?.let { original ->
        var draft by remember(original.id) { mutableStateOf(original) }
        val time = rememberTimePickerState(original.hour, original.minute, true)
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Lembrete de dhikr") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeInput(time)
                    Text("Dias")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        "DSTQQSS".forEachIndexed { day, letter ->
                            FilterChip(
                                selected = draft.days and (1 shl day) != 0,
                                onClick = { draft = draft.copy(days = draft.days xor (1 shl day)) },
                                label = { Text(letter.toString()) }
                            )
                        }
                    }
                    Text("Dhikr")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dhikrs.forEach {
                            FilterChip(selected = draft.dhikr == it, onClick = { draft = draft.copy(dhikr = it) }, label = { Text(it) })
                        }
                    }
                    Text("Meta")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(33, 99, 100).forEach {
                            FilterChip(selected = draft.target == it, onClick = { draft = draft.copy(target = it) }, label = { Text("$it") })
                        }
                    }
                    Text("Som")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = draft.adhan, onClick = { draft = draft.copy(adhan = true) }, label = { Text("Adhan") })
                        FilterChip(selected = !draft.adhan, onClick = { draft = draft.copy(adhan = false) }, label = { Text("Som curto") })
                    }
                    TextButton(onClick = {
                        DhikrReminders.save(context, draft.copy(hour = time.hour, minute = time.minute))
                        DhikrService.start(context, draft.id)
                        version++
                    }) { Text("Guardar e testar agora") }
                    TextButton(onClick = {
                        DhikrReminders.delete(context, draft)
                        editing = null
                        version++
                    }) { Text("Apagar lembrete", color = colors.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val saved = draft.copy(hour = time.hour, minute = time.minute, enabled = true)
                    DhikrReminders.save(context, saved)
                    editing = null
                    version++
                    Toast.makeText(context, "Lembrete marcado para as ${saved.time}", Toast.LENGTH_SHORT).show()
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancelar") } }
        )
    }
}
