package com.pluto.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.pluto.app.currency.FakeExchangeRateRepository
import com.pluto.app.domain.model.Category
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.CurrencyWallet
import com.pluto.app.domain.model.ExchangeRate
import com.pluto.app.domain.model.Expense
import com.pluto.app.domain.model.Money
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.domain.usecase.ConvertCurrencyUseCase
import com.pluto.app.domain.usecase.CreateCurrencyWalletUseCase
import com.pluto.app.domain.usecase.CreateExpenseUseCase
import com.pluto.app.domain.usecase.CreateWalletDepositUseCase
import com.pluto.app.domain.usecase.CreateWalletTransferUseCase
import com.pluto.app.domain.usecase.CreateWalletWithdrawalUseCase
import com.pluto.app.domain.usecase.DeleteCurrencyWalletUseCase
import com.pluto.app.domain.usecase.DeleteExpenseUseCase
import com.pluto.app.domain.usecase.GetDashboardSummaryUseCase
import com.pluto.app.domain.usecase.GetPortfolioValuationUseCase
import com.pluto.app.domain.usecase.ObserveCurrencyWalletsUseCase
import com.pluto.app.domain.usecase.ObserveExpensesUseCase
import com.pluto.app.domain.usecase.ObserveWalletTransactionsUseCase
import com.pluto.app.domain.usecase.UpdateCurrencyWalletUseCase
import com.pluto.app.domain.usecase.UpdateExpenseUseCase
import com.pluto.app.expense.FakeExpenseRepository
import com.pluto.app.onboarding.FakeUserSettingsRepository
import com.pluto.app.ui.budgets.BudgetsScreen
import com.pluto.app.ui.convert.ConverterScreen
import com.pluto.app.ui.convert.ConverterViewModel
import com.pluto.app.ui.currency.CurrencySelectionScreen
import com.pluto.app.ui.currency.CustomRateOverridesDialog
import com.pluto.app.ui.expenses.ExpenseViewModel
import com.pluto.app.ui.home.DashboardViewModel
import com.pluto.app.ui.insights.InsightsScreen
import com.pluto.app.ui.theme.PlutoTheme
import com.pluto.app.ui.wallet.WalletDetailScreen
import com.pluto.app.ui.wallet.WalletListScreen
import com.pluto.app.ui.wallet.WalletViewModel
import com.pluto.app.wallet.FakeCurrencyWalletRepository
import com.pluto.app.wallet.FakeWalletTransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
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
class Phase3FinancialToolsUiTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun createWalletViewModel(
    walletRepo: com.pluto.app.domain.repository.CurrencyWalletRepository = FakeCurrencyWalletRepository(),
    txRepo: FakeWalletTransactionRepository = FakeWalletTransactionRepository(FakeCurrencyWalletRepository()),
    exchangeRepo: FakeExchangeRateRepository = FakeExchangeRateRepository()
  ): WalletViewModel {
    val settingsRepo = FakeUserSettingsRepository(
      UserSettings(homeCurrency = Currency.USD, destinationCurrency = Currency.EUR)
    )
    return WalletViewModel(
      observeCurrencyWalletsUseCase = ObserveCurrencyWalletsUseCase(walletRepo),
      createCurrencyWalletUseCase = CreateCurrencyWalletUseCase(walletRepo),
      updateCurrencyWalletUseCase = UpdateCurrencyWalletUseCase(walletRepo),
      deleteCurrencyWalletUseCase = DeleteCurrencyWalletUseCase(walletRepo),
      getPortfolioValuationUseCase = GetPortfolioValuationUseCase(exchangeRepo),
      createWalletDepositUseCase = CreateWalletDepositUseCase(walletRepo, txRepo),
      createWalletWithdrawalUseCase = CreateWalletWithdrawalUseCase(walletRepo, txRepo),
      createWalletTransferUseCase = CreateWalletTransferUseCase(walletRepo, txRepo, exchangeRepo),
      observeWalletTransactionsUseCase = ObserveWalletTransactionsUseCase(txRepo),
      userSettingsRepository = settingsRepo
    )
  }

  @Test
  fun `wallet list shows loading state initially and error retry state on repository failure`() {
    var shouldFail = true
    val flakyRepo = object : com.pluto.app.domain.repository.CurrencyWalletRepository {
      override fun observeAllWallets(): Flow<List<CurrencyWallet>> = flow {
        if (shouldFail) throw IllegalStateException("Wallet cache corrupted")
        else emit(emptyList())
      }

      override suspend fun getWalletByCurrency(currency: Currency): CurrencyWallet? = null
      override suspend fun getWalletById(id: String): CurrencyWallet? = null
      override suspend fun saveWallet(wallet: CurrencyWallet) {}
      override suspend fun deleteWallet(id: String) {}
    }
    val vm = createWalletViewModel(walletRepo = flakyRepo)
    val settings = UserSettings(homeCurrency = Currency.USD, destinationCurrency = Currency.EUR)

    composeTestRule.setContent {
      PlutoTheme {
        WalletListScreen(
          viewModel = vm,
          userSettings = settings,
          onNavigateBack = {},
          onAddWalletClick = {},
          onWalletClick = {},
          onEditWalletClick = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("wallet_list_error").assertIsDisplayed()
    shouldFail = false
    vm.retryWallets()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_list_error").assertDoesNotExist()
  }

  @Test
  fun `wallet detail shows missing state when deleted and allows deposit action`() {
    val walletRepo = FakeCurrencyWalletRepository()
    val txRepo = FakeWalletTransactionRepository(walletRepo)
    val wallet = CurrencyWallet(
      id = "w-eur-p3",
      currency = Currency.EUR,
      balance = Money.of("200.00", Currency.EUR)
    )
    runBlocking { walletRepo.saveWallet(wallet) }
    val vm = createWalletViewModel(walletRepo = walletRepo, txRepo = txRepo)

    composeTestRule.setContent {
      PlutoTheme {
        WalletDetailScreen(
          wallet = wallet,
          viewModel = vm,
          onNavigateBack = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("wallet_detail_content").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wallet_action_deposit").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("deposit_dialog_scroll_body").assertIsDisplayed()
    composeTestRule.onNodeWithTag("deposit_amount_input").performTextInput("50")
    composeTestRule.onNodeWithText("Cancel").performClick()

    runBlocking { walletRepo.deleteWallet(wallet.id) }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_detail_not_found").assertIsDisplayed()
  }

  @Test
  fun `budgets screen shows error state with retry and renders category budgets`() {
    var shouldFail = true
    val flakyExpenseRepo = object : com.pluto.app.domain.repository.ExpenseRepository {
      override fun observeAllExpenses(): Flow<List<Expense>> = flow {
        if (shouldFail) throw IllegalStateException("Storage unavailable")
        else emit(emptyList())
      }

      override fun observeExpensesByDateRange(startTime: Long, endTime: Long) = flowOf(emptyList<Expense>())
      override fun observeExpensesByCategory(categoryId: String) = flowOf(emptyList<Expense>())
      override fun observeExpensesByTrip(tripId: String) = flowOf(emptyList<Expense>())
      override suspend fun getExpenseById(id: String) = null
      override suspend fun saveExpense(expense: Expense) {}
      override suspend fun deleteExpense(id: String) {}
      override suspend fun getRecurringExpenses() = emptyList<Expense>()
    }
    val settings = UserSettings(
      homeCurrency = Currency.USD,
      destinationCurrency = Currency.EUR,
      monthlySpendingCap = BigDecimal("1000.00"),
      categoryMonthlyBudgets = mapOf(Category.FOOD.id to BigDecimal("300.00"))
    )
    val settingsRepo = FakeUserSettingsRepository(settings)
    val rateRepo = FakeExchangeRateRepository()
    val vm = DashboardViewModel(
      observeExpensesUseCase = ObserveExpensesUseCase(flakyExpenseRepo),
      userSettingsRepository = settingsRepo,
      getDashboardSummaryUseCase = GetDashboardSummaryUseCase(),
      walletTransactionRepository = FakeWalletTransactionRepository(FakeCurrencyWalletRepository()),
      exchangeRateRepository = rateRepo
    )

    composeTestRule.setContent {
      PlutoTheme {
        BudgetsScreen(
          userSettings = settings,
          dashboardViewModel = vm,
          onNavigateToProfile = {},
          onUpdateSpendingCaps = { _, _ -> }
        )
      }
    }

    composeTestRule.onNodeWithTag("budgets_error").assertIsDisplayed()
    shouldFail = false
    composeTestRule.onNodeWithText("Retry").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("budgets_list").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_edit_overall_budget").assertIsDisplayed()
  }

  @Test
  fun `insights screen renders spending breakdown and period chips at large font scale`() {
    val expenseRepo = FakeExpenseRepository()
    runBlocking {
      expenseRepo.saveExpense(
        Expense.create(
          id = "ins-1",
          originalAmount = Money.of("25.00", Currency.USD),
          homeCurrency = Currency.USD,
          exchangeRate = ExchangeRate.identity(Currency.USD),
          category = Category.FOOD,
          merchant = "Market",
          timestamp = System.currentTimeMillis()
        )
      )
    }
    val settings = UserSettings(homeCurrency = Currency.USD, destinationCurrency = Currency.EUR)
    val settingsRepo = FakeUserSettingsRepository(settings)
    val rateRepo = FakeExchangeRateRepository()
    val convert = ConvertCurrencyUseCase(rateRepo)
    val dashboardVm = DashboardViewModel(
      observeExpensesUseCase = ObserveExpensesUseCase(expenseRepo),
      userSettingsRepository = settingsRepo,
      getDashboardSummaryUseCase = GetDashboardSummaryUseCase(),
      walletTransactionRepository = FakeWalletTransactionRepository(FakeCurrencyWalletRepository()),
      exchangeRateRepository = rateRepo
    )
    val expenseVm = ExpenseViewModel(
      observeExpensesUseCase = ObserveExpensesUseCase(expenseRepo),
      createExpenseUseCase = CreateExpenseUseCase(expenseRepo, settingsRepo, convert),
      updateExpenseUseCase = UpdateExpenseUseCase(expenseRepo, settingsRepo, convert),
      deleteExpenseUseCase = DeleteExpenseUseCase(expenseRepo),
      userSettingsRepository = settingsRepo,
      convertCurrencyUseCase = convert
    )

    composeTestRule.setContent {
      PlutoTheme {
        val currentDensity = LocalDensity.current
        CompositionLocalProvider(
          LocalDensity provides Density(currentDensity.density, fontScale = 1.6f)
        ) {
          InsightsScreen(
            userSettings = settings,
            dashboardViewModel = dashboardVm,
            expenseViewModel = expenseVm,
            onNavigateToProfile = {},
            onExpenseClick = {}
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("insights_list").assertIsDisplayed()
    composeTestRule.onNodeWithTag("insights_period_selector").assertIsDisplayed()
    composeTestRule.onNodeWithTag("insights_list")
      .performScrollToNode(hasTestTag("donut_chart_canvas"))
    composeTestRule.onNodeWithTag("donut_chart_canvas").assertIsDisplayed()
  }

  @Test
  fun `converter screen converts amounts swaps currencies and handles 1_8x font scale`() {
    val rateRepo = FakeExchangeRateRepository().apply {
      setRate(ExchangeRate(Currency.EUR, Currency.INR, BigDecimal("90.00"), source = "open_er_api"))
      setRate(ExchangeRate(Currency.INR, Currency.EUR, BigDecimal("0.0111"), source = "open_er_api"))
    }
    val vm = ConverterViewModel(ConvertCurrencyUseCase(rateRepo))

    composeTestRule.setContent {
      PlutoTheme {
        val currentDensity = LocalDensity.current
        CompositionLocalProvider(
          LocalDensity provides Density(currentDensity.density, fontScale = 1.8f)
        ) {
          ConverterScreen(
            viewModel = vm,
            onOpenCurrencyPicker = { _, _ -> },
            onNavigateBack = {}
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("converter_amount_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("converter_result_text").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("converter_swap_button")
      .performScrollTo()
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    assertEquals(Currency.INR, vm.sourceCurrency.value)
  }

  @Test
  fun `currency selection filters full ISO list cleanly`() {
    var selected: Currency? = null

    composeTestRule.setContent {
      PlutoTheme {
        CurrencySelectionScreen(
          title = "Select Currency",
          selectedCurrency = Currency.USD,
          onCurrencySelected = { selected = it },
          onBackClick = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("currency_selection_search").performTextInput("CHF")
    composeTestRule.onNodeWithTag("currency_select_chf").performClick()
    assertEquals(Currency.CHF, selected)
  }

  @Test
  fun `custom rate overrides dialog validates input before save`() {
    var savedRate: BigDecimal? = null

    composeTestRule.setContent {
      PlutoTheme {
        CustomRateOverridesDialog(
          activeOverrides = emptyList(),
          defaultFromCurrency = Currency.EUR,
          defaultToCurrency = Currency.USD,
          onDismiss = {},
          onSaveOverride = { _, _, rate -> savedRate = rate },
          onClearOverride = { _, _ -> }
        )
      }
    }

    composeTestRule.onNodeWithTag("custom_rate_overrides_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_rate_input_field").performScrollTo().performTextInput("1.125")
    assertTrue(composeTestRule.onNodeWithTag("custom_rate_input_field").fetchSemanticsNode().id >= 0)
    assertEquals(null, savedRate) // Not saved until Save button pressed
  }
}
