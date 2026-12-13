package com.memo.app.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.memo.app.BuildConfig
import com.memo.app.ui.theme.MemoColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshDiagnostics() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportJson()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (raw != null) viewModel.importJson(raw)
        }
    }

    var cloudProjectId by remember(state.settings.cloudStorageProjectId) {
        mutableStateOf(state.settings.cloudStorageProjectId)
    }
    var cloudApiKey by remember(state.cloudApiKey) { mutableStateOf(state.cloudApiKey) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Ajustes", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        }

        state.statusMessage?.let { msg ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MemoColors.RedPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Banner de actualización si hay nueva versión
        state.updateAvailableVersion?.let { newVer ->
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MemoColors.RedPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Nueva versión disponible: $newVer",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (state.settings.latestReleaseNotes.isNotBlank()) {
                            Text(
                                text = state.settings.latestReleaseNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        state.updateProgress?.let { p ->
                            LinearProgressIndicator(
                                progress = { p },
                                color = MemoColors.RedPrimary,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Button(
                            onClick = viewModel::installLatestUpdate,
                            enabled = !state.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = MemoColors.RedPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Instalar $newVer")
                        }
                    }
                }
            }
        }

        // Notificaciones
        item {
            SettingsCard(title = "Notificaciones") {
                SwitchRow(
                    label = "Notificaciones generales",
                    checked = state.settings.notificationsMasterEnabled,
                    onCheckedChange = viewModel::setNotificationsMaster
                )
                SwitchRow(
                    label = "Recordatorios de notas",
                    checked = state.settings.noteNotificationsEnabled,
                    onCheckedChange = viewModel::setNoteNotifications
                )
                SwitchRow(
                    label = "Resumen mensual (día 1)",
                    checked = state.settings.monthlySummaryNotificationEnabled,
                    onCheckedChange = viewModel::setMonthlySummaryNotification
                )
                SwitchRow(
                    label = "Aviso silencioso al prender llama",
                    checked = state.settings.flameLitNotificationEnabled,
                    onCheckedChange = viewModel::setFlameLitNotification
                )
            }
        }

        // Diagnóstico de permisos y alarmas
        item {
            SettingsCard(title = "Diagnóstico de alarmas") {
                Text(
                    text = "Próxima alarma: ${state.diagnostics.nextAlarmLabel}",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Permiso notificaciones: ${if (state.diagnostics.hasNotificationPermission) "Activo" else "Falta otorgar"}",
                    color = if (state.diagnostics.hasNotificationPermission) MaterialTheme.colorScheme.onSurfaceVariant else MemoColors.RedPrimary
                )
                if (!state.diagnostics.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OutlinedButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Otorgar permiso de notificaciones")
                    }
                }
                Text(
                    text = "Alarmas exactas: ${if (state.diagnostics.canScheduleExactAlarms) "Permitidas" else "Restringidas"}",
                    color = if (state.diagnostics.canScheduleExactAlarms) MaterialTheme.colorScheme.onSurfaceVariant else MemoColors.RedPrimary
                )
                if (!state.diagnostics.canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    OutlinedButton(onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    }) {
                        Text("Habilitar alarmas exactas")
                    }
                }
                Text(
                    text = "Batería sin restricciones: ${if (state.diagnostics.isIgnoringBatteryOptimizations) "Sí" else "No (recomendado excluir)"}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!state.diagnostics.isIgnoringBatteryOptimizations) {
                    OutlinedButton(onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    }) {
                        Text("Excluir de optimización de batería")
                    }
                }
            }
        }

        // Apariencia y Debug
        item {
            SettingsCard(title = "Preferencias y pruebas") {
                SwitchRow(
                    label = "Tema oscuro",
                    checked = state.settings.darkThemeEnabled,
                    onCheckedChange = viewModel::setDarkTheme
                )
                SwitchRow(
                    label = "Modo debug: intervalos cortos (1-5 min)",
                    checked = state.settings.debugShortIntervalsEnabled,
                    onCheckedChange = viewModel::setDebugShortIntervals
                )
            }
        }

        // Backup local JSON
        item {
            SettingsCard(title = "Backup local (JSON)") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("memo-backup.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Exportar")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Importar")
                    }
                }
            }
        }

        // Nube opcional
        item {
            SettingsCard(title = "Nube (opcional, desactivada por defecto)") {
                OutlinedTextField(
                    value = cloudProjectId,
                    onValueChange = { cloudProjectId = it },
                    label = { Text("ID de proyecto Storage") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cloudApiKey,
                    onValueChange = { cloudApiKey = it },
                    label = { Text("X-API-KEY (se guarda cifrada)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { viewModel.saveCloudConfig(true, cloudProjectId, cloudApiKey) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar credenciales cifradas")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.uploadToCloud(cloudProjectId) },
                        enabled = !state.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = MemoColors.RedPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Respaldar")
                    }
                    OutlinedButton(
                        onClick = { viewModel.restoreFromCloud(cloudProjectId) },
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restaurar")
                    }
                }
            }
        }

        // Actualizaciones desde GitHub
        item {
            val lastCheck = if (state.settings.lastUpdateCheckEpoch > 0L) {
                SimpleDateFormat("dd/MM HH:mm", Locale("es", "AR"))
                    .format(Date(state.settings.lastUpdateCheckEpoch))
            } else {
                "Nunca"
            }
            SettingsCard(title = "Actualizaciones (GitHub Releases)") {
                Text(
                    text = "Versión instalada: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Última revisión: $lastCheck",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
                SwitchRow(
                    label = "Buscar actualizaciones automáticamente",
                    checked = state.settings.autoCheckUpdatesEnabled,
                    onCheckedChange = viewModel::setAutoCheckUpdates
                )
                OutlinedButton(
                    onClick = viewModel::checkForUpdatesNow,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Buscar ahora")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = MemoColors.RedPrimary)
        )
    }
}
