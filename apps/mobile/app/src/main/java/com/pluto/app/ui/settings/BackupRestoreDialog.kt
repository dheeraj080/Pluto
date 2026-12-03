package com.pluto.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.components.PlutoCard
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.util.BackupSummary
import com.pluto.app.util.RestoreMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dialog enabling offline-first backup creation, Google Drive / local SAF exports,
 * and conflict-free restore validation with explicit destructive confirmation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupRestoreDialog(
  onDismiss: () -> Unit,
  onCreateBackupClick: () -> Unit,
  onRestoreBackupClick: () -> Unit,
  onShareBackupClick: () -> Unit,
  pendingRestoreSummary: BackupSummary? = null,
  isProcessing: Boolean = false,
  statusMessage: String? = null,
  onConfirmRestore: (RestoreMode) -> Unit = {}
) {
  val dateFormat = remember { SimpleDateFormat("MMM d, yyyy 'at' HH:mm", Locale.US) }
  var confirmReplacePending by remember(pendingRestoreSummary) { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = { if (!isProcessing) onDismiss() },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.CloudUpload,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = if (pendingRestoreSummary != null) "Restore Data" else "Backup & Restore",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .imePadding()
          .navigationBarsPadding()
      ) {
        if (pendingRestoreSummary != null) {
          Text(
            text = "Backup Archive Verified",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Archive created on ${dateFormat.format(Date(pendingRestoreSummary.exportedAt))}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(14.dp))

          PlutoCard(
            shape = PlutoShapes.medium,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              BackupCountRow("Expenses", "${pendingRestoreSummary.expenseCount} records")
              BackupCountRow("Wallets", "${pendingRestoreSummary.walletCount} accounts")
              BackupCountRow("Ledger Transactions", "${pendingRestoreSummary.transactionCount} entries")
              BackupCountRow("Manual Overrides", "${pendingRestoreSummary.manualRateCount} rules")
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("Home Currency", style = MaterialTheme.typography.bodyMedium)
                Text(
                  text = pendingRestoreSummary.homeCurrency,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }
          }

          if (!statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            BackupStatusBanner(message = statusMessage)
          }

          Spacer(modifier = Modifier.height(16.dp))

          if (confirmReplacePending) {
            Surface(
              shape = PlutoShapes.medium,
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("restore_replace_confirm_banner")
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                  )
                  Text(
                    text = "Confirm Replace All Data",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                  )
                }
                Text(
                  text = "This permanently deletes your current expenses, wallets, transactions, and manual exchange rates on this device before restoring this archive.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer
                )
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm),
                  verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
                ) {
                  PlutoButton(
                    text = "Cancel",
                    onClick = { confirmReplacePending = false },
                    enabled = !isProcessing,
                    variant = PlutoButtonVariant.OUTLINED,
                    testTag = "restore_cancel_replace_button",
                    modifier = Modifier
                      .weight(1f)
                      .widthIn(min = 112.dp)
                  )
                  PlutoButton(
                    text = "Replace All",
                    onClick = {
                      confirmReplacePending = false
                      onConfirmRestore(RestoreMode.REPLACE)
                    },
                    enabled = !isProcessing,
                    variant = PlutoButtonVariant.DESTRUCTIVE,
                    testTag = "restore_confirm_replace_button",
                    modifier = Modifier
                      .weight(1f)
                      .widthIn(min = 128.dp)
                  )
                }
              }
            }
          } else {
            Text(
              text = "Choose how to apply this backup:",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm),
              verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
            ) {
              PlutoButton(
                text = "Merge Data",
                onClick = { onConfirmRestore(RestoreMode.MERGE) },
                enabled = !isProcessing,
                variant = PlutoButtonVariant.OUTLINED,
                testTag = "restore_merge_button",
                modifier = Modifier
                  .weight(1f)
                  .widthIn(min = 128.dp)
              )
              PlutoButton(
                text = "Replace All",
                onClick = { confirmReplacePending = true },
                enabled = !isProcessing,
                variant = PlutoButtonVariant.PRIMARY,
                testTag = "restore_replace_button",
                modifier = Modifier
                  .weight(1f)
                  .widthIn(min = 128.dp)
              )
            }
          }
        } else {
          Text(
            text = "Pluto keeps your financial records stored on this device. Export a portable JSON archive anytime to back up via Files or Google Drive.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(10.dp))

          Surface(
            shape = PlutoShapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("backup_contents_summary")
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Text(
                text = "Included in archive",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "• Expenses, categories, notes, and receipt references\n• Currency wallets and ledger transactions\n• Manual exchange-rate overrides and cached FX rates\n• Currencies, caps, budgets, and app preferences",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Note: Backup files are plain, unencrypted JSON—store them in a trusted location.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          if (!statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            BackupStatusBanner(message = statusMessage)
          }

          Spacer(modifier = Modifier.height(16.dp))

          PlutoButton(
            text = "Save Backup (Google Drive / Files)",
            onClick = onCreateBackupClick,
            enabled = !isProcessing,
            variant = PlutoButtonVariant.PRIMARY,
            leadingIcon = Icons.Rounded.FileUpload,
            testTag = "create_backup_file_button",
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(10.dp))

          PlutoButton(
            text = "Share Backup Archive",
            onClick = onShareBackupClick,
            enabled = !isProcessing,
            variant = PlutoButtonVariant.OUTLINED,
            leadingIcon = Icons.Rounded.Share,
            testTag = "share_backup_button",
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(10.dp))

          PlutoButton(
            text = "Restore from Backup File",
            onClick = onRestoreBackupClick,
            enabled = !isProcessing,
            variant = PlutoButtonVariant.OUTLINED,
            leadingIcon = Icons.Rounded.FileDownload,
            testTag = "open_restore_file_button",
            modifier = Modifier.fillMaxWidth()
          )
        }

        if (isProcessing) {
          Spacer(modifier = Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text("Processing backup...", style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    },
    confirmButton = {
      PlutoButton(
        text = "Done",
        onClick = onDismiss,
        enabled = !isProcessing,
        variant = PlutoButtonVariant.GHOST,
        testTag = "close_backup_dialog_button"
      )
    }
  )
}

@Composable
private fun BackupCountRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium)
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium.merge(PlutoNumericStyle),
      fontWeight = FontWeight.Bold
    )
  }
}

@Composable
private fun BackupStatusBanner(message: String) {
  Surface(
    shape = PlutoShapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier
      .fillMaxWidth()
      .semantics { liveRegion = LiveRegionMode.Polite }
      .testTag("backup_status_banner")
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(10.dp)
    )
  }
}
