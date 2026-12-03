package com.pluto.app.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pluto.app.R
import com.pluto.app.domain.model.Category
import com.pluto.app.domain.model.CurrencyWallet
import com.pluto.app.domain.model.DashboardSummary
import com.pluto.app.domain.model.Expense
import com.pluto.app.domain.model.HomeLayoutPresets
import com.pluto.app.domain.model.HomeModuleId
import com.pluto.app.domain.model.PortfolioValuationSummary
import com.pluto.app.domain.model.UnifiedTransactionItem
import com.pluto.app.domain.model.UnifiedTransactionType
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.components.PlutoCard
import com.pluto.app.ui.components.SectionHeader
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.ui.theme.PlutoSwissHomeTheme
import com.pluto.app.ui.theme.PlutoThemeDefaults
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun HomeDashboardContent(
  summary: DashboardSummary,
  userSettings: UserSettings,
  onOpenCapsDialog: () -> Unit,
  onOpenCategoryBudgetsDialog: () -> Unit,
  onOpenCycleDialog: () -> Unit = {},
  onOpenTimeZonePicker: () -> Unit = {},
  onOpenCustomizeSheet: () -> Unit = {},
  onUpdateWarningThreshold: (BigDecimal?, Boolean) -> Unit = { _, _ -> },
  onTestNotification: () -> Boolean = { false },
  onAddExpenseClick: () -> Unit,
  onExpenseClick: (Expense) -> Unit,
  portfolioValuation: PortfolioValuationSummary? = null,
  wallets: List<CurrencyWallet> = emptyList(),
  fxStatus: DashboardFxStatus? = null,
  isEmptyState: Boolean = false,
  onNavigateToWallets: () -> Unit = {},
  onNavigateToConvert: () -> Unit = {},
  onNavigateToExpenses: () -> Unit = {},
  onAddIncomeClick: () -> Unit = {},
  onTransferClick: () -> Unit = {}
) {
  PlutoSwissHomeTheme {
    val swiss = PlutoThemeDefaults.swissHomeColors
    var isCategoryExpanded by remember { mutableStateOf(false) }
    val activeModules = remember(userSettings.homeModules, userSettings.dashboardPreset) {
      HomeLayoutPresets.normalize(userSettings.homeModules, userSettings.dashboardPreset)
        .filter { it.isEnabled }
    }

    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      BoxWithConstraints(
        modifier = Modifier
          .widthIn(max = 840.dp)
          .fillMaxSize()
      ) {
        val isWideCockpit = maxWidth >= 680.dp

        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PlutoSpacing.xl, vertical = PlutoSpacing.sm)
            .animateContentSize(),
          verticalArrangement = Arrangement.spacedBy(PlutoSpacing.lg)
        ) {
          // 1. Live Dual-Zone Telemetry Strip
          DualZoneClockHeaderChip(
            userSettings = userSettings,
            onClick = onOpenTimeZonePicker,
            outerPadding = PaddingValues(0.dp)
          )

          // 2. Primary Swiss Cockpit Hero (Burn Rate Ring + Swipeable Wallet Deck)
          if (isWideCockpit) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("home_wide_cockpit_row"),
              horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.lg),
              verticalAlignment = Alignment.Top
            ) {
              CycleRunwayRingHero(
                summary = summary,
                userSettings = userSettings,
                fxStatus = fxStatus,
                onEditCycleClick = onOpenCycleDialog,
                onOpenCapsDialog = onOpenCapsDialog,
                modifier = Modifier.weight(1f)
              )
              SwipeableWalletDeck(
                portfolioValuation = portfolioValuation,
                userSettings = userSettings,
                wallets = wallets,
                fxStatus = fxStatus,
                onNavigateToWallets = onNavigateToWallets,
                modifier = Modifier.weight(1f)
              )
            }
          } else {
            CycleRunwayRingHero(
              summary = summary,
              userSettings = userSettings,
              fxStatus = fxStatus,
              onEditCycleClick = onOpenCycleDialog,
              onOpenCapsDialog = onOpenCapsDialog
            )

            SwipeableWalletDeck(
              portfolioValuation = portfolioValuation,
              userSettings = userSettings,
              wallets = wallets,
              fxStatus = fxStatus,
              onNavigateToWallets = onNavigateToWallets
            )
          }

          // 3. Swiss 4-Action Quick Strip (+ Expense, Convert, Transfer, + Income)
          FixedActionDock(
            onAddExpense = onAddExpenseClick,
            onConvert = onNavigateToConvert,
            onTransfer = onTransferClick,
            onAddIncome = onAddIncomeClick
          )

          if (isEmptyState) {
            PlutoCard(
              shape = PlutoShapes.extraLarge,
              containerColor = swiss.surface,
              borderColor = swiss.hairline,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("home_empty_welcome_banner")
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(PlutoSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(PlutoSpacing.xs)
              ) {
                Text(
                  text = stringResource(R.string.home_empty_welcome_title),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = swiss.ink
                )
                Text(
                  text = stringResource(
                    R.string.home_empty_welcome_body,
                    userSettings.destinationCurrency.code
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = swiss.inkMuted
                )
              }
            }
          }

          // 4. Streamlined Customizable Modular Feed
          activeModules.forEach { module ->
            when (module.id) {
              HomeModuleId.STACKED_WALLETS -> {
                PortfolioOverviewModuleCard(
                  portfolioValuation = portfolioValuation,
                  wallets = wallets,
                  userSettings = userSettings,
                  fxStatus = fxStatus,
                  onNavigateToWallets = onNavigateToWallets
                )
              }

              HomeModuleId.DAILY_SAFE_TO_SPEND -> {
                DailySafeToSpendModuleCard(
                  summary = summary,
                  userSettings = userSettings,
                  onOpenCapsDialog = onOpenCapsDialog,
                  onUpdateWarningThreshold = onUpdateWarningThreshold,
                  onTestNotification = onTestNotification
                )
              }

              HomeModuleId.CYCLE_RUNWAY -> {
                CycleRunwayModuleCard(
                  runwaySummary = summary.cycleRunwaySummary,
                  userSettings = userSettings,
                  onEditCycleClick = onOpenCycleDialog
                )
              }

              HomeModuleId.CASH_FLOW_SUMMARY -> {
                CashFlowSummaryBar(
                  summary = summary,
                  modifier = Modifier.testTag("module_card_cash_flow_summary")
                )
              }

              HomeModuleId.SPENDING_TREND -> {
                SpendingTrendCard(summary = summary)
              }

              HomeModuleId.CATEGORY_BUDGETS -> {
                CategoryBudgetsModuleCard(
                  categories = summary.categoryBreakdowns,
                  isExpanded = isCategoryExpanded,
                  onToggle = { isCategoryExpanded = !isCategoryExpanded },
                  onManageBudgetsClick = onOpenCategoryBudgetsDialog
                )
              }

              HomeModuleId.RECENT_EXPENSES -> {
                ManageExpensesSection(
                  items = summary.unifiedRecentTransactions,
                  onExpenseClick = onExpenseClick,
                  onViewAllClick = onNavigateToExpenses,
                  onAddExpenseClick = onAddExpenseClick
                )
              }
            }
          }

          // 5. Customize Home Trigger
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
          ) {
            PlutoButton(
              text = stringResource(R.string.home_customize_cta),
              onClick = onOpenCustomizeSheet,
              variant = PlutoButtonVariant.OUTLINED,
              leadingIcon = Icons.Rounded.Tune,
              testTag = "customize_home_button"
            )
          }

          Spacer(modifier = Modifier.height(80.dp))
        }
      }
    }
  }
}

