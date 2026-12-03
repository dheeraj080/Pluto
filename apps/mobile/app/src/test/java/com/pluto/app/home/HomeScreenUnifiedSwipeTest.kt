package com.pluto.app.home

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.CurrencyWallet
import com.pluto.app.domain.model.CustomCycleSettings
import com.pluto.app.domain.model.CycleRunwaySummary
import com.pluto.app.domain.model.DashboardPeriod
import com.pluto.app.domain.model.DashboardPreset
import com.pluto.app.domain.model.DashboardSummary
import com.pluto.app.domain.model.HomeLayoutPresets
import com.pluto.app.domain.model.Money
import com.pluto.app.domain.model.RunwayPaceStatus
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.ui.home.HomeDashboardContent
import com.pluto.app.ui.theme.PlutoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeScreenUnifiedSwipeTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private val usd = Currency.USD
  private val inr = Currency.INR

  private val sampleRunway = CycleRunwaySummary(
    cycleName = "90-Day Budget Cycle",
    daysRemaining = 45,
    totalDays = 120,
    percentPassed = 62.5f,
    totalBudgetHome = Money.of(BigDecimal("6000.00"), usd),
    totalBudgetDest = Money.of(BigDecimal("500000.00"), inr),
    committedFixedHome = Money.of(BigDecimal("1500.00"), usd),
    committedFixedDest = Money.of(BigDecimal("125000.00"), inr),
    cycleSpentHome = Money.of(BigDecimal("1800.00"), usd),
    cycleSpentDest = Money.of(BigDecimal("150000.00"), inr),
    remainingDiscretionaryHome = Money.of(BigDecimal("2700.00"), usd),
    remainingDiscretionaryDest = Money.of(BigDecimal("225000.00"), inr),
    dailyRunwaySafeToSpendHome = Money.of(BigDecimal("60.00"), usd),
    dailyRunwaySafeToSpendDest = Money.of(BigDecimal("5000.00"), inr),
    actualDailyAverageHome = Money.of(BigDecimal("24.00"), usd),
    actualDailyAverageDest = Money.of(BigDecimal("2000.00"), inr),
    paceStatus = RunwayPaceStatus.ON_TRACK
  )

  private val sampleSummary = DashboardSummary(
    period = DashboardPeriod.THIS_MONTH,
    homeCurrency = usd,
    destinationCurrency = inr,
    totalHomeSpending = Money.of(BigDecimal("120.00"), usd),
    todayHomeSpending = Money.of(BigDecimal("25.00"), usd),
    transactionCount = 5,
    categoryBreakdowns = emptyList(),
    currencyBreakdowns = emptyList(),
    recentExpenses = emptyList(),
    hasExpensesInPeriod = true,
    totalAllTimeExpensesCount = 5,
    safeToSpendTodayHome = Money.of(BigDecimal("75.00"), usd),
    safeToSpendTodayDest = Money.of(BigDecimal("6250.00"), inr),
    dailyCapProgress = 0.25f,
    dashboardPreset = DashboardPreset.CUSTOM_HORIZON,
    cycleRunwaySummary = sampleRunway
  )

  private val sampleSettings = UserSettings(
    homeCurrency = usd,
    destinationCurrency = inr,
    dashboardPreset = DashboardPreset.CUSTOM_HORIZON,
    dailySpendingCap = BigDecimal("100.00"),
    monthlySpendingCap = BigDecimal("3000.00"),
    customCycleSettings = CustomCycleSettings(
      cycleName = "90-Day Budget Cycle",
      totalBudgetHome = BigDecimal("6000.00"),
      fixedCommittedHome = BigDecimal("1500.00")
    ),
    homeModules = HomeLayoutPresets.forPreset(DashboardPreset.CUSTOM_HORIZON)
  )

  private val sampleWallets = listOf(
    CurrencyWallet(
      id = "w-inr",
      currency = inr,
      balance = Money.of("142500.00", inr)
    ),
    CurrencyWallet(
      id = "w-usd",
      currency = usd,
      balance = Money.of("4250.00", usd)
    )
  )

  @Test
  fun `home dashboard renders runway burn rate ring hero, swipeable wallet deck, 4-action dock, 3 horizon modules, and customize trigger`() {
    var walletClicks = 0
    var clockClicks = 0
    var capsClicks = 0
    var cycleClicks = 0
    var expenseClicks = 0
    var incomeClicks = 0
    var transferClicks = 0
    var convertClicks = 0
    var customizeClicks = 0

    composeTestRule.setContent {
      PlutoTheme {
        HomeDashboardContent(
          summary = sampleSummary,
          userSettings = sampleSettings,
          wallets = sampleWallets,
          onOpenCapsDialog = { capsClicks++ },
          onOpenCategoryBudgetsDialog = {},
          onOpenCycleDialog = { cycleClicks++ },
          onOpenTimeZonePicker = { clockClicks++ },
          onOpenCustomizeSheet = { customizeClicks++ },
          onAddExpenseClick = { expenseClicks++ },
          onExpenseClick = {},
          onNavigateToWallets = { walletClicks++ },
          onNavigateToConvert = { convertClicks++ },
          onAddIncomeClick = { incomeClicks++ },
          onTransferClick = { transferClicks++ }
        )
      }
    }

    // 1. Legacy stacked hero is replaced by Burn Rate Ring + Swipeable Wallet Deck
    composeTestRule.onAllNodesWithTag("stacked_cards_hero").assertCountEquals(0)

    // 2. Dual-Zone Clock Telemetry Strip
    composeTestRule.onNodeWithTag("home_dual_zone_clock_chip")
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    assertEquals(1, clockClicks)

    // 3. Budget Cycle Runway & Burn Rate Ring Hero
    composeTestRule.onNodeWithTag("home_runway_ring_hero").assertIsDisplayed()
    composeTestRule.onNodeWithTag("runway_burn_rate_ring").assertIsDisplayed()
    composeTestRule.onNodeWithTag("runway_ring_days_remaining", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("runway_ring_safe_to_spend_value", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("runway_ring_edit_button")
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    assertEquals(1, cycleClicks)

    // 4. Swipeable Wallet Deck + Paging to Home Reserve Card
    composeTestRule.onNodeWithTag("swipeable_wallet_deck").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("wallet_deck_card_inr").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("hero_travel_balance_amount", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("wallet_deck_indicators").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("wallet_deck_pager").performScrollTo().performTouchInput { swipeLeft() }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_deck_card_usd").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("stacked_card_adjust_budget_button")
      .performScrollTo()
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    assertEquals(1, walletClicks)

    // 5. Fixed 4-Action Pill Dock (+ Expense, Convert, Transfer, + Income)
    composeTestRule.onNodeWithTag("fixed_action_dock").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_action_expense")
      .performScrollTo()
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.onNodeWithTag("quick_action_convert")
      .performScrollTo()
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.onNodeWithTag("quick_action_transfer")
      .performScrollTo()
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.onNodeWithTag("quick_action_income")
      .performScrollTo()
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()

    assertEquals(1, expenseClicks)
    assertEquals(1, convertClicks)
    assertEquals(1, transferClicks)
    assertEquals(1, incomeClicks)

    // 6. Custom Horizon Preset renders 3 modules and hides disabled modules
    composeTestRule.onNodeWithTag("module_card_cycle_runway").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("runway_edit_button").performScrollTo().performClick()
    assertEquals(2, cycleClicks)

    composeTestRule.onNodeWithTag("module_card_daily_safe_to_spend").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("dashboard_hero_edit_caps_button").performScrollTo().performClick()
    assertEquals(1, capsClicks)

    composeTestRule.onNodeWithTag("manage_expenses_section").performScrollTo().assertIsDisplayed()

    composeTestRule.onAllNodesWithTag("spending_trend_card").assertCountEquals(0)
    composeTestRule.onAllNodesWithTag("module_card_cash_flow_summary").assertCountEquals(0)
    composeTestRule.onAllNodesWithTag("module_card_category_budgets").assertCountEquals(0)
    composeTestRule.onAllNodesWithTag("module_card_stacked_wallets").assertCountEquals(0)

    // 7. Customize Home button at bottom of feed meets 48dp and opens customize sheet
    composeTestRule.onNodeWithTag("customize_home_button")
      .performScrollTo()
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    assertEquals(1, customizeClicks)
  }
}
