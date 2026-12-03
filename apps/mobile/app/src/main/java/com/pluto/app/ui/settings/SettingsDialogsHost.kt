package com.pluto.app.ui.settings

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.pluto.app.data.local.AppDatabase
import com.pluto.app.domain.model.ExchangeRate
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.domain.repository.ExchangeRateRepository
import com.pluto.app.domain.repository.UserSettingsRepository
import com.pluto.app.ui.currency.CustomRateOverridesDialog
import com.pluto.app.util.BackupSummary
import com.pluto.app.util.DatabaseBackupService
import com.pluto.app.util.ExpenseExportService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SettingsDialogsHost(
  userSettings: UserSettings,
  showCustomRatesDialog: Boolean,
  onDismissCustomRates: () -> Unit,
  showBackupRestoreDialog: Boolean,
  onDismissBackupRestore: () -> Unit,
  database: AppDatabase?,
  exchangeRateRepository: ExchangeRateRepository?,
  userSettingsRepository: UserSettingsRepository?,
  snackbarHostState: SnackbarHostState,
  coroutineScope: CoroutineScope,
  context: Context
) {
  var activeOverrides by remember { mutableStateOf<List<ExchangeRate>>(emptyList()) }
  var pendingRestoreSummary by remember { mutableStateOf<BackupSummary?>(null) }
  var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
  var isBackupProcessing by remember { mutableStateOf(false) }
  var backupStatusMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(showCustomRatesDialog) {
    if (showCustomRatesDialog && exchangeRateRepository != null) {
      activeOverrides = exchangeRateRepository.getManualOverrides()
    }
  }

  val createBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null && database != null && userSettingsRepository != null && !isBackupProcessing) {
      coroutineScope.launch {
        isBackupProcessing = true
        backupStatusMessage = "Creating portable JSON backup archive..."
        val success = withContext(Dispatchers.IO) {
          val json = DatabaseBackupService.generateBackupJson(database, userSettingsRepository)
          DatabaseBackupService.writeBackupToUri(context, uri, json)
        }
        isBackupProcessing = false
        if (success) {
          backupStatusMessage = "Backup archive saved successfully!"
          snackbarHostState.showSnackbar("Backup archive saved to Google Drive / Files!")
        } else {
          backupStatusMessage = "Failed to save backup file."
          snackbarHostState.showSnackbar("Failed to write backup archive")
        }
      }
    }
  }

  val openRestoreLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null && !isBackupProcessing) {
      coroutineScope.launch {
        isBackupProcessing = true
        val json = withContext(Dispatchers.IO) {
          DatabaseBackupService.readBackupFromUri(context, uri)
        }
        if (json != null) {
          try {
            val summary = withContext(Dispatchers.IO) {
              DatabaseBackupService.parseBackupSummary(json)
            }
            pendingRestoreSummary = summary
            pendingRestoreJson = json
            backupStatusMessage = null
          } catch (_: Exception) {
            backupStatusMessage = "Invalid or corrupted Pluto backup file. Select a valid Pluto JSON archive."
            snackbarHostState.showSnackbar("Invalid Pluto backup archive")
          }
        } else {
          backupStatusMessage = "Could not read selected file."
        }
        isBackupProcessing = false
      }
    }
  }

  if (showCustomRatesDialog && exchangeRateRepository != null) {
    CustomRateOverridesDialog(
      activeOverrides = activeOverrides,
      defaultFromCurrency = userSettings.destinationCurrency,
      defaultToCurrency = userSettings.homeCurrency,
      onDismiss = onDismissCustomRates,
      onSaveOverride = { from, to, rate ->
        coroutineScope.launch {
          try {
            exchangeRateRepository.setManualOverride(from, to, rate)
            activeOverrides = exchangeRateRepository.getManualOverrides()
            snackbarHostState.showSnackbar("Custom rate 1 ${from.code} = $rate ${to.code} active")
          } catch (e: IllegalArgumentException) {
            snackbarHostState.showSnackbar(e.message ?: "Unable to save manual rate override")
          }
        }
      },
      onClearOverride = { from, to ->
        coroutineScope.launch {
          exchangeRateRepository.clearManualOverride(from, to)
          activeOverrides = exchangeRateRepository.getManualOverrides()
          snackbarHostState.showSnackbar("Custom rate cleared. Market rates restored.")
        }
      },
      onSaveOverrideAsync = { from, to, rate, effectiveFrom ->
        try {
          exchangeRateRepository.setManualOverride(
            from = from,
            to = to,
            rate = rate,
            effectiveFrom = effectiveFrom,
            expiresAt = null
          )
          activeOverrides = exchangeRateRepository.getManualOverrides()
          coroutineScope.launch {
            snackbarHostState.showSnackbar("Manual override 1 ${from.code} = $rate ${to.code} saved")
          }
          null
        } catch (e: IllegalArgumentException) {
          e.message ?: "Unable to save manual rate override"
        }
      },
      onClearOverrideAt = { from, to, effectiveFrom ->
        coroutineScope.launch {
          exchangeRateRepository.clearManualOverride(from, to, effectiveFrom)
          activeOverrides = exchangeRateRepository.getManualOverrides()
          snackbarHostState.showSnackbar("Manual rate override removed. Market rates restored.")
        }
      }
    )
  }

  if (showBackupRestoreDialog) {
    BackupRestoreDialog(
      onDismiss = {
        if (!isBackupProcessing) {
          onDismissBackupRestore()
          pendingRestoreSummary = null
          pendingRestoreJson = null
          backupStatusMessage = null
        }
      },
      onCreateBackupClick = {
        if (!isBackupProcessing) {
          createBackupLauncher.launch("pluto_backup_${System.currentTimeMillis()}.json")
        }
      },
      onRestoreBackupClick = {
        if (!isBackupProcessing) {
          openRestoreLauncher.launch(arrayOf("application/json", "*/*"))
        }
      },
      onShareBackupClick = {
        if (!isBackupProcessing && database != null && userSettingsRepository != null) {
          coroutineScope.launch {
            isBackupProcessing = true
            backupStatusMessage = "Preparing portable JSON backup archive..."
            try {
              val backupFile = withContext(Dispatchers.IO) {
                val json = DatabaseBackupService.generateBackupJson(database, userSettingsRepository)
                val cacheDir = File(context.cacheDir, "backups").apply { mkdirs() }
                File(cacheDir, "pluto_backup_${System.currentTimeMillis()}.json").apply {
                  writeText(json, Charsets.UTF_8)
                }
              }
              ExpenseExportService.shareFile(
                context,
                backupFile,
                "application/json",
                "Pluto Backup Archive"
              )
              backupStatusMessage = "Share sheet opened for portable backup archive."
            } catch (_: Exception) {
              backupStatusMessage = "Unable to create backup archive right now."
              snackbarHostState.showSnackbar("Failed to prepare backup archive")
            } finally {
              isBackupProcessing = false
            }
          }
        }
      },
      pendingRestoreSummary = pendingRestoreSummary,
      isProcessing = isBackupProcessing,
      statusMessage = backupStatusMessage,
      onConfirmRestore = { mode ->
        if (!isBackupProcessing && database != null && userSettingsRepository != null && pendingRestoreJson != null) {
          val restorePayload = pendingRestoreJson!!
          coroutineScope.launch {
            isBackupProcessing = true
            val result = withContext(Dispatchers.IO) {
              DatabaseBackupService.restoreBackup(
                database = database,
                userSettingsRepository = userSettingsRepository,
                jsonString = restorePayload,
                mode = mode
              )
            }
            isBackupProcessing = false
            if (result.success) {
              onDismissBackupRestore()
              pendingRestoreSummary = null
              pendingRestoreJson = null
              backupStatusMessage = null
              snackbarHostState.showSnackbar(result.message)
            } else {
              backupStatusMessage = result.message
              snackbarHostState.showSnackbar(result.message)
            }
          }
        }
      }
    )
  }
}
