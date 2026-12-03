package com.pluto.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.ui.theme.plutoHeading
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Global application recoverable error state holder.
 * Intended for UI/domain error boundaries; fatal uncaught process exceptions are not masked.
 */
object GlobalCrashReporter {
  val uncaughtError = MutableStateFlow<Throwable?>(null)

  fun triggerError(throwable: Throwable) {
    uncaughtError.value = throwable
  }

  fun clear() {
    uncaughtError.value = null
  }
}

/**
 * Produces a non-sensitive diagnostic summary safe for display in the recovery card.
 */
internal fun sanitizeErrorSummary(throwable: Throwable): String {
  val typeName = throwable::class.simpleName?.takeIf { it.isNotBlank() } ?: "UnexpectedIssue"
  val safeReason = when (throwable) {
    is IllegalStateException -> "Application state became temporarily inconsistent."
    is IllegalArgumentException -> "An invalid value prevented this view from loading."
    is SecurityException -> "A required system security check could not be completed."
    else -> "An unexpected display or data loading error occurred."
  }
  return "Reference: $typeName — $safeReason"
}

/**
 * Builds a sanitized diagnostic report for user clipboard sharing without leaking stack-frame
 * file paths or sensitive financial record values.
 */
internal fun buildSanitizedDiagnosticClipboardText(throwable: Throwable): String {
  val typeName = throwable::class.java.simpleName.ifBlank { "Exception" }
  val topFrame = throwable.stackTrace.firstOrNull()?.let { frame ->
    "${frame.className.substringAfterLast('.')}.${frame.methodName}"
  } ?: "unknown"
  return "Pluto Diagnostic Summary\nType: $typeName\nLocation: $topFrame"
}

/**
 * Recoverable UI Error Boundary Composable.
 * Renders [ErrorRecoveryScreen] when a recoverable error is reported via [GlobalCrashReporter].
 */
@Composable
fun PlutoErrorBoundary(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  val caughtError by GlobalCrashReporter.uncaughtError.collectAsState()

  val activeError = caughtError
  if (activeError == null) {
    Box(modifier = modifier) {
      content()
    }
  } else {
    ErrorRecoveryScreen(
      throwable = activeError,
      onReset = { GlobalCrashReporter.clear() },
      modifier = modifier
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ErrorRecoveryScreen(
  throwable: Throwable,
  onReset: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val scrollState = rememberScrollState()
  var isResetting by remember(throwable) { mutableStateOf(false) }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("error_recovery_screen"),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .navigationBarsPadding()
        .imePadding(),
      contentAlignment = Alignment.Center
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 520.dp)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = PlutoSpacing.xl, vertical = PlutoSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.size(76.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Warning,
              contentDescription = "Error Warning",
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(38.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(PlutoSpacing.xl))

        Text(
          text = "Pluto Encountered an Issue",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.plutoHeading()
        )

        Spacer(modifier = Modifier.height(PlutoSpacing.sm))

        Text(
          text = "Your local transactions, wallets, and budgets remain saved on this device. Return to the main view or copy a diagnostic summary if the problem persists.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = PlutoSpacing.sm)
        )

        Spacer(modifier = Modifier.height(PlutoSpacing.xl))

        PlutoCard(
          shape = PlutoShapes.large,
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
        ) {
          Column(modifier = Modifier.padding(PlutoSpacing.lg)) {
            Text(
              text = "Issue Summary",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(PlutoSpacing.xs))
            Text(
              text = sanitizeErrorSummary(throwable),
              style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Spacer(modifier = Modifier.height(PlutoSpacing.xxl))

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.md),
          verticalArrangement = Arrangement.spacedBy(PlutoSpacing.md)
        ) {
          PlutoButton(
            text = "Copy Summary",
            onClick = {
              val clip = ClipData.newPlainText(
                "Pluto Diagnostic Summary",
                buildSanitizedDiagnosticClipboardText(throwable)
              )
              val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
              clipboard?.setPrimaryClip(clip)
              Toast.makeText(context, "Diagnostic summary copied", Toast.LENGTH_SHORT).show()
            },
            variant = PlutoButtonVariant.OUTLINED,
            leadingIcon = Icons.Rounded.ContentCopy,
            modifier = Modifier
              .weight(1f, fill = true)
              .widthIn(min = 140.dp),
            testTag = "error_copy_log_button"
          )

          PlutoButton(
            text = if (isResetting) "Returning..." else "Return to App",
            onClick = {
              if (!isResetting) {
                isResetting = true
                onReset()
              }
            },
            enabled = !isResetting,
            isLoading = isResetting,
            variant = PlutoButtonVariant.PRIMARY,
            leadingIcon = Icons.Rounded.Refresh,
            modifier = Modifier
              .weight(1f, fill = true)
              .widthIn(min = 140.dp),
            testTag = "error_restart_button"
          )
        }
      }
    }
  }
}
