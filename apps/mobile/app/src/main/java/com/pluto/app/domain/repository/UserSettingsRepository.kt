package com.pluto.app.domain.repository

import com.pluto.app.domain.model.BudgetCycleType
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.CustomCycleSettings
import com.pluto.app.domain.model.DashboardPreset
import com.pluto.app.domain.model.HomeModuleConfig
import com.pluto.app.domain.model.ThemeMode
import com.pluto.app.domain.model.UserSettings
import java.math.BigDecimal
import kotlinx.coroutines.flow.Flow

/**
 * Domain repository contract for user settings and preferences.
 */
interface UserSettingsRepository {
  /**
   * Observes user settings changes across the application.
   */
  fun observeSettings(): Flow<UserSettings>

  /**
   * Gets current snapshot of user settings.
   */
  suspend fun getSettings(): UserSettings

  /**
   * Updates user reference home currency.
   */
  suspend fun updateHomeCurrency(homeCurrency: Currency)

  /**
   * Updates user active local / destination currency.
   */
  suspend fun updateDestinationCurrency(destinationCurrency: Currency)

  /**
   * Updates user daily and monthly spending caps in home currency.
   */
  suspend fun updateSpendingCaps(dailyCap: BigDecimal?, monthlyCap: BigDecimal?)

  /**
   * Updates user safe-to-spend minimum warning threshold and notification alert preference.
   */
  suspend fun updateWarningThreshold(threshold: BigDecimal?, notificationsEnabled: Boolean = true)

  /**
   * Updates category-specific monthly spending budgets in home currency.
   */
  suspend fun updateCategoryBudgets(categoryBudgets: Map<String, BigDecimal>)

  /**
   * Updates user theme preference (System, Light, Dark).
   */
  suspend fun updateThemeMode(themeMode: ThemeMode)

  /**
   * Updates active dashboard layout preset (Monthly, Custom Horizon, Daily Focus).
   */
  suspend fun updateDashboardPreset(preset: DashboardPreset)

  /**
   * Updates budget cycle preference (Monthly or Custom).
   */
  suspend fun updateBudgetCycleType(budgetCycleType: BudgetCycleType)

  /**
   * Updates custom budget cycle settings and horizon budget.
   */
  suspend fun updateCustomCycleSettings(customCycleSettings: CustomCycleSettings)

  /**
   * Updates biometric lock preference and timeout in minutes.
   */
  suspend fun updateBiometricLock(enabled: Boolean, timeoutMinutes: Int = 1)

  /**
   * Updates privacy shield mode (FLAG_SECURE and balance concealing).
   */
  suspend fun updatePrivacyMode(enabled: Boolean)

  /**
   * Updates user's preferred home IANA time zone identifier (null resets to currency default).
   */
  suspend fun updateHomeTimeZone(timeZoneId: String?)

  /**
   * Updates user's ordered list of customizable Home feed modules.
   */
  suspend fun updateHomeModules(homeModules: List<HomeModuleConfig>)

  /**
   * Updates full settings payload.
   */
  suspend fun updateSettings(settings: UserSettings)
}
