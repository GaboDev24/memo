package com.memo.app.ui.settings

import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.memo.app.BuildConfig
import com.memo.app.cloud.CloudBackupClient
import com.memo.app.data.MemoRepository
import com.memo.app.data.backup.BackupManager
import com.memo.app.data.local.AppSettings
import com.memo.app.data.local.SecurePreferences
import com.memo.app.data.local.SettingsRepository
import com.memo.app.domain.SemverComparator
import com.memo.app.notifications.MemoNotifier
import com.memo.app.scheduling.AlarmScheduler
import com.memo.app.updater.GitHubUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DiagnosticsInfo(
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val nextAlarmLabel: String = "Calculando..."
)

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val diagnostics: DiagnosticsInfo = DiagnosticsInfo(),
    val cloudApiKey: String = "",
    val statusMessage: String? = null,
    val updateAvailableVersion: String? = null,
    val updateProgress: Float? = null,
    val isBusy: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val securePreferences: SecurePreferences,
    private val alarmScheduler: AlarmScheduler,
    private val backupManager: BackupManager,
    private val cloudBackupClient: CloudBackupClient,
    private val repository: MemoRepository,
    private val updater: GitHubUpdater
) : ViewModel() {

    private val localState = MutableStateFlow(
        SettingsUiState(cloudApiKey = securePreferences.getCloudApiKey())
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsFlow,
        localState
    ) { settings, local ->
        val updateAvailable = settings.latestKnownVersion
            .takeIf { it.isNotBlank() && SemverComparator.isNewer(it, BuildConfig.VERSION_NAME) }
        local.copy(
            settings = settings,
            updateAvailableVersion = updateAvailable
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = localState.value
    )

    init {
        refreshDiagnostics()
    }

    fun refreshDiagnostics() {
        viewModelScope.launch {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val ignoringBattery = pm.isIgnoringBatteryOptimizations(context.packageName)
            val nextAlarm = alarmScheduler.getNextScheduledAlarmInfo()
            localState.update {
                it.copy(
                    diagnostics = DiagnosticsInfo(
                        hasNotificationPermission = MemoNotifier.hasNotificationPermission(context),
                        canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms(),
                        isIgnoringBatteryOptimizations = ignoringBattery,
                        nextAlarmLabel = nextAlarm
                    )
                )
            }
        }
    }

    fun setNotificationsMaster(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationsMaster(enabled)
            alarmScheduler.rescheduleAll()
            refreshDiagnostics()
        }
    }

    fun setNoteNotifications(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNoteNotifications(enabled)
            alarmScheduler.rescheduleAll()
        }
    }

    fun setMonthlySummaryNotification(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setMonthlySummaryNotification(enabled)
            alarmScheduler.rescheduleAll()
        }
    }

    fun setFlameLitNotification(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFlameLitNotification(enabled) }
    }

    fun setDefaultWindow(start: Int, end: Int) {
        viewModelScope.launch { settingsRepository.setDefaultWindow(start, end) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDarkTheme(enabled) }
    }

    fun setDebugShortIntervals(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDebugShortIntervals(enabled) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoCheckUpdates(enabled) }
    }

    fun clearMessage() {
        localState.update { it.copy(statusMessage = null) }
    }

    suspend fun exportJson(): String = backupManager.exportToJson()

    fun importJson(raw: String) {
        viewModelScope.launch {
            runCatching { backupManager.importFromJson(raw) }
                .onSuccess { count ->
                    repository.reconcileDays()
                    alarmScheduler.rescheduleAll()
                    alarmScheduler.updateWidgets()
                    localState.update { it.copy(statusMessage = "Backup importado ($count elementos procesados).") }
                }
                .onFailure { err ->
                    localState.update { it.copy(statusMessage = "Error al importar: ${err.message}") }
                }
        }
    }

    fun saveCloudConfig(enabled: Boolean, projectId: String, apiKey: String) {
        viewModelScope.launch {
            securePreferences.setCloudApiKey(apiKey)
            settingsRepository.setCloudConfig(enabled, "memo_db", projectId.trim())
            localState.update {
                it.copy(
                    cloudApiKey = apiKey.trim(),
                    statusMessage = "Configuración de nube guardada de forma cifrada."
                )
            }
        }
    }

    fun uploadToCloud(projectId: String) {
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, statusMessage = null) }
            val json = backupManager.exportToJson()
            cloudBackupClient.uploadBackup(projectId.trim(), json)
                .onSuccess { msg -> localState.update { it.copy(isBusy = false, statusMessage = msg) } }
                .onFailure { err -> localState.update { it.copy(isBusy = false, statusMessage = err.message) } }
        }
    }

    fun restoreFromCloud(projectId: String) {
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, statusMessage = null) }
            cloudBackupClient.downloadLatestBackup(projectId.trim())
                .onSuccess { raw ->
                    val count = backupManager.importFromJson(raw)
                    repository.reconcileDays()
                    alarmScheduler.rescheduleAll()
                    alarmScheduler.updateWidgets()
                    localState.update {
                        it.copy(isBusy = false, statusMessage = "Restaurado desde la nube ($count elementos).")
                    }
                }
                .onFailure { err ->
                    localState.update { it.copy(isBusy = false, statusMessage = err.message) }
                }
        }
    }

    fun checkForUpdatesNow() {
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, statusMessage = null) }
            updater.checkLatestRelease()
                .onSuccess { res ->
                    val msg = if (res.hasUpdate) {
                        "Nueva versión disponible: ${res.latestVersion}"
                    } else {
                        "Tenés la última versión (${BuildConfig.VERSION_NAME})."
                    }
                    localState.update { it.copy(isBusy = false, statusMessage = msg) }
                }
                .onFailure { err ->
                    localState.update { it.copy(isBusy = false, statusMessage = err.message) }
                }
        }
    }

    fun installLatestUpdate() {
        val settings = uiState.value.settings
        if (settings.latestApkUrl.isBlank()) {
            localState.update { it.copy(statusMessage = "No hay enlace de APK en el último release.") }
            return
        }
        if (!updater.canRequestPackageInstalls()) {
            updater.openInstallUnknownAppsSettings()
            localState.update {
                it.copy(statusMessage = "Habilitá 'Instalar apps desconocidas' para Memo y volvé a tocar Instalar.")
            }
            return
        }
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, updateProgress = 0f, statusMessage = null) }
            updater.downloadAndVerify(
                apkUrl = settings.latestApkUrl,
                checksumUrl = settings.latestChecksumUrl,
                onProgress = { p -> localState.update { it.copy(updateProgress = p) } }
            ).onSuccess { file ->
                settingsRepository.saveUpdateCheckResult(
                    checkedAtEpoch = settings.lastUpdateCheckEpoch,
                    version = "",
                    notes = "",
                    apkUrl = "",
                    checksumUrl = ""
                )
                localState.update { it.copy(isBusy = false, updateProgress = null) }
                updater.launchInstaller(file)
            }.onFailure { err ->
                localState.update {
                    it.copy(isBusy = false, updateProgress = null, statusMessage = err.message)
                }
            }
        }
    }
}
