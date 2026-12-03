package com.pluto.app.home

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.CurrencyWallet
import com.pluto.app.domain.model.DashboardPeriod
import com.pluto.app.domain.model.DashboardPreset
import com.pluto.app.domain.model.DashboardSummary
import com.pluto.app.domain.model.HomeLayoutPresets
import com.pluto.app.domain.model.Money
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.ui.home.CycleRunwayRingHero
import com.pluto.app.ui.home.DashboardFxStatus
import com.pluto.app.ui.home.HomeDashboardContent
import com.pluto.app.ui.home.SwipeableWalletDeck
import com.pluto.app.ui.theme.PlutoTheme
import com.pluto.app.ui.theme.PlutoThemeDefaults
import com.pluto.app.ui.theme.SwissCanvasDark
import com.pluto.app.ui.theme.SwissCanvasLight
import com.pluto.app.ui.theme.SwissInkDark
import com.pluto.app.ui.theme.SwissInkLight
import com.pluto.app.ui.theme.SwissHomeColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeSwissRedesignUiTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private val isHeadingMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

  @Test
  fun `swiss home color tokens switch cleanly between high-contrast light and dark monochrome`() {
    var lightTokens: SwissHomeColors? = null
    var darkTokens: SwissHomeColors? = null

    composeTestRule.setContent {
      PlutoTheme(darkTheme = false) {
        lightTokens = PlutoThemeDefaults.swissHomeColors
      }
      PlutoTheme(darkTheme = true) {
        darkTokens = PlutoThemeDefaults.swissHomeColors
      }
    }

    assertEquals(SwissCanvasLight, lightTokens!!.canvas)
    assertEquals(SwissInkLight, lightTokens!!.ink)
    assertEquals(SwissCanvasDark, darkTokens!!.canvas)
    assertEquals(SwissInkDark, darkTokens!!.ink)
    assertTrue(darkTokens!!.isDark)
  }

  @Test
  fun `burn rate ring hero synthesizes monthly fallback and opens caps dialog when monthly cap unset`() {
    var capsOpened = 0
    val settings = UserSettings(
      homeCurrency = Currency.USD,
      destinationCurrency = Currency.EUR,
      dashboardPreset = DashboardPreset.MONTHLY,
      monthlySpendingCap = null,
      dailySpendingCap = null
    )
    val summary = DashboardSummary(
      period = DashboardPeriod.THIS_MONTH,
      homeCurrency = Currency.USD,
      destinationCurrency = Currency.EUR,
      totalHomeSpending = Money.of("420.00", Currency.USD),
      monthHomeSpending = Money.of("420.00", Currency.USD),
      transactionCount = 4,
      categoryBreakdowns = emptyList(),
      currencyBreakdowns = emptyList(),
      recentExpenses = emptyList(),
      hasExpensesInPeriod = true,
      totalAllTimeExpensesCount = 4
    )

    composeTestRule.setContent {
      PlutoTheme {
        CycleRunwayRingHero(
          summary = summary,
          userSettings = settings,
          onEditCycleClick = {},
          onOpenCapsDialog = { capsOpened++ }
        )
      }
    }

    composeTestRule.onNodeWithTag("home_runway_ring_hero").assertIsDisplayed()
    composeTestRule.onNodeWithTag("runway_ring_hero_heading").assert(isHeadingMatcher)
    composeTestRule.onNodeWithTag("runway_burn_rate_ring").assertIsDisplayed()
    composeTestRule.onNodeWithTag("runway_configure_cta")
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
      .performClick()

    assertEquals(1, capsOpened)
  }

  @Test
  fun `swipeable wallet deck pages across 3 currency wallets and shows FX status badge`() {
    val settings = UserSettings(homeCurrency = Currency.USD, destinationCurrency = Currency.JPY)
    val wallets = listOf(
      CurrencyWallet("w-jpy", Currency.JPY, Money.of("120000", Currency.JPY)),
      CurrencyWallet("w-usd", Currency.USD, Money.of("2500.00", Currency.USD)),
      CurrencyWallet("w-eur", Currency.EUR, Money.of("840.00", Currency.EUR))
    )

    composeTestRule.setContent {
      PlutoTheme {
        SwipeableWalletDeck(
          portfolioValuation = null,
          userSettings = settings,
          wallets = wallets,
          fxStatus = DashboardFxStatus(
            homeCurrency = Currency.USD,
            destinationCurrency = Currency.JPY,
            rate = BigDecimal("152.40"),
            source = "cached_stale",
            timestampMillis = 1_700_000_000_000L,
            isStale = true,
            isUnavailable = false
          )
        )
      }
    }

    composeTestRule.onNodeWithTag("wallet_deck_card_jpy").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_fx_status_chip", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("Cached rate", substring = true, useUnmergedTree = true).assertIsDisplayed()

    composeTestRule.onNodeWithTag("wallet_deck_pager").performTouchInput {
      swipeLeft(startX = right * 0.9f, endX = left + 5f, durationMillis = 120)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_deck_card_usd").assertIsDisplayed()

    composeTestRule.onNodeWithTag("wallet_deck_card_eur").performScrollTo().assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h900dp")
  fun `wide screen layout renders burn rate ring and wallet deck side by side with reduced motion`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)

    val settings = UserSettings(
      homeCurrency = Currency.USD,
      destinationCurrency = Currency.EUR,
      dashboardPreset = DashboardPreset.MONTHLY,
      monthlySpendingCap = BigDecimal("2400.00"),
      homeModules = HomeLayoutPresets.forPreset(DashboardPreset.MONTHLY)
    )
    val summary = DashboardSummary(
      period = DashboardPeriod.THIS_MONTH,
      homeCurrency = Currency.USD,
      destinationCurrency = Currency.EUR,
      totalHomeSpending = Money.of("900.00", Currency.USD),
      monthHomeSpending = Money.of("900.00", Currency.USD),
      transactionCount = 3,
      categoryBreakdowns = emptyList(),
      currencyBreakdowns = emptyList(),
      recentExpenses = emptyList(),
      hasExpensesInPeriod = true,
      totalAllTimeExpensesCount = 3
    )

    composeTestRule.setContent {
      PlutoTheme {
        Box(modifier = Modifier.width(800.dp)) {
          HomeDashboardContent(
            summary = summary,
            userSettings = settings,
            onOpenCapsDialog = {},
            onOpenCategoryBudgetsDialog = {},
            onAddExpenseClick = {},
            onExpenseClick = {}
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("home_wide_cockpit_row").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_runway_ring_hero").assertIsDisplayed()
    composeTestRule.onNodeWithTag("swipeable_wallet_deck").assertIsDisplayed()
    composeTestRule.onNodeWithTag("module_card_cash_flow_summary").assertIsDisplayed()
  }
}
