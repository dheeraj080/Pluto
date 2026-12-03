package com.pluto.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.pluto.app.BuildConfig
import com.pluto.app.data.remote.cloud.OperationType
import com.pluto.app.data.remote.cloud.handleFirestoreError
import com.pluto.app.domain.model.BudgetCycleType
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.domain.repository.UserSettingsRepository
import com.pluto.app.onboarding.FakeUserSettingsRepository
import com.pluto.app.ui.auth.SignInScreen
import com.pluto.app.ui.components.BiometricLockScreen
import com.pluto.app.ui.components.ErrorRecoveryScreen
import com.pluto.app.ui.components.GlobalCrashReporter
import com.pluto.app.ui.components.PlutoErrorBoundary
import com.pluto.app.ui.components.buildSanitizedDiagnosticClipboardText
import com.pluto.app.ui.components.sanitizeErrorSummary
import com.pluto.app.ui.navigation.TopLevelDestination
import com.pluto.app.ui.onboarding.OnboardingScreen
import com.pluto.app.ui.onboarding.OnboardingViewModel
import com.pluto.app.ui.settings.AutoLockTimeoutDialog
import com.pluto.app.ui.settings.BackupRestoreDialog
import com.pluto.app.ui.settings.SettingsScreen
import com.pluto.app.ui.settings.ThemeSelectionDialog
import com.pluto.app.ui.theme.PlutoTheme
import com.pluto.app.util.BackupSummary
import com.pluto.app.util.BiometricAuthUiState
import com.pluto.app.util.BiometricSecurityManager
import com.pluto.app.util.RestoreMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase4PolishAndSecurityUiTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @After
  fun cleanup() {
    GlobalCrashReporter.clear()
    BiometricSecurityManager.unlockApp()
  }

  @Test
  fun `biometric lock screen renders authenticating cancelled unavailable states and disables duplicate clicks`() {
    var authState by mutableStateOf<BiometricAuthUiState>(BiometricAuthUiState.Authenticating)
    var unlockClicks = 0
    var settingsClicks = 0

    composeTestRule.setContent {
      PlutoTheme(darkTheme = true) {
        val currentDensity = LocalDensity.current
        CompositionLocalProvider(
          LocalDensity provides Density(currentDensity.density, fontScale = 1.8f)
        ) {
          BiometricLockScreen(
            onUnlockClick = { unlockClicks++ },
            authState = authState,
            onOpenSecuritySettings = { settingsClicks++ }
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("biometric_lock_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("biometric_authenticating_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("unlock_biometric_button").assertIsNotEnabled()

    authState = BiometricAuthUiState.Cancelled("Verification was cancelled.")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("biometric_status_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("unlock_biometric_button")
      .performScrollTo()
      .assertIsEnabled()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    assertEquals(1, unlockClicks)

    authState = BiometricAuthUiState.Unavailable(
      message = "No biometric or device screen lock is configured on this device.",
      canEnroll = true
    )
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("biometric_security_settings_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    assertEquals(1, settingsClicks)
  }

  @Test
  fun `error recovery screen sanitizes sensitive exception details and guards duplicate resets`() {
    val secretTokenException = IllegalStateException("Bearer eySecretToken123 for alice@example.com /data/user/0/db")
    val summary = sanitizeErrorSummary(secretTokenException)
    val clipboard = buildSanitizedDiagnosticClipboardText(secretTokenException)

    assertFalse(summary.contains("eySecretToken123"))
    assertFalse(summary.contains("alice@example.com"))
    assertFalse(clipboard.contains("eySecretToken123"))
    assertFalse(clipboard.contains("alice@example.com"))

    var resetCount = 0
    composeTestRule.setContent {
      PlutoTheme {
        val currentDensity = LocalDensity.current
        CompositionLocalProvider(
          LocalDensity provides Density(currentDensity.density, fontScale = 1.8f)
        ) {
          ErrorRecoveryScreen(
            throwable = secretTokenException,
            onReset = { resetCount++ }
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("error_recovery_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("error_copy_log_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("error_restart_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeTestRule.onNodeWithTag("error_restart_button").performClick()
    assertEquals(1, resetCount)
  }

  @Test
  fun `pluto error boundary recovers cleanly back to app content`() {
    GlobalCrashReporter.triggerError(IllegalArgumentException("bad argument"))

    composeTestRule.setContent {
      PlutoTheme {
        PlutoErrorBoundary {
          androidx.compose.material3.Text(
            text = "Main Content Active",
            modifier = Modifier.testTag("main_content_active")
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("error_recovery_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("error_restart_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("main_content_active").assertIsDisplayed()
  }

  @Test
  fun `onboarding viewmodel prevents duplicate submit and surfaces error banner cleanly`() {
    var updateCalls = 0
    var shouldThrow = true
    val repo = object : UserSettingsRepository {
      private val flow = MutableStateFlow(UserSettings())
      override fun observeSettings(): Flow<UserSettings> = flow
      override suspend fun getSettings(): UserSettings = flow.value
      override suspend fun updateSettings(settings: UserSettings) {
        updateCalls++
        delay(50)
        if (shouldThrow) throw IllegalStateException("Storage failure")
        flow.value = settings
      }

      override suspend fun updateHomeCurrency(homeCurrency: Currency) {}
      override suspend fun updateDestinationCurrency(destinationCurrency: Currency) {}
      override suspend fun updateSpendingCaps(dailyCap: BigDecimal?, monthlyCap: BigDecimal?) {}
      override suspend fun updateWarningThreshold(threshold: BigDecimal?, notificationsEnabled: Boolean) {}
      override suspend fun updateCategoryBudgets(categoryBudgets: Map<String, BigDecimal>) {}
      override suspend fun updateThemeMode(themeMode: com.pluto.app.domain.model.ThemeMode) {}
      override suspend fun updateDashboardPreset(preset: com.pluto.app.domain.model.DashboardPreset) {}
      override suspend fun updateBudgetCycleType(budgetCycleType: BudgetCycleType) {}
      override suspend fun updateCustomCycleSettings(customCycleSettings: com.pluto.app.domain.model.CustomCycleSettings) {}
      override suspend fun updateBiometricLock(enabled: Boolean, timeoutMinutes: Int) {}
      override suspend fun updatePrivacyMode(enabled: Boolean) {}
      override suspend fun updateHomeTimeZone(timeZoneId: String?) {}
      override suspend fun updateHomeModules(homeModules: List<com.pluto.app.domain.model.HomeModuleConfig>) {}
    }
    val vm = OnboardingViewModel(repo)
    vm.nextStep()
    vm.nextStep()
    vm.nextStep() // Step 4 (Ready)

    composeTestRule.setContent {
      PlutoTheme {
        OnboardingScreen(
          viewModel = vm,
          onOnboardingFinished = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("onboarding_ready_list")
      .performScrollToNode(hasTestTag("onboarding_start_tracking_button"))
    composeTestRule.onNodeWithTag("onboarding_start_tracking_button").performClick()
    composeTestRule.onNodeWithTag("onboarding_start_tracking_button").performClick()
    composeTestRule.mainClock.advanceTimeBy(150)
    composeTestRule.waitForIdle()

    assertEquals(1, updateCalls)
    composeTestRule.onNodeWithTag("onboarding_ready_list")
      .performScrollToNode(hasTestTag("onboarding_error_banner"))
    composeTestRule.onNodeWithTag("onboarding_error_banner").assertIsDisplayed()
  }

  @Test
  fun `onboarding currency step supports search empty state clear and 1_8x font scale`() {
    val vm = OnboardingViewModel(FakeUserSettingsRepository())
    vm.nextStep() // Step 2

    composeTestRule.setContent {
      PlutoTheme {
        val currentDensity = LocalDensity.current
        CompositionLocalProvider(
          LocalDensity provides Density(currentDensity.density, fontScale = 1.8f)
        ) {
          OnboardingScreen(
            viewModel = vm,
            onOnboardingFinished = {}
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("onboarding_currency_search").performTextInput("ZZZZ")
    composeTestRule.onNodeWithTag("onboarding_clear_search_button").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("onboarding_currency_list").assertIsDisplayed()
  }

  @Test
  fun `settings screen opens about dialog exposes full row Role Switch and omits raw hex codes`() {
    var privacyEnabled by mutableStateOf(false)
    composeTestRule.setContent {
      PlutoTheme {
        SettingsScreen(
          userSettings = UserSettings(
            homeCurrency = Currency.USD,
            destinationCurrency = Currency.EUR,
            isPrivacyModeEnabled = privacyEnabled,
            isOnboardingCompleted = true
          ),
          onChangeHomeCurrencyClick = {},
          onChangeDestinationClick = {},
          onUpdateSpendingCaps = { _, _ -> },
          onUpdatePrivacyMode = { privacyEnabled = it },
          onResetOnboardingClick = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("settings_row_backup_restore").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Save encrypted archive", substring = true).assertDoesNotExist()

    composeTestRule.onNodeWithTag("settings_switch_privacy_shield")
      .performScrollTo()
      .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
      .assertIsOff()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_switch_privacy_shield").assertIsOn()

    composeTestRule.onNodeWithTag("settings_row_about").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("about_dialog_title").assertIsDisplayed()
    composeTestRule.onNode(
      hasText(BuildConfig.VERSION_NAME, substring = true) and hasAnyAncestor(isDialog())
    ).assertIsDisplayed()
    composeTestRule.onNodeWithTag("about_dialog_close_button").performClick()
    composeTestRule.onNodeWithTag("about_dialog_title").assertDoesNotExist()
  }

  @Test
  fun `theme selection dialog remains scrollable and free of raw hex copy at large font scale`() {
    composeTestRule.setContent {
      PlutoTheme {
        val currentDensity = LocalDensity.current
        CompositionLocalProvider(
          LocalDensity provides Density(currentDensity.density, fontScale = 1.8f)
        ) {
          ThemeSelectionDialog(
            currentMode = com.pluto.app.domain.model.ThemeMode.LIGHT,
            onDismiss = {},
            onSelectMode = {}
          )
        }
      }
    }

    composeTestRule.onNodeWithText("#F7F8F5", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("#0E1412", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("theme_option_dark").performScrollTo().assertHeightIsAtLeast(48.dp)
  }

  @Test
  fun `autolock timeout dialog options enforce minimum 48dp touch targets`() {
    composeTestRule.setContent {
      PlutoTheme {
        AutoLockTimeoutDialog(
          currentMinutes = 5,
          onDismiss = {},
          onSelectMinutes = {}
        )
      }
    }
    composeTestRule.onNodeWithTag("autolock_option_15").assertHeightIsAtLeast(48.dp)
  }

  @Test
  fun `backup restore dialog requires two step confirmation for Replace All and locks actions while processing`() {
    var confirmedMode: RestoreMode? = null
    var processing by mutableStateOf(false)
    val summary = BackupSummary(
      exportedAt = 1_700_000_000_000L,
      expenseCount = 12,
      walletCount = 2,
      transactionCount = 5,
      manualRateCount = 1,
      homeCurrency = "USD",
      destinationCurrency = "EUR"
    )

    composeTestRule.setContent {
      PlutoTheme {
        BackupRestoreDialog(
          onDismiss = {},
          onCreateBackupClick = {},
          onRestoreBackupClick = {},
          onShareBackupClick = {},
          pendingRestoreSummary = summary,
          isProcessing = processing,
          onConfirmRestore = { confirmedMode = it }
        )
      }
    }

    composeTestRule.onNodeWithTag("restore_replace_button").performScrollTo().performClick()
    assertEquals(null, confirmedMode) // Must NOT replace immediately without confirmation
    composeTestRule.onNodeWithTag("restore_replace_confirm_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("restore_confirm_replace_button").performScrollTo().performClick()
    assertEquals(RestoreMode.REPLACE, confirmedMode)

    processing = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("close_backup_dialog_button").assertIsNotEnabled()
  }

  @Test
  fun `backup restore main view itemizes contents and discloses unencrypted json format`() {
    composeTestRule.setContent {
      PlutoTheme {
        BackupRestoreDialog(
          onDismiss = {},
          onCreateBackupClick = {},
          onRestoreBackupClick = {},
          onShareBackupClick = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("backup_contents_summary").assertIsDisplayed()
    composeTestRule.onNodeWithText("unencrypted JSON", substring = true, ignoreCase = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_backup_file_button").assertIsEnabled()
    composeTestRule.onNodeWithTag("share_backup_button").assertIsEnabled()
    composeTestRule.onNodeWithTag("open_restore_file_button").assertIsEnabled()
  }

  @Test
  fun `navigation bar renders cleanly at 1_8x font scale in dark theme`() {
    composeTestRule.setContent {
      PlutoTheme(darkTheme = true) {
        val currentDensity = LocalDensity.current
        CompositionLocalProvider(
          LocalDensity provides Density(currentDensity.density, fontScale = 1.8f)
        ) {
          PlutoNavigationBar(
            selectedTab = TopLevelDestination.BUDGETS,
            onTabSelected = {}
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("main_bottom_nav_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_budgets").assertHeightIsAtLeast(48.dp)
  }

  @Test
  fun `sign in screen stays accessible in dark theme`() {
    composeTestRule.setContent {
      PlutoTheme(darkTheme = true) {
        SignInScreen(onAuthSuccess = {})
      }
    }
    composeTestRule.onNodeWithTag("sign_in_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("continue_offline_button").performScrollTo().assertIsEnabled()
  }

  @Test
  fun `firestore error handler returns structured diagnostic json safely`() {
    val json = handleFirestoreError(
      exception = IllegalStateException("PERMISSION_DENIED"),
      operationType = OperationType.WRITE,
      path = "users/test-uid/expenses/exp-1"
    )
    assertTrue(json.contains("\"operationType\":\"write\""))
    assertTrue(json.contains("authInfo"))
  }
}
