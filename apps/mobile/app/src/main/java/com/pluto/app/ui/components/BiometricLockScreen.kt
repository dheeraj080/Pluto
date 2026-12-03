package com.pluto.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.ui.theme.plutoHeading
import com.pluto.app.util.BiometricAuthUiState

/**
 * High-security lock screen overlay rendered when biometric authentication is required.
 */
@Composable
fun BiometricLockScreen(
  onUnlockClick: () -> Unit,
  errorMessage: String? = null,
  authState: BiometricAuthUiState = BiometricAuthUiState.Idle,
  onOpenSecuritySettings: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val isAuthenticating = authState is BiometricAuthUiState.Authenticating
  val bannerInfo: Triple<String, Boolean, Boolean>? = when (authState) {
    is BiometricAuthUiState.Error -> Triple(authState.message, true, false)
    is BiometricAuthUiState.Unavailable -> Triple(authState.message, true, authState.canEnroll)
    is BiometricAuthUiState.Cancelled -> Triple(authState.message, false, false)
    is BiometricAuthUiState.Authenticating -> null
    BiometricAuthUiState.Success -> null
    BiometricAuthUiState.Idle -> errorMessage?.takeIf { it.isNotBlank() }?.let { Triple(it, true, false) }
  }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("biometric_lock_screen"),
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
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = PlutoSpacing.xl, vertical = PlutoSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.size(88.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = "Pluto App Locked",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(40.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(PlutoSpacing.xxl))

        Text(
          text = "Pluto is Locked",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
          modifier = Modifier.plutoHeading()
        )

        Spacer(modifier = Modifier.height(PlutoSpacing.sm))

        Text(
          text = "Verify your identity with biometrics or your device PIN, pattern, or password to access your accounts.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = PlutoSpacing.sm)
        )

        if (isAuthenticating) {
          Spacer(modifier = Modifier.height(PlutoSpacing.lg))
          Surface(
            shape = PlutoShapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
              .fillMaxWidth()
              .semantics { liveRegion = LiveRegionMode.Polite }
              .testTag("biometric_authenticating_banner")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PlutoSpacing.md, vertical = PlutoSpacing.sm),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
              )
              Spacer(modifier = Modifier.width(PlutoSpacing.sm))
              Text(
                text = "Waiting for device verification...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
              )
            }
          }
        } else if (bannerInfo != null) {
          val (bannerMessage, isErrorStyle, _) = bannerInfo
          Spacer(modifier = Modifier.height(PlutoSpacing.lg))
          Surface(
            shape = PlutoShapes.medium,
            color = if (isErrorStyle) {
              MaterialTheme.colorScheme.errorContainer
            } else {
              MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier
              .fillMaxWidth()
              .semantics { liveRegion = LiveRegionMode.Polite }
              .testTag("biometric_status_banner")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PlutoSpacing.md, vertical = PlutoSpacing.sm),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
            ) {
              Icon(
                imageVector = if (isErrorStyle) Icons.Rounded.Warning else Icons.Rounded.Info,
                contentDescription = null,
                tint = if (isErrorStyle) {
                  MaterialTheme.colorScheme.onErrorContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = bannerMessage,
                style = MaterialTheme.typography.bodySmall,
                color = if (isErrorStyle) {
                  MaterialTheme.colorScheme.onErrorContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(PlutoSpacing.xxl))

        val ctaText = when (authState) {
          is BiometricAuthUiState.Authenticating -> "Verifying..."
          is BiometricAuthUiState.Cancelled,
          is BiometricAuthUiState.Error -> "Try Again"
          is BiometricAuthUiState.Unavailable -> "Check Lock Status"
          else -> "Unlock with Biometrics or PIN"
        }

        PlutoButton(
          text = ctaText,
          onClick = onUnlockClick,
          enabled = !isAuthenticating,
          isLoading = isAuthenticating,
          variant = PlutoButtonVariant.PRIMARY,
          leadingIcon = Icons.Rounded.Fingerprint,
          modifier = Modifier.fillMaxWidth(),
          testTag = "unlock_biometric_button"
        )

        if (bannerInfo?.third == true && onOpenSecuritySettings != null) {
          Spacer(modifier = Modifier.height(PlutoSpacing.md))
          PlutoButton(
            text = "Open Device Security Settings",
            onClick = onOpenSecuritySettings,
            variant = PlutoButtonVariant.OUTLINED,
            leadingIcon = Icons.Rounded.Settings,
            modifier = Modifier.fillMaxWidth(),
            testTag = "biometric_security_settings_button"
          )
        }
      }
    }
  }
}
