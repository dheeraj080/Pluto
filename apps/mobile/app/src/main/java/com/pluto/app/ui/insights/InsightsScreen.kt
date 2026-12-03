package com.pluto.app.ui.insights

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pluto.app.domain.model.CurrencySpendingSummary
import com.pluto.app.domain.model.DashboardPeriod
import com.pluto.app.domain.model.DashboardSummary
import com.pluto.app.domain.model.Expense
import com.pluto.app.domain.model.Money
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.ui.components.CategoryBreakdownChart
import com.pluto.app.ui.components.CurrencyBadge
import com.pluto.app.ui.components.DualCurrencyAmountView
import com.pluto.app.ui.components.EmptyState
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.components.PlutoCard
import com.pluto.app.ui.components.PlutoMetricTile
import com.pluto.app.ui.components.dualAmount
import com.pluto.app.ui.components.pairedAmount
import com.pluto.app.ui.expenses.ExpenseListUiState
import com.pluto.app.ui.expenses.ExpenseViewModel
import com.pluto.app.ui.home.DashboardUiState
import com.pluto.app.ui.home.DashboardViewModel
import com.pluto.app.ui.home.SpendingTrendCard
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.parseCategoryColor
import com.pluto.app.ui.theme.plutoHeading
import com.pluto.app.util.ExpenseExportService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
  PDF("PDF Statement (Formatted Document)", ".pdf", "application/pdf"),
  CSV("CSV Spreadsheet (Excel / Accounting)", ".csv", "text/csv"),
  CLIPBOARD("Text Summary (Clipboard)", ".txt", "text/plain")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
  userSettings: UserSettings,
  dashboardViewModel: DashboardViewModel,
  expenseViewModel: ExpenseViewModel,
  onNavigateToProfile: () -> Unit,
  onExpenseClick: (Expense) -> Unit,
  onShowSnackbar: (String) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val uiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
  val selectedPeriod by dashboardViewModel.selectedPeriod.collectAsStateWithLifecycle()
  val expenseListUiState by expenseViewModel.expenseListState.collectAsStateWithLifecycle()

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("insights_screen"),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "ANALYTICS & REPORTS",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "Insights",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.plutoHeading()
            )
          }
        },
        actions = {
          IconButton(
            onClick = onNavigateToProfile,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("insights_profile_button")
              .padding(end = 8.dp)
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.size(38.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.AccountCircle,
                  contentDescription = "Profile and Settings",
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(22.dp)
                )
              }
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background
        )
      )
    }
  ) { innerPadding ->
    val dashState = uiState
    val expState = expenseListUiState

    when {
      dashState is DashboardUiState.Loading || expState is ExpenseListUiState.Loading -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .testTag("insights_loading_container"),
          contentAlignment = Alignment.Center
        ) {
          CircularProgressIndicator(modifier = Modifier.testTag("insights_loading"))
        }
      }

      dashState is DashboardUiState.Error -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .testTag("insights_error"),
          contentAlignment = Alignment.Center
        ) {
          EmptyState(
            icon = Icons.Rounded.Warning,
            title = "Couldn't load insights",
            description = dashState.message,
            actionText = "Retry",
            onActionClick = {
              dashboardViewModel.retry()
              expenseViewModel.retryExpensesList()
            },
            actionTestTag = "insights_retry_button",
            modifier = Modifier.widthIn(max = 520.dp)
          )
        }
      }

      expState is ExpenseListUiState.Error -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .testTag("insights_error"),
          contentAlignment = Alignment.Center
        ) {
          EmptyState(
            icon = Icons.Rounded.Warning,
            title = "Couldn't load expense insights",
            description = expState.message,
            actionText = "Retry",
            onActionClick = {
              expenseViewModel.retryExpensesList()
              dashboardViewModel.retry()
            },
            actionTestTag = "insights_retry_button",
            modifier = Modifier.widthIn(max = 520.dp)
          )
        }
      }

      dashState is DashboardUiState.Content || dashState is DashboardUiState.Empty -> {
        val summary = if (dashState is DashboardUiState.Content) {
          dashState.summary
        } else {
          (dashState as DashboardUiState.Empty).summary
        }
        val allExpenses = (expState as? ExpenseListUiState.Success)?.allExpenses ?: emptyList()
        InsightsContent(
          summary = summary,
          userSettings = userSettings,
          selectedPeriod = selectedPeriod,
          onPeriodSelected = dashboardViewModel::onPeriodSelected,
          allExpenses = allExpenses,
          onExpenseClick = onExpenseClick,
          onShowSnackbar = onShowSnackbar,
          modifier = Modifier.padding(innerPadding)
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InsightsContent(
  summary: DashboardSummary,
  userSettings: UserSettings,
  selectedPeriod: DashboardPeriod,
  onPeriodSelected: (DashboardPeriod) -> Unit,
  allExpenses: List<Expense>,
  onExpenseClick: (Expense) -> Unit,
  onShowSnackbar: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  val totalSpent = dualAmount(summary.totalDestSpending, summary.totalHomeSpending)
  val dailyBurn = dualAmount(summary.thirtyDayDailyAvgDest, summary.thirtyDayDailyAvgHome)

  val periodExpenses = remember(allExpenses, selectedPeriod, userSettings.customCycleSettings) {
    val bounds = selectedPeriod.getBounds(
      customStart = userSettings.customCycleSettings.startDate,
      customEnd = userSettings.customCycleSettings.endDate
    )
    allExpenses.filter { it.timestamp in bounds.first..bounds.second }
  }

  var isExporting by remember { mutableStateOf(false) }

  fun exportAndShare(format: ExportFormat) {
    if (periodExpenses.isEmpty()) {
      onShowSnackbar("No expenses found for ${selectedPeriod.label} to export.")
      return
    }

    isExporting = true
    coroutineScope.launch {
      try {
        when (format) {          ExportFormat.PDF -> {
            val pdfFile = withContext(Dispatchers.IO) {
              ExpenseExportService.generatePdf(
                context = context,
                expenses = periodExpenses,
                categorySummaries = summary.categoryBreakdowns,
                homeCurrency = userSettings.homeCurrency,
                periodTitle = selectedPeriod.label,
                totalHomeSpentStr = summary.totalHomeSpending.format()
              )
            }
            ExpenseExportService.shareFile(
              context = context,
              file = pdfFile,
              mimeType = "application/pdf",
              title = "Pluto Expense Report (${selectedPeriod.label})"
            )
            onShowSnackbar("PDF Statement generated and ready to share!")
          }

          ExportFormat.CSV -> {
            val csvContent = withContext(Dispatchers.Default) {
              ExpenseExportService.generateCsv(
                expenses = periodExpenses,
                homeCurrency = userSettings.homeCurrency,
                periodTitle = selectedPeriod.label
              )
            }
            val csvFile = withContext(Dispatchers.IO) {
              ExpenseExportService.saveCsvToCache(
                context = context,
                csvContent = csvContent,
                periodTitle = selectedPeriod.label
              )
            }
            ExpenseExportService.shareFile(
              context = context,
              file = csvFile,
              mimeType = "text/csv",
              title = "Pluto Expenses Export (${selectedPeriod.label})"
            )
            onShowSnackbar("CSV Spreadsheet generated and ready to share!")
          }

          ExportFormat.CLIPBOARD -> {
            val reportText = buildString {
              appendLine("Pluto Financial Report")
              appendLine("Period: ${selectedPeriod.label}")
              appendLine("Total Spent: ${totalSpent.compactLabel()}")
              appendLine("Daily Burn Rate: ${dailyBurn.compactLabel()}")
              appendLine("Categories Breakdown:")
              summary.categoryBreakdowns.forEach { cat ->
                appendLine("- ${cat.category.name}: ${dualAmount(cat.totalDestAmount, cat.totalHomeAmount).compactLabel()} (${cat.percentageOfTotal}%)")
              }
              appendLine("\nGenerated via Pluto Cross-Currency Tracker")
            }
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Spending Report", reportText))
            onShowSnackbar("Spending report copied to clipboard!")
          }
        }
      } catch (e: Exception) {
        onShowSnackbar("Export failed: ${e.message}")
      } finally {
        isExporting = false
      }
    }
  }

  val txCount = periodExpenses.size
  val avgPerExpense = remember(
    periodExpenses,
    summary.totalHomeSpending,
    summary.totalDestSpending,
    userSettings.homeCurrency
  ) {
    if (periodExpenses.isNotEmpty()) {
      val divisor = BigDecimal(periodExpenses.size)
      val avgHome = Money.of(
        summary.totalHomeSpending.amount.divide(divisor, 2, java.math.RoundingMode.HALF_UP),
        userSettings.homeCurrency
      )
      val avgDest = summary.totalDestSpending?.let { destTotal ->
        Money.of(
          destTotal.amount.divide(divisor, 2, java.math.RoundingMode.HALF_UP),
          destTotal.currency
        )
      }
      dualAmount(avgDest, avgHome)
    } else {
      dualAmount(null, Money.zero(userSettings.homeCurrency))
    }
  }
  val topExpenses = remember(periodExpenses) {
    periodExpenses
      .sortedByDescending { it.homeAmount.amount }
      .take(5)
  }
  val hasPeriodData = summary.hasExpensesInPeriod || periodExpenses.isNotEmpty()
  val maxCurrencyHome = remember(summary.currencyBreakdowns) {
    summary.currencyBreakdowns.maxOfOrNull { it.totalHomeEquivalent.amount } ?: BigDecimal.ONE
  }
  val totalHomeForShare = remember(summary.totalHomeSpending) {
    summary.totalHomeSpending.amount.takeIf { it > BigDecimal.ZERO } ?: BigDecimal.ONE
  }
  val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    val isWideChartsLayout = maxWidth >= 680.dp

    LazyColumn(
      modifier = Modifier
        .widthIn(max = 960.dp)
        .fillMaxSize()
        .testTag("insights_list"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // 1. Monochrome Period Filter Chips
      item(key = "insights_period_selector") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("insights_period_selector"),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          DashboardPeriod.entries.forEach { period ->
            val isSelected = selectedPeriod == period
            FilterChip(
              selected = isSelected,
              onClick = { onPeriodSelected(period) },
              label = {
                Text(
                  text = period.label,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surface,
                labelColor = MaterialTheme.colorScheme.onSurface,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isSelected,
                borderColor = MaterialTheme.colorScheme.outline,
                selectedBorderColor = MaterialTheme.colorScheme.primary
              ),
              modifier = Modifier
                .testTag("insights_period_${period.name.lowercase(Locale.ROOT)}")
                .minimumInteractiveComponentSize()
            )
          }
        }
      }

      if (!hasPeriodData) {
        item(key = "insights_empty_period") {
          PlutoCard(
            modifier = Modifier.fillMaxWidth(),
            shape = PlutoShapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface,
            borderColor = MaterialTheme.colorScheme.outline,
            testTag = "insights_empty_state"
          ) {
            EmptyState(
              icon = Icons.Rounded.Insights,
              title = "No spending for ${selectedPeriod.label}",
              description = if (summary.totalAllTimeExpensesCount > 0) {
                "You have recorded expenses in other timeframes. Switch the period filter above to view your analytics."
              } else {
                "Log expenses from the Home or Expenses tab to unlock trend curves, category breakdowns, and accountant exports."
              }
            )
          }
        }
      } else {
        // 2. Swiss Inverse Monochrome Spend Hero
        item(key = "insights_total_spent_card") {
          val heroInk = MaterialTheme.colorScheme.primary
          val heroOnInk = MaterialTheme.colorScheme.onPrimary
          PlutoCard(
            modifier = Modifier.fillMaxWidth(),
            shape = PlutoShapes.extraLarge,
            containerColor = heroInk,
            contentColor = heroOnInk,
            borderColor = heroInk,
            testTag = "insights_total_spent_card"
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .clip(CircleShape)
                      .background(heroOnInk)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "PERIOD SPEND · ${selectedPeriod.label.uppercase(Locale.US)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = heroOnInk.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                  shape = PlutoShapes.small,
                  color = heroOnInk.copy(alpha = 0.14f),
                  border = BorderStroke(1.dp, heroOnInk.copy(alpha = 0.22f))
                ) {
                  Text(
                    text = "$txCount TX",
                    style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                    fontWeight = FontWeight.Bold,
                    color = heroOnInk,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                  )
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              Text(
                text = totalSpent.primary,
                style = MaterialTheme.typography.displaySmall.merge(PlutoNumericStyle),
                fontWeight = FontWeight.Bold,
                color = heroOnInk
              )
              totalSpent.secondary?.let { secondary ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "$secondary in ${userSettings.homeCurrency.code}",
                  style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
                  color = heroOnInk.copy(alpha = 0.76f)
                )
              }

              Spacer(modifier = Modifier.height(14.dp))
              HorizontalDivider(color = heroOnInk.copy(alpha = 0.16f))
              Spacer(modifier = Modifier.height(12.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "CATEGORIES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = heroOnInk.copy(alpha = 0.68f)
                  )
                  Text(
                    text = "${summary.categoryBreakdowns.size} active",
                    style = MaterialTheme.typography.labelLarge.merge(PlutoNumericStyle),
                    fontWeight = FontWeight.SemiBold,
                    color = heroOnInk
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "CURRENCIES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = heroOnInk.copy(alpha = 0.68f)
                  )
                  Text(
                    text = "${summary.currencyBreakdowns.size.coerceAtLeast(1)} tracked",
                    style = MaterialTheme.typography.labelLarge.merge(PlutoNumericStyle),
                    fontWeight = FontWeight.SemiBold,
                    color = heroOnInk
                  )
                }
              }
            }
          }
        }

        // 3. Paired Telemetry Metric Tiles
        item(key = "insights_velocity_tiles") {
          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fontScale = LocalDensity.current.fontScale
            val stackTiles = maxWidth < 330.dp || fontScale >= 1.35f

            if (stackTiles) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                PlutoMetricTile(
                  label = "Daily Burn Rate",
                  value = dailyBurn,
                  leadingIcon = Icons.Rounded.Speed,
                  iconTint = MaterialTheme.colorScheme.onSurface,
                  shape = PlutoShapes.large,
                  testTag = "insights_burn_rate_card",
                  modifier = Modifier.fillMaxWidth()
                )
                PlutoMetricTile(
                  label = "Avg / Expense",
                  primaryValue = avgPerExpense.primary,
                  secondaryValue = listOfNotNull(
                    avgPerExpense.secondary,
                    "${summary.categoryBreakdowns.size} active categories"
                  ).joinToString(" · "),
                  leadingIcon = Icons.AutoMirrored.Rounded.TrendingUp,
                  iconTint = MaterialTheme.colorScheme.onSurface,
                  shape = PlutoShapes.large,
                  testTag = "insights_avg_expense_card",
                  modifier = Modifier.fillMaxWidth()
                )
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                PlutoMetricTile(
                  label = "Daily Burn Rate",
                  value = dailyBurn,
                  leadingIcon = Icons.Rounded.Speed,
                  iconTint = MaterialTheme.colorScheme.onSurface,
                  shape = PlutoShapes.large,
                  testTag = "insights_burn_rate_card",
                  modifier = Modifier.weight(1f)
                )
                PlutoMetricTile(
                  label = "Avg / Expense",
                  primaryValue = avgPerExpense.primary,
                  secondaryValue = listOfNotNull(
                    avgPerExpense.secondary,
                    "${summary.categoryBreakdowns.size} active categories"
                  ).joinToString(" · "),
                  leadingIcon = Icons.AutoMirrored.Rounded.TrendingUp,
                  iconTint = MaterialTheme.colorScheme.onSurface,
                  shape = PlutoShapes.large,
                  testTag = "insights_avg_expense_card",
                  modifier = Modifier.weight(1f)
                )
              }
            }
          }
        }

        // 4. Adaptive Charts Section (Side-by-side on wide screens, stacked individually on phones)
        if (isWideChartsLayout) {
          item(key = "insights_charts_row") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              verticalAlignment = Alignment.Top
            ) {
              SpendingTrendCard(
                summary = summary,
                modifier = Modifier.weight(1f)
              )
              CategoryBreakdownChart(
                categorySummaries = summary.categoryBreakdowns,
                homeCurrency = userSettings.homeCurrency,
                totalHomeSpending = summary.totalHomeSpending,
                totalDestSpending = summary.totalDestSpending,
                modifier = Modifier.weight(1f)
              )
            }
          }
        } else {
          item(key = "insights_spending_trend") {
            SpendingTrendCard(summary = summary)
          }

          item(key = "insights_category_breakdown") {
            CategoryBreakdownChart(
              categorySummaries = summary.categoryBreakdowns,
              homeCurrency = userSettings.homeCurrency,
              totalHomeSpending = summary.totalHomeSpending,
              totalDestSpending = summary.totalDestSpending
            )
          }
        }

        // 5. Multi-Currency Exposure Distribution
        if (summary.currencyBreakdowns.isNotEmpty()) {
          item(key = "insights_currency_breakdown_card") {
            PlutoCard(
              modifier = Modifier.fillMaxWidth(),
              shape = PlutoShapes.extraLarge,
              testTag = "insights_currency_breakdown_card"
            ) {
              Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(34.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Rounded.CurrencyExchange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(
                      text = "CURRENCY EXPOSURE",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 0.8.sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                      text = "Currency Distribution",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.plutoHeading()
                    )
                  }
                }

                Spacer(modifier = Modifier.height(14.dp))

                summary.currencyBreakdowns.forEachIndexed { index, curSummary ->
                  val ratio = if (maxCurrencyHome > BigDecimal.ZERO) {
                    (curSummary.totalHomeEquivalent.amount.toDouble() / maxCurrencyHome.toDouble()).toFloat().coerceIn(0.05f, 1f)
                  } else 0f
                  val sharePct = ((curSummary.totalHomeEquivalent.amount.toDouble() / totalHomeForShare.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                  CurrencyDistributionRow(
                    curSummary = curSummary,
                    barProgress = ratio,
                    sharePercent = sharePct
                  )
                  if (index < summary.currencyBreakdowns.lastIndex) {
                    HorizontalDivider(
                      modifier = Modifier.padding(vertical = 12.dp),
                      color = MaterialTheme.colorScheme.outline
                    )
                  }
                }
              }
            }
          }
        }

        // 6. Highest Expenses Ledger
        if (topExpenses.isNotEmpty()) {
          item(key = "insights_top_expenses_card") {
            PlutoCard(
              modifier = Modifier.fillMaxWidth(),
              shape = PlutoShapes.extraLarge,
              testTag = "insights_top_expenses_card"
            ) {
              Column(modifier = Modifier.padding(18.dp)) {
                Text(
                  text = "LARGEST ENTRIES",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.8.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "Highest Expenses (${selectedPeriod.label})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.plutoHeading()
                )

                Spacer(modifier = Modifier.height(12.dp))

                topExpenses.forEachIndexed { index, exp ->
                  val title = if (exp.note.isNotBlank()) exp.note else if (exp.merchant.isNotBlank()) exp.merchant else exp.category.name
                  val catColor = parseCategoryColor(exp.category.colorHex)
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .clip(PlutoShapes.medium)
                      .clickable(role = Role.Button) { onExpenseClick(exp) }
                      .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.weight(1f)
                    ) {
                      Surface(
                        shape = CircleShape,
                        color = catColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(36.dp)
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Text(
                            text = exp.category.name.take(1).uppercase(Locale.US),
                            fontWeight = FontWeight.Bold,
                            color = catColor
                          )
                        }
                      }
                      Spacer(modifier = Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = title,
                          style = MaterialTheme.typography.bodyMedium,
                          fontWeight = FontWeight.SemiBold,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis
                        )
                        Text(
                          text = dateFormat.format(Date(exp.timestamp)),
                          style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val expensePair = pairedAmount(exp.originalAmount, exp.homeAmount)
                    DualCurrencyAmountView(
                      primaryAmount = expensePair.primary,
                      secondaryAmount = expensePair.secondary,
                      primaryStyle = MaterialTheme.typography.titleSmall,
                      secondaryStyle = MaterialTheme.typography.bodySmall,
                      secondaryFontWeight = FontWeight.Normal,
                      horizontalAlignment = Alignment.End
                    )
                  }
                  if (index < topExpenses.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                  }
                }
              }
            }
          }
        }

        // 7. Single Non-Redundant Statement Export Dock (PDF, CSV, Copy Text)
        item(key = "insights_export_summary_card") {
          PlutoCard(
            modifier = Modifier.fillMaxWidth(),
            shape = PlutoShapes.extraLarge,
            testTag = "insights_export_summary_card"
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(36.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "STATEMENT EXPORT",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 0.8.sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                      text = "Export Expense Reports",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.plutoHeading()
                    )
                  }
                }

                if (isExporting) {
                  Spacer(modifier = Modifier.width(8.dp))
                  CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = "Export ${periodExpenses.size} expenses recorded during ${selectedPeriod.label}. Share formatted PDF statements, CSV spreadsheets, or copy a text summary.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
              )

              Spacer(modifier = Modifier.height(16.dp))

              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                PlutoButton(
                  text = "PDF Statement",
                  onClick = { exportAndShare(ExportFormat.PDF) },
                  enabled = !isExporting && periodExpenses.isNotEmpty(),
                  leadingIcon = Icons.Rounded.PictureAsPdf,
                  modifier = Modifier
                    .weight(1f, fill = true)
                    .widthIn(min = 140.dp),
                  testTag = "btn_export_pdf"
                )

                PlutoButton(
                  text = "CSV (Excel)",
                  onClick = { exportAndShare(ExportFormat.CSV) },
                  variant = PlutoButtonVariant.OUTLINED,
                  enabled = !isExporting && periodExpenses.isNotEmpty(),
                  leadingIcon = Icons.Rounded.TableChart,
                  modifier = Modifier
                    .weight(1f, fill = true)
                    .widthIn(min = 140.dp),
                  testTag = "btn_export_csv"
                )

                PlutoButton(
                  text = "Copy Text",
                  onClick = { exportAndShare(ExportFormat.CLIPBOARD) },
                  variant = PlutoButtonVariant.OUTLINED,
                  enabled = !isExporting && periodExpenses.isNotEmpty(),
                  leadingIcon = Icons.Rounded.ContentCopy,
                  modifier = Modifier.fillMaxWidth(),
                  testTag = "btn_copy_summary"
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CurrencyDistributionRow(
  curSummary: CurrencySpendingSummary,
  barProgress: Float,
  sharePercent: Int,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth()
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val fontScale = LocalDensity.current.fontScale
      val stackAmount = maxWidth < 310.dp || fontScale >= 1.3f

      val leftInfo: @Composable (Modifier) -> Unit = { m ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = m) {
          CurrencyBadge(currency = curSummary.currency)
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = curSummary.currency.name,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${curSummary.transactionCount} transactions · $sharePercent% share",
              style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      if (stackAmount) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          val currencyPair = pairedAmount(curSummary.totalOriginalAmount, curSummary.totalHomeEquivalent)
          leftInfo(Modifier.fillMaxWidth())
          DualCurrencyAmountView(
            primaryAmount = currencyPair.primary,
            secondaryAmount = currencyPair.secondary,
            primaryStyle = MaterialTheme.typography.titleSmall,
            secondaryStyle = MaterialTheme.typography.bodySmall,
            secondaryFontWeight = FontWeight.Normal,
            horizontalAlignment = Alignment.Start
          )
        }
      } else {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          leftInfo(Modifier.weight(1f))
          val currencyPair = pairedAmount(curSummary.totalOriginalAmount, curSummary.totalHomeEquivalent)
          DualCurrencyAmountView(
            primaryAmount = currencyPair.primary,
            secondaryAmount = currencyPair.secondary,
            primaryStyle = MaterialTheme.typography.titleSmall,
            secondaryStyle = MaterialTheme.typography.bodySmall,
            secondaryFontWeight = FontWeight.Normal,
            horizontalAlignment = Alignment.End
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    LinearProgressIndicator(
      progress = { barProgress },
      modifier = Modifier
        .fillMaxWidth()
        .height(4.dp)
        .clip(PlutoShapes.extraSmall),
      color = MaterialTheme.colorScheme.primary,
      trackColor = MaterialTheme.colorScheme.surfaceVariant,
      strokeCap = StrokeCap.Round
    )
  }
}
