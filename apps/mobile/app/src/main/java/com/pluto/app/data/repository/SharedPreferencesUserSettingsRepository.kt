package com.pluto.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.pluto.app.domain.model.BudgetCycleType
import com.pluto.app.domain.model.Category
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.CustomCycleSettings
import com.pluto.app.domain.model.DashboardPreset
import com.pluto.app.domain.model.HomeLayoutPresets
import com.pluto.app.domain.model.HomeModuleConfig
import com.pluto.app.domain.model.HomeModuleId
import com.pluto.app.domain.model.ThemeMode
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.domain.repository.UserSettingsRepository
import java.math.BigDecimal
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Concrete implementation of [UserSettingsRepository] backed by Android [SharedPreferences].
 *
 * All monetary fields are persisted as exact decimal strings (`BigDecimal.toPlainString()`),
 * with backward-compatible reads for legacy preferences written by earlier app versions.
 */
class SharedPreferencesUserSettingsRepository(
  context: Context
) : UserSettingsRepository {

  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settingsFlow = MutableSharedFlow<UserSettings>(
    replay = 1,
    onBufferOverflow = BufferOverflow.DROP_OLDEST
  )

  init {
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override fun observeSettings(): Flow<UserSettings> =
    _settingsFlow.asSharedFlow().distinctUntilChanged()

  override suspend fun getSettings(): UserSettings =
    loadSettingsFromPrefs()

  override suspend fun updateHomeCurrency(homeCurrency: Currency) {
    prefs.edit()
      .putString(KEY_HOME_CURRENCY, homeCurrency.code)
      .apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateDestinationCurrency(destinationCurrency: Currency) {
    prefs.edit()
      .putString(KEY_DESTINATION_CURRENCY, destinationCurrency.code)
      .apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateSpendingCaps(dailyCap: BigDecimal?, monthlyCap: BigDecimal?) {
    val editor = prefs.edit()
    if (dailyCap != null && dailyCap > BigDecimal.ZERO) {
      editor.putString(KEY_DAILY_SPENDING_CAP, dailyCap.toPlainString())
    } else {
      editor.remove(KEY_DAILY_SPENDING_CAP)
    }

    if (monthlyCap != null && monthlyCap > BigDecimal.ZERO) {
      editor.putString(KEY_MONTHLY_SPENDING_CAP, monthlyCap.toPlainString())
    } else {
      editor.remove(KEY_MONTHLY_SPENDING_CAP)
    }

    editor.apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateWarningThreshold(threshold: BigDecimal?, notificationsEnabled: Boolean) {
    val editor = prefs.edit()
    if (threshold != null && threshold > BigDecimal.ZERO) {
      editor.putString(KEY_WARNING_THRESHOLD, threshold.toPlainString())
    } else {
      editor.remove(KEY_WARNING_THRESHOLD)
    }
    editor.putBoolean(KEY_WARNING_NOTIFICATIONS_ENABLED, notificationsEnabled)
    editor.apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateCategoryBudgets(categoryBudgets: Map<String, BigDecimal>) {
    val editor = prefs.edit()
    val serialized = categoryBudgets.entries
      .filter { it.value > BigDecimal.ZERO }
      .joinToString(";") { "${it.key}:${it.value.toPlainString()}" }
    editor.putString(KEY_CATEGORY_BUDGETS, serialized)
    editor.apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateThemeMode(themeMode: ThemeMode) {
    prefs.edit()
      .putString(KEY_THEME_MODE, themeMode.name)
      .apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateDashboardPreset(preset: DashboardPreset) {
    prefs.edit()
      .putString(KEY_DASHBOARD_PRESET, preset.name)
      .apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateBudgetCycleType(budgetCycleType: BudgetCycleType) {
    prefs.edit()
      .putString(KEY_BUDGET_CYCLE_TYPE, budgetCycleType.name)
      .apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateCustomCycleSettings(customCycleSettings: CustomCycleSettings) {
    prefs.edit()
      .putString(KEY_CYCLE_NAME, customCycleSettings.cycleName)
      .putLong(KEY_CYCLE_START, customCycleSettings.startDate)
      .putLong(KEY_CYCLE_END, customCycleSettings.endDate)
      .putString(KEY_CYCLE_BUDGET, customCycleSettings.totalBudgetHome.max(BigDecimal.ZERO).toPlainString())
      .putString(KEY_CYCLE_COMMITTED, customCycleSettings.fixedCommittedHome.max(BigDecimal.ZERO).toPlainString())
      .apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateBiometricLock(enabled: Boolean, timeoutMinutes: Int) {
    prefs.edit()
      .putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, enabled)
      .putInt(KEY_AUTO_LOCK_TIMEOUT_MINUTES, timeoutMinutes)
      .apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updatePrivacyMode(enabled: Boolean) {
    prefs.edit()
      .putBoolean(KEY_PRIVACY_MODE_ENABLED, enabled)
      .apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateHomeTimeZone(timeZoneId: String?) {
    val editor = prefs.edit()
    val normalized = timeZoneId?.trim()?.takeIf { it.isNotEmpty() }
    if (normalized != null) {
      editor.putString(KEY_HOME_TIME_ZONE, normalized)
    } else {
      editor.remove(KEY_HOME_TIME_ZONE)
    }
    editor.apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateHomeModules(homeModules: List<HomeModuleConfig>) {
    val current = loadSettingsFromPrefs()
    val normalized = HomeLayoutPresets.normalize(homeModules, current.dashboardPreset)
    prefs.edit()
      .putString(KEY_HOME_MODULES, serializeHomeModules(normalized))
      .apply()
    _settingsFlow.tryEmit(loadSettingsFromPrefs())
  }

  override suspend fun updateSettings(settings: UserSettings) {
    val editor = prefs.edit()
      .putString(KEY_HOME_CURRENCY, settings.homeCurrency.code)
      .putString(KEY_DESTINATION_CURRENCY, settings.destinationCurrency.code)
      .putString(KEY_DASHBOARD_PRESET, settings.dashboardPreset.name)
      .putString(KEY_BUDGET_CYCLE_TYPE, settings.budgetCycleType.name)
      .putString(KEY_CYCLE_NAME, settings.customCycleSettings.cycleName)
      .putLong(KEY_CYCLE_START, settings.customCycleSettings.startDate)
      .putLong(KEY_CYCLE_END, settings.customCycleSettings.endDate)
      .putString(KEY_CYCLE_BUDGET, settings.customCycleSettings.totalBudgetHome.max(BigDecimal.ZERO).toPlainString())
      .putString(KEY_CYCLE_COMMITTED, settings.customCycleSettings.fixedCommittedHome.max(BigDecimal.ZERO).toPlainString())
      .putInt(KEY_FIRST_DAY_OF_WEEK, settings.firstDayOfWeek)
      .putString(KEY_DEFAULT_CATEGORY, settings.defaultCategoryId)
      .putString(KEY_THEME_MODE, settings.themeMode.name)
      .putBoolean(KEY_ONBOARDING_COMPLETED, settings.isOnboardingCompleted)
      .putBoolean(KEY_WARNING_NOTIFICATIONS_ENABLED, settings.warningNotificationsEnabled)
      .putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, settings.isBiometricLockEnabled)
      .putInt(KEY_AUTO_LOCK_TIMEOUT_MINUTES, settings.autoLockTimeoutMinutes)
      .putBoolean(KEY_PRIVACY_MODE_ENABLED, settings.isPrivacyModeEnabled)

    val serializedBudgets = settings.categoryMonthlyBudgets.entries
      .filter { it.value > BigDecimal.ZERO }
      .joinToString(";") { "${it.key}:${it.value.toPlainString()}" }
    editor.putString(KEY_CATEGORY_BUDGETS, serializedBudgets)

    if (settings.dailySpendingCap != null && settings.dailySpendingCap > BigDecimal.ZERO) {
      editor.putString(KEY_DAILY_SPENDING_CAP, settings.dailySpendingCap.toPlainString())
    } else {
      editor.remove(KEY_DAILY_SPENDING_CAP)
    }

    if (settings.monthlySpendingCap != null && settings.monthlySpendingCap > BigDecimal.ZERO) {
      editor.putString(KEY_MONTHLY_SPENDING_CAP, settings.monthlySpendingCap.toPlainString())
    } else {
      editor.remove(KEY_MONTHLY_SPENDING_CAP)
    }

    if (settings.safeToSpendWarningThreshold != null && settings.safeToSpendWarningThreshold > BigDecimal.ZERO) {
      editor.putString(KEY_WARNING_THRESHOLD, settings.safeToSpendWarningThreshold.toPlainString())
    } else {
      editor.remove(KEY_WARNING_THRESHOLD)
    }

    val normalizedZone = settings.homeTimeZoneId?.trim()?.takeIf { it.isNotEmpty() }
    if (normalizedZone != null) {
      editor.putString(KEY_HOME_TIME_ZONE, normalizedZone)
    } else {
      editor.remove(KEY_HOME_TIME_ZONE)
    }

    val normalizedModules = HomeLayoutPresets.normalize(settings.homeModules, settings.dashboardPreset)
    editor.putString(KEY_HOME_MODULES, serializeHomeModules(normalizedModules))

    editor.apply()
    _settingsFlow.tryEmit(settings.copy(homeModules = normalizedModules))
  }

  private fun loadSettingsFromPrefs(): UserSettings {
    val storedHomeCode = prefs.getString(KEY_HOME_CURRENCY, null)
    val homeCurrency = if (storedHomeCode == null) {
      Currency.USD
    } else {
      Currency.requireByCode(storedHomeCode)
    }

    val storedDestinationCode = prefs.getString(KEY_DESTINATION_CURRENCY, null)
    val destinationCurrency = if (storedDestinationCode == null) {
      Currency.EUR
    } else {
      Currency.requireByCode(storedDestinationCode)
    }

    val presetRaw = prefs.getString(KEY_DASHBOARD_PRESET, null)
      ?: prefs.getString(LEGACY_KEY_USER_PERSONA, null)
    val dashboardPreset = parsePreset(presetRaw)

    val cycleRaw = prefs.getString(KEY_BUDGET_CYCLE_TYPE, BudgetCycleType.MONTHLY.name)
    val budgetCycleType = parseCycleType(cycleRaw)

    val cycleName = prefs.getString(KEY_CYCLE_NAME, null)
      ?: prefs.getString(LEGACY_KEY_TERM_NAME, null)
      ?: "Current Budget Cycle"
    val now = System.currentTimeMillis()
    val cycleStart = if (prefs.contains(KEY_CYCLE_START)) {
      prefs.getLong(KEY_CYCLE_START, now - (14L * 86400000L))
    } else {
      prefs.getLong(LEGACY_KEY_TERM_START, now - (14L * 86400000L))
    }
    val cycleEnd = if (prefs.contains(KEY_CYCLE_END)) {
      prefs.getLong(KEY_CYCLE_END, now + (30L * 86400000L))
    } else {
      prefs.getLong(LEGACY_KEY_TERM_END, now + (30L * 86400000L))
    }
    val cycleBudget = readDecimalFromPrefs(KEY_CYCLE_BUDGET, null)
      ?: readDecimalFromPrefs(LEGACY_KEY_TERM_ALLOWANCE, BigDecimal("3000.00"))
      ?: BigDecimal("3000.00")
    val cycleCommitted = readDecimalFromPrefs(KEY_CYCLE_COMMITTED, null)
      ?: readDecimalFromPrefs(LEGACY_KEY_TERM_COMMITTED, BigDecimal("1000.00"))
      ?: BigDecimal("1000.00")
    val customCycleSettings = CustomCycleSettings(
      cycleName = cycleName,
      startDate = cycleStart,
      endDate = cycleEnd,
      totalBudgetHome = cycleBudget.max(BigDecimal.ZERO),
      fixedCommittedHome = cycleCommitted.max(BigDecimal.ZERO)
    )

    val firstDay = prefs.getInt(KEY_FIRST_DAY_OF_WEEK, 1)
    val rawDefaultCat = prefs.getString(KEY_DEFAULT_CATEGORY, Category.FOOD.id) ?: Category.FOOD.id
    val defaultCat = Category.findById(rawDefaultCat).id
    val onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)

    val dailyCap = readDecimalFromPrefs(KEY_DAILY_SPENDING_CAP, null)
      ?.takeIf { it > BigDecimal.ZERO }

    val monthlyCap = readDecimalFromPrefs(KEY_MONTHLY_SPENDING_CAP, null)
      ?.takeIf { it > BigDecimal.ZERO }

    val warningThreshold = readDecimalFromPrefs(KEY_WARNING_THRESHOLD, BigDecimal("20.00"))
      ?.takeIf { it > BigDecimal.ZERO }

    val notificationsEnabled = prefs.getBoolean(KEY_WARNING_NOTIFICATIONS_ENABLED, true)

    val categoryBudgetsRaw = prefs.getString(KEY_CATEGORY_BUDGETS, "") ?: ""
    val categoryBudgets = if (categoryBudgetsRaw.isNotBlank()) {
      categoryBudgetsRaw.split(";")
        .mapNotNull { pair ->
          val parts = pair.split(":")
          if (parts.size == 2) {
            val amount = parts[1].trim().toBigDecimalOrNull()
            if (amount != null && amount > BigDecimal.ZERO) parts[0] to amount else null
          } else null
        }.toMap()
    } else emptyMap()

    val themeModeRaw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
    val themeMode = try {
      ThemeMode.valueOf(themeModeRaw ?: ThemeMode.SYSTEM.name)
    } catch (_: Exception) {
      ThemeMode.SYSTEM
    }

    val biometricLockEnabled = prefs.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false)
    val autoLockTimeoutMinutes = prefs.getInt(KEY_AUTO_LOCK_TIMEOUT_MINUTES, 1)
    val privacyModeEnabled = prefs.getBoolean(KEY_PRIVACY_MODE_ENABLED, false)
    val homeTimeZoneId = prefs.getString(KEY_HOME_TIME_ZONE, null)?.trim()?.takeIf { it.isNotEmpty() }
    val homeModules = parseHomeModules(prefs.getString(KEY_HOME_MODULES, null), dashboardPreset)

    return UserSettings(
      homeCurrency = homeCurrency,
      destinationCurrency = destinationCurrency,
      dashboardPreset = dashboardPreset,
      budgetCycleType = budgetCycleType,
      customCycleSettings = customCycleSettings,
      firstDayOfWeek = firstDay,
      defaultCategoryId = defaultCat,
      dailySpendingCap = dailyCap,
      monthlySpendingCap = monthlyCap,
      safeToSpendWarningThreshold = warningThreshold,
      warningNotificationsEnabled = notificationsEnabled,
      categoryMonthlyBudgets = categoryBudgets,
      themeMode = themeMode,
      isOnboardingCompleted = onboardingCompleted,
      isBiometricLockEnabled = biometricLockEnabled,
      autoLockTimeoutMinutes = autoLockTimeoutMinutes,
      isPrivacyModeEnabled = privacyModeEnabled,
      homeTimeZoneId = homeTimeZoneId,
      homeModules = homeModules
    )
  }

  private fun parsePreset(raw: String?): DashboardPreset {
    if (raw == null) return DashboardPreset.MONTHLY
    return when (raw) {
      "INTERNATIONAL_STUDENT" -> DashboardPreset.CUSTOM_HORIZON
      "EXPAT" -> DashboardPreset.MONTHLY
      "TOURIST" -> DashboardPreset.DAILY_TRACKER
      else -> runCatching { DashboardPreset.valueOf(raw) }.getOrDefault(DashboardPreset.MONTHLY)
    }
  }

  private fun parseCycleType(raw: String?): BudgetCycleType {
    if (raw == null) return BudgetCycleType.MONTHLY
    return when (raw) {
      "ACADEMIC_TERM", "TRIP" -> BudgetCycleType.CUSTOM
      else -> runCatching { BudgetCycleType.valueOf(raw) }.getOrDefault(BudgetCycleType.MONTHLY)
    }
  }

  private fun readDecimalFromPrefs(key: String, defaultValue: BigDecimal?): BigDecimal? {
    if (!prefs.contains(key)) return defaultValue
    val raw = prefs.all[key] ?: return defaultValue
    return when (raw) {
      is String -> raw.trim().takeIf { it.isNotEmpty() }?.toBigDecimalOrNull() ?: defaultValue
      is Float -> BigDecimal(raw.toString())
      is Number -> raw.toString().toBigDecimalOrNull() ?: defaultValue
      else -> defaultValue
    }
  }

  private fun serializeHomeModules(modules: List<HomeModuleConfig>): String =
    modules.joinToString(",") { "${it.id.name}:${it.isEnabled}" }

  private fun parseHomeModules(
    raw: String?,
    preset: DashboardPreset
  ): List<HomeModuleConfig> {
    if (raw.isNullOrBlank()) return HomeLayoutPresets.forPreset(preset)
    val parsed = raw.split(",")
      .mapNotNull { token ->
        val parts = token.split(":")
        if (parts.size == 2) {
          val id = runCatching { HomeModuleId.valueOf(parts[0].trim()) }.getOrNull()
          val enabled = parts[1].trim().toBooleanStrictOrNull()
          if (id != null && enabled != null) HomeModuleConfig(id, enabled) else null
        } else null
      }
    return HomeLayoutPresets.normalize(parsed, preset)
  }

  companion object {
    private const val PREFS_NAME = "global_expense_user_settings"
    private const val KEY_HOME_CURRENCY = "key_home_currency"
    private const val KEY_DESTINATION_CURRENCY = "key_destination_currency"
    private const val KEY_DASHBOARD_PRESET = "key_dashboard_preset"
    private const val KEY_BUDGET_CYCLE_TYPE = "key_budget_cycle_type"
    private const val KEY_CYCLE_NAME = "key_cycle_name"
    private const val KEY_CYCLE_START = "key_cycle_start"
    private const val KEY_CYCLE_END = "key_cycle_end"
    private const val KEY_CYCLE_BUDGET = "key_cycle_budget"
    private const val KEY_CYCLE_COMMITTED = "key_cycle_committed"
    private const val LEGACY_KEY_USER_PERSONA = "key_user_persona"
    private const val LEGACY_KEY_TERM_NAME = "key_term_name"
    private const val LEGACY_KEY_TERM_START = "key_term_start"
    private const val LEGACY_KEY_TERM_END = "key_term_end"
    private const val LEGACY_KEY_TERM_ALLOWANCE = "key_term_allowance"
    private const val LEGACY_KEY_TERM_COMMITTED = "key_term_committed"
    private const val KEY_FIRST_DAY_OF_WEEK = "key_first_day_of_week"
    private const val KEY_DEFAULT_CATEGORY = "key_default_category"
    private const val KEY_DAILY_SPENDING_CAP = "key_daily_spending_cap"
    private const val KEY_MONTHLY_SPENDING_CAP = "key_monthly_spending_cap"
    private const val KEY_WARNING_THRESHOLD = "key_warning_threshold"
    private const val KEY_WARNING_NOTIFICATIONS_ENABLED = "key_warning_notifications_enabled"
    private const val KEY_CATEGORY_BUDGETS = "key_category_budgets"
    private const val KEY_THEME_MODE = "key_theme_mode"
    private const val KEY_ONBOARDING_COMPLETED = "key_onboarding_completed"
    private const val KEY_BIOMETRIC_LOCK_ENABLED = "key_biometric_lock_enabled"
    private const val KEY_AUTO_LOCK_TIMEOUT_MINUTES = "key_auto_lock_timeout_minutes"
    private const val KEY_PRIVACY_MODE_ENABLED = "key_privacy_mode_enabled"
    private const val KEY_HOME_TIME_ZONE = "key_home_time_zone"
    private const val KEY_HOME_MODULES = "key_home_modules"
  }
}
