package com.pluto.app.domain.model

import java.math.BigDecimal

/**
 * Neutral dashboard layout presets that adapt module visibility and pacing defaults
 * without locking users into lifestyle personas.
 */
enum class DashboardPreset(val displayName: String, val subtitle: String, val badge: String) {
  MONTHLY(
    displayName = "Monthly Budget",
    subtitle = "Monthly spending caps, category budgets & cash flow",
    badge = "Monthly Preset"
  ),
  CUSTOM_HORIZON(
    displayName = "Custom Horizon",
    subtitle = "Fixed-date budget runway, committed costs & daily pace",
    badge = "Horizon Preset"
  ),
  DAILY_TRACKER(
    displayName = "Daily Focus",
    subtitle = "Daily safe-to-spend cap, 30-day trend & quick activity",
    badge = "Daily Preset"
  )
}

/**
 * Modular sections configurable for the Home screen feed.
 */
enum class HomeModuleId(val title: String, val description: String) {
  STACKED_WALLETS(
    title = "Wallet Summary",
    description = "Active local wallet & reserve overview"
  ),
  DAILY_SAFE_TO_SPEND(
    title = "Daily Safe-to-Spend",
    description = "Remaining daily allowance & cap progress"
  ),
  CYCLE_RUNWAY(
    title = "Budget Cycle Runway",
    description = "Custom cycle pace & discretionary left"
  ),
  CASH_FLOW_SUMMARY(
    title = "Cash Flow Summary",
    description = "Period income, expenses & net flow"
  ),
  SPENDING_TREND(
    title = "30-Day Spending",
    description = "Interactive 30-day expenditure curve"
  ),
  CATEGORY_BUDGETS(
    title = "Category Budgets",
    description = "Top category spending & limits"
  ),
  RECENT_EXPENSES(
    title = "Recent Activity",
    description = "Latest expenses & transactions"
  )
}

data class HomeModuleConfig(
  val id: HomeModuleId,
  val isEnabled: Boolean = true
)

object HomeLayoutPresets {
  fun forPreset(preset: DashboardPreset): List<HomeModuleConfig> {
    val enabledOrder = when (preset) {
      DashboardPreset.MONTHLY -> listOf(
        HomeModuleId.CASH_FLOW_SUMMARY,
        HomeModuleId.CATEGORY_BUDGETS,
        HomeModuleId.RECENT_EXPENSES
      )
      DashboardPreset.CUSTOM_HORIZON -> listOf(
        HomeModuleId.CYCLE_RUNWAY,
        HomeModuleId.DAILY_SAFE_TO_SPEND,
        HomeModuleId.RECENT_EXPENSES
      )
      DashboardPreset.DAILY_TRACKER -> listOf(
        HomeModuleId.DAILY_SAFE_TO_SPEND,
        HomeModuleId.SPENDING_TREND,
        HomeModuleId.RECENT_EXPENSES
      )
    }
    val remaining = HomeModuleId.entries.filter { it !in enabledOrder }
    return enabledOrder.map { HomeModuleConfig(it, isEnabled = true) } +
      remaining.map { HomeModuleConfig(it, isEnabled = false) }
  }

  /**
   * Ensures every [HomeModuleId] appears exactly once in a persisted module list,
   * preserving stored order and appending any newly introduced modules as disabled.
   */
  fun normalize(modules: List<HomeModuleConfig>, preset: DashboardPreset): List<HomeModuleConfig> {
    if (modules.isEmpty()) return forPreset(preset)
    val seen = LinkedHashSet<HomeModuleId>()
    val result = mutableListOf<HomeModuleConfig>()
    for (entry in modules) {
      if (seen.add(entry.id)) {
        result.add(entry)
      }
    }
    for (id in HomeModuleId.entries) {
      if (seen.add(id)) {
        result.add(HomeModuleConfig(id, isEnabled = false))
      }
    }
    return result
  }

  fun matchesPreset(modules: List<HomeModuleConfig>, preset: DashboardPreset): Boolean {
    val presetModules = forPreset(preset)
    val normalized = normalize(modules, preset)
    if (normalized.size != presetModules.size) return false
    return normalized.zip(presetModules).all { (a, b) -> a.id == b.id && a.isEnabled == b.isEnabled }
  }

  fun isCustomLayout(modules: List<HomeModuleConfig>, preset: DashboardPreset): Boolean =
    !matchesPreset(modules, preset)
}

/**
 * Generalized budget cycle options.
 */
enum class BudgetCycleType(val displayName: String) {
  MONTHLY("Monthly Calendar"),
  CUSTOM("Custom Budget Cycle")
}

/**
 * Configuration for a custom fixed-date budget cycle / horizon.
 */
data class CustomCycleSettings(
  val cycleName: String = "Current Budget Cycle",
  val startDate: Long = System.currentTimeMillis() - (14L * 86400000L),
  val endDate: Long = System.currentTimeMillis() + (30L * 86400000L),
  val totalBudgetHome: BigDecimal = BigDecimal("3000.00"),
  val fixedCommittedHome: BigDecimal = BigDecimal("1000.00")
)

/**
 * User-level application preferences and configuration.
 */
data class UserSettings(
  val homeCurrency: Currency = Currency.USD,
  val destinationCurrency: Currency = Currency.EUR,
  val dashboardPreset: DashboardPreset = DashboardPreset.MONTHLY,
  val budgetCycleType: BudgetCycleType = BudgetCycleType.MONTHLY,
  val customCycleSettings: CustomCycleSettings = CustomCycleSettings(),
  val firstDayOfWeek: Int = 1,
  val defaultCategoryId: String = Category.FOOD.id,
  val dailySpendingCap: BigDecimal? = null,
  val monthlySpendingCap: BigDecimal? = null,
  val safeToSpendWarningThreshold: BigDecimal? = BigDecimal("20.00"),
  val warningNotificationsEnabled: Boolean = true,
  val categoryMonthlyBudgets: Map<String, BigDecimal> = emptyMap(),
  val isDarkThemeTheme: Boolean? = null,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val isOnboardingCompleted: Boolean = false,
  val isBiometricLockEnabled: Boolean = false,
  val autoLockTimeoutMinutes: Int = 1,
  val isPrivacyModeEnabled: Boolean = false,
  val homeTimeZoneId: String? = null,
  val homeModules: List<HomeModuleConfig> = HomeLayoutPresets.forPreset(dashboardPreset)
)

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK
}