/**
 * Recent Expenses section rendered as a crisp Swiss monochrome ledger card.
 */
@Composable
fun ManageExpensesSection(
  items: List<UnifiedTransactionItem>,
  onExpenseClick: (Expense) -> Unit,
  onViewAllClick: () -> Unit,
  onAddExpenseClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("manage_expenses_section")
  ) {
    SectionHeader(
      title = "Recent Activity",
      actionText = "View All",
      onActionClick = onViewAllClick,
      actionTestTag = "manage_expenses_view_all_button"
    )

    Spacer(modifier = Modifier.height(PlutoSpacing.xs))

    val expenseItems = items.filter { it.type == UnifiedTransactionType.EXPENSE }.take(4)
    if (expenseItems.isEmpty()) {
      PlutoCard(
        shape = PlutoShapes.extraLarge,
        borderColor = MaterialTheme.colorScheme.outline,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(PlutoSpacing.xxl),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "No recorded expenses yet",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(PlutoSpacing.md))
          PlutoButton(
            text = "Log an Expense",
            onClick = onAddExpenseClick,
            variant = PlutoButtonVariant.OUTLINED
          )
        }
      }
    } else {
      PlutoCard(
        shape = PlutoShapes.extraLarge,
        borderColor = MaterialTheme.colorScheme.outline,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(vertical = PlutoSpacing.xs)) {
          val dateFormatter = remember { SimpleDateFormat("hh:mm a • dd MMM", Locale.US) }
          expenseItems.forEachIndexed { index, item ->
            val expense = item.originalExpense
            val category = expense?.category ?: Category.OTHER
            val formattedDate = dateFormatter.format(Date(item.timestamp))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable { if (expense != null) onExpenseClick(expense) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(40.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = when (category) {
                      Category.FOOD -> Icons.Rounded.Paid
                      Category.TRANSPORT -> Icons.Rounded.FlightTakeoff
                      else -> Icons.AutoMirrored.Rounded.ReceiptLong
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }

              Spacer(modifier = Modifier.width(14.dp))

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = formattedDate,
                  style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                  letterSpacing = 0.2.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              Spacer(modifier = Modifier.width(PlutoSpacing.sm))

              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = item.primaryAmountFormatted,
                  style = MaterialTheme.typography.bodyLarge.merge(PlutoNumericStyle),
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.testTag("recent_activity_primary_amount")
                )
                item.secondaryAmountFormatted?.let { secondary ->
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = secondary,
                    style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("recent_activity_secondary_amount")
                  )
                }
              }
            }

            if (index < expenseItems.lastIndex) {
              HorizontalDivider(
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 16.dp)
              )
            }
          }
        }
      }
    }
  }
}
