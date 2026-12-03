package com.pluto.app.ui.budgets

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pluto.app.domain.model.CategorySpendingSummary
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.DashboardSummary
import com.pluto.app.domain.model.Money
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.ui.components.DualCurrencyAmountView
import com.pluto.app.ui.components.DualCurrencyInlineText
import com.pluto.app.ui.components.dualAmount
import com.pluto.app.ui.components.EmptyState
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.components.PlutoCard
import com.pluto.app.ui.home.CategoryBudgetsDialog
import com.pluto.app.ui.home.DashboardFxStatus
import com.pluto.app.ui.home.DashboardUiState
import com.pluto.app.ui.home.DashboardViewModel
import com.pluto.app.ui.home.SpendingCapsDialog
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.ui.theme.parseCategoryColor
import com.pluto.app.ui.theme.plutoHeading
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
  userSettings: UserSettings,
  dashboardViewModel: DashboardViewModel,
  onNavigateToProfile: () -> Unit,
  onUpdateSpendingCaps: (BigDecimal?, BigDecimal?) -> Unit,
  modifier: Modifier = Modifier
) {
  val uiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
  val fxStatus by dashboardViewModel.fxStatus.collectAsStateWithLifecycle()

  var showCapsDialog by remember { mutableStateOf(false) }
  var showCategoryBudgetsDialog by remember { mutableStateOf(false) }

  if (showCapsDialog) {
    SpendingCapsDialog(
      userSettings = userSettings,
      dashboardViewModel = dashboardViewModel,
      onDismiss = { showCapsDialog = false },
      onSave = { daily, monthly ->
        onUpdateSpendingCaps(daily, monthly)
        showCapsDialog = false
      }
    )
  }

  if (showCategoryBudgetsDialog) {
    CategoryBudgetsDialog(
      userSettings = userSettings,
      dashboardViewModel = dashboardViewModel,
      onDismiss = { showCategoryBudgetsDialog = false },
      onSave = { budgets ->
        dashboardViewModel.updateCategoryBudgets(budgets)
        showCategoryBudgetsDialog = false
      }
    )
  }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("budgets_screen"),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "SPENDING & LIMITS",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "Budgets & Limits",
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
              .testTag("budgets_profile_button")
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
    when (val state = uiState) {
      is DashboardUiState.Loading -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.Center
        ) {
          CircularProgressIndicator(modifier = Modifier.testTag("budgets_loading"))
        }
      }

      is DashboardUiState.Content -> {
        BudgetsContent(
          summary = state.summary,
          userSettings = userSettings,
          fxStatus = fxStatus,
          onOpenCapsDialog = { showCapsDialog = true },
          onOpenCategoryDialog = { showCategoryBudgetsDialog = true },
          modifier = Modifier.padding(innerPadding)
        )
      }

      is DashboardUiState.Empty -> {
        BudgetsContent(
          summary = state.summary,
          userSettings = userSettings,
          fxStatus = fxStatus,
          onOpenCapsDialog = { showCapsDialog = true },
          onOpenCategoryDialog = { showCategoryBudgetsDialog = true },
          modifier = Modifier.padding(innerPadding)
        )
      }

      is DashboardUiState.Error -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .testTag("budgets_error"),
          contentAlignment = Alignment.Center
        ) {
          EmptyState(
            icon = Icons.Rounded.Warning,
            title = "Couldn't load budgets",
            description = state.message,
            actionText = "Retry",
            onActionClick = dashboardViewModel::retry,
            actionTestTag = "budgets_retry_button",
            modifier = Modifier.widthIn(max = 520.dp)
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BudgetsContent(
  summary: DashboardSummary,
  userSettings: UserSettings,
  fxStatus: DashboardFxStatus? = null,
  onOpenCapsDialog: () -> Unit,
  onOpenCategoryDialog: () -> Unit,
  modifier: Modifier = Modifier
) {
  val homeCurrency = userSettings.homeCurrency
  val destCurrency = userSettings.destinationCurrency
  val hasOverallBudget = (summary.monthlySpendingCap != null && summary.monthlySpendingCap > BigDecimal.ZERO)
  val hasDailyCap = (summary.dailySpendingCap != null && summary.dailySpendingCap > BigDecimal.ZERO)

  val totalSpent = dualAmount(summary.totalDestSpending, summary.totalHomeSpending)
  val safeToSpend = dualAmount(summary.safeToSpendTodayDest, summary.safeToSpendTodayHome)

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    val categoryBreakdowns = summary.categoryBreakdowns
    val configuredBudgets = remember(categoryBreakdowns) {
      categoryBreakdowns.filter { it.budgetHome != null && it.budgetHome.amount > BigDecimal.ZERO }
    }

    LazyColumn(
      modifier = Modifier
        .widthIn(max = 840.dp)
        .fillMaxSize()
        .testTag("budgets_list"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp)
    ) {
      if (homeCurrency != destCurrency && fxStatus != null && (fxStatus.isStale || fxStatus.isUnavailable)) {
        item(key = "budgets_fx_status_banner") {
          BudgetsFxStatusBanner(
            fxStatus = fxStatus,
            homeCurrency = homeCurrency,
            destCurrency = destCurrency
          )
          Spacer(modifier = Modifier.height(PlutoSpacing.md))
        }
      }

      item(key = "overall_budget_card") {
        // 1. Overall Trip / Monthly Budget Card
        PlutoCard(
          modifier = Modifier.fillMaxWidth(),
          shape = PlutoShapes.extraLarge,
          testTag = "card_overall_budget"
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
                  modifier = Modifier.size(40.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.Savings,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.size(20.dp)
                    )
                  }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "OVERALL BUDGET CAP",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "Monthly / Cycle Allowance",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
              IconButton(
                onClick = onOpenCapsDialog,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("btn_edit_overall_budget")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = "Edit Overall Budget",
                  tint = MaterialTheme.colorScheme.onSurface
                )
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (hasOverallBudget) {
              val progress = summary.monthlyCapProgress?.coerceIn(0f, 1f) ?: 0f
              val isOver = summary.monthlyCapProgress != null && summary.monthlyCapProgress >= 1f
              val progressColor = when {
                isOver -> MaterialTheme.colorScheme.error
                progress >= 0.8f -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
              }
              val capAmountHome = summary.monthlySpendingCap ?: BigDecimal.ZERO
              val capMoney = Money.of(capAmountHome, homeCurrency)
              val cap = dualAmount(summary.monthlySpendingCapDest, capMoney)
              val remainingDelta = capAmountHome.subtract(summary.totalHomeSpending.amount)
              val isRemainingOver = remainingDelta < BigDecimal.ZERO
              val remainingMoney = Money.of(remainingDelta.abs(), homeCurrency)
              val remainingDestAbs = summary.monthlySpendingCapDest?.let { capDest ->
                summary.totalDestSpending?.let { spent ->
                  Money.of(capDest.amount.subtract(spent.amount).abs(), capDest.currency)
                }
              }
              val remaining = dualAmount(remainingDestAbs, remainingMoney)

              // Distinct Spent vs Budget vs Remaining breakdown
              BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val fontScale = LocalDensity.current.fontScale
                val stackColumns = maxWidth < 340.dp || fontScale >= 1.3f

                val spentBlock: @Composable (Modifier) -> Unit = { m ->
                  Column(modifier = m) {
                    Text(
                      text = "Spent",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DualCurrencyAmountView(
                      primaryAmount = totalSpent.primary,
                      secondaryAmount = totalSpent.secondary,
                      primaryStyle = MaterialTheme.typography.titleLarge,
                      primaryColor = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                      primaryFontWeight = FontWeight.ExtraBold,
                      secondaryStyle = MaterialTheme.typography.bodySmall,
                      secondaryFontWeight = FontWeight.Normal,
                      horizontalAlignment = Alignment.Start
                    )
                  }
                }

                val budgetBlock: @Composable (Modifier, Alignment.Horizontal) -> Unit = { m, align ->
                  Column(modifier = m, horizontalAlignment = align) {
                    Text(
                      text = "Budget Cap",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DualCurrencyAmountView(
                      primaryAmount = cap.primary,
                      secondaryAmount = cap.secondary,
                      primaryStyle = MaterialTheme.typography.titleMedium,
                      primaryColor = MaterialTheme.colorScheme.onSurface,
                      primaryFontWeight = FontWeight.SemiBold,
                      secondaryStyle = MaterialTheme.typography.bodySmall,
                      secondaryFontWeight = FontWeight.Normal,
                      horizontalAlignment = align
                    )
                  }
                }

                if (stackColumns) {
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    spentBlock(Modifier.fillMaxWidth())
                    budgetBlock(Modifier.fillMaxWidth(), Alignment.Start)
                  }
                } else {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                  ) {
                    spentBlock(Modifier.weight(1f))
                    budgetBlock(Modifier.weight(1f), Alignment.End)
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Surface(
                shape = PlutoShapes.medium,
                color = if (isRemainingOver) {
                  MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                },
                border = BorderStroke(
                  1.dp,
                  if (isRemainingOver) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("overall_budget_remaining_banner")
              ) {
                FlowRow(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Text(
                    text = if (isRemainingOver) "Over Budget By" else "Remaining Allowance",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isRemainingOver) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  DualCurrencyInlineText(
                    amount = remaining,
                    primaryStyle = MaterialTheme.typography.titleSmall,
                    primaryFontWeight = FontWeight.Bold,
                    primaryColor = if (isRemainingOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    secondaryStyle = MaterialTheme.typography.bodySmall
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))

              // Progress Bar
              LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(PlutoShapes.small)
                  .testTag("overall_budget_progress"),
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
              )

              Spacer(modifier = Modifier.height(10.dp))

              // Progress & Status pill
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "${(progress * 100).toInt()}% utilized",
                  style = MaterialTheme.typography.labelMedium.merge(PlutoNumericStyle),
                  fontWeight = FontWeight.SemiBold,
                  color = progressColor,
                  modifier = Modifier.align(Alignment.CenterVertically)
                )

                Surface(
                  shape = PlutoShapes.small,
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(
                    1.dp,
                    if (isOver) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
                  ),
                  modifier = Modifier.padding(vertical = 2.dp)
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = if (isOver) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = if (isOver) "CAP EXCEEDED" else "ON TRACK",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 0.4.sp,
                      color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                  }
                }
              }
            } else {
              // High-contrast empty state inside Overall Budget card
              Surface(
                shape = PlutoShapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("overall_budget_empty_container")
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Text(
                    text = "No overall spending cap configured",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                  )
                  Spacer(modifier = Modifier.height(PlutoSpacing.sm))
                  PlutoButton(
                    text = "Set Overall Budget",
                    onClick = onOpenCapsDialog,
                    leadingIcon = Icons.Rounded.Add,
                    testTag = "btn_set_trip_budget"
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(PlutoSpacing.lg))
      }

      item(key = "daily_pace_card") {
        // 2. Daily Safe-to-Spend & Pace Card
        PlutoCard(
          modifier = Modifier.fillMaxWidth(),
          shape = PlutoShapes.extraLarge,
          testTag = "card_daily_pace"
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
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
                      imageVector = Icons.Rounded.Speed,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "DAILY PACING",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "Daily Safe-to-Spend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
              IconButton(
                onClick = onOpenCapsDialog,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("btn_edit_daily_cap")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = "Edit Daily Cap",
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(20.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
              val fontScale = LocalDensity.current.fontScale
              val stackColumns = maxWidth < 340.dp || fontScale >= 1.3f

              val allowanceBlock: @Composable (Modifier) -> Unit = { m ->
                Column(modifier = m) {
                  Text(
                    text = "Safe Allowance (Today)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  DualCurrencyAmountView(
                    primaryAmount = safeToSpend.primary,
                    secondaryAmount = safeToSpend.secondary,
                    primaryStyle = MaterialTheme.typography.titleLarge,
                    primaryColor = if (summary.isWarningActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    primaryFontWeight = FontWeight.Bold,
                    secondaryStyle = MaterialTheme.typography.bodySmall,
                    secondaryFontWeight = FontWeight.Normal,
                    horizontalAlignment = Alignment.Start
                  )
                }
              }

              val dailyTargetBlock: @Composable (Modifier, Alignment.Horizontal) -> Unit = { m, align ->
                Column(modifier = m, horizontalAlignment = align) {
                  Text(
                    text = "Daily Target",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  if (hasDailyCap) {
                    val dailyCapMoney = Money.of(summary.dailySpendingCap ?: BigDecimal.ZERO, homeCurrency)
                    val dailyCap = dualAmount(summary.dailySpendingCapDest, dailyCapMoney)
                    DualCurrencyAmountView(
                      primaryAmount = dailyCap.primary,
                      secondaryAmount = dailyCap.secondary,
                      primaryStyle = MaterialTheme.typography.titleMedium,
                      primaryColor = MaterialTheme.colorScheme.onSurface,
                      primaryFontWeight = FontWeight.SemiBold,
                      secondaryStyle = MaterialTheme.typography.bodySmall,
                      secondaryFontWeight = FontWeight.Normal,
                      horizontalAlignment = align
                    )
                  } else {
                    Text(
                      text = "Unconstrained",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }

              if (stackColumns) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  allowanceBlock(Modifier.fillMaxWidth())
                  dailyTargetBlock(Modifier.fillMaxWidth(), Alignment.Start)
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  allowanceBlock(Modifier.weight(1f))
                  dailyTargetBlock(Modifier.weight(1f), Alignment.End)
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }

      item(key = "category_limits_header") {
        // 3. Category Budgets Header
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Column(modifier = Modifier.padding(end = 12.dp)) {
            Text(
              text = "ENVELOPES",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "Category Limits",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.plutoHeading()
            )
            Text(
              text = "Manage envelopes per category",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          PlutoButton(
            text = "Manage Caps",
            onClick = onOpenCategoryDialog,
            variant = PlutoButtonVariant.OUTLINED,
            leadingIcon = Icons.Rounded.Edit,
            testTag = "btn_manage_category_budgets"
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
      }

      if (configuredBudgets.isNotEmpty()) {
        items(configuredBudgets, key = { it.category.id }) { item ->
          CategoryBudgetRow(item = item, homeCurrency = homeCurrency)
          Spacer(modifier = Modifier.height(10.dp))
        }
      } else {
        item(key = "category_limits_empty") {
          // High-contrast empty category limits container
          PlutoCard(
            shape = PlutoShapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            borderColor = MaterialTheme.colorScheme.outline,
            modifier = Modifier.fillMaxWidth(),
            testTag = "category_limits_empty_container"
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(48.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.Savings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "No category budgets set",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Set individual limits for Food, Transport, Accommodation, Entertainment, and more to stay within your overall budget.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
              )
              Spacer(modifier = Modifier.height(PlutoSpacing.md))
              PlutoButton(
                text = "Set Category Limits",
                onClick = onOpenCategoryDialog,
                testTag = "btn_setup_category_budgets"
              )
            }
          }
        }
      }

      item(key = "budget_smart_tip_card") {
        Spacer(modifier = Modifier.height(PlutoSpacing.xl))

        // 4. Helpful Budgeting Tips / Advisory
        PlutoCard(
          modifier = Modifier.fillMaxWidth(),
          shape = PlutoShapes.large,
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          borderColor = MaterialTheme.colorScheme.outline
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
          ) {
            Icon(
              imageVector = Icons.Rounded.Lightbulb,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier
                .size(22.dp)
                .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Multi-Currency Tip",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "All category and overall budgets are automatically converted to your home currency (${homeCurrency.code}) for consistent ledger accuracy, while accepting inputs in local currency (${destCurrency.code}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@Composable
private fun BudgetsFxStatusBanner(
  fxStatus: DashboardFxStatus,
  homeCurrency: com.pluto.app.domain.model.Currency,
  destCurrency: com.pluto.app.domain.model.Currency,
  modifier: Modifier = Modifier
) {
  val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
  val isUnavailable = fxStatus.isUnavailable
  val containerColor = if (isUnavailable) {
    MaterialTheme.colorScheme.errorContainer
  } else {
    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
  }
  val contentColor = if (isUnavailable) {
    MaterialTheme.colorScheme.onErrorContainer
  } else {
    MaterialTheme.colorScheme.onTertiaryContainer
  }
  val borderColor = if (isUnavailable) {
    MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
  } else {
    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
  }

  val message = if (isUnavailable) {
    "Exchange rate unavailable (${homeCurrency.code} → ${destCurrency.code}). Budget valuations are shown in ${homeCurrency.code} only."
  } else {
    val rateStr = fxStatus.rate?.setScale(4, RoundingMode.HALF_EVEN)?.stripTrailingZeros()?.toPlainString()
    val updatedStr = fxStatus.timestampMillis?.let { dateFormat.format(Date(it)) }
    buildString {
      append("Stale cached FX rate")
      if (rateStr != null) append(" (1 ${homeCurrency.code} = $rateStr ${destCurrency.code})")
      if (updatedStr != null) append(" · Updated $updatedStr")
      append(". Refresh rates when online for accurate ${destCurrency.code} equivalents.")
    }
  }

  Surface(
    shape = PlutoShapes.large,
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier
      .fillMaxWidth()
      .semantics(mergeDescendants = true) {
        contentDescription = message
      }
      .testTag("budgets_fx_status_banner")
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.Top
    ) {
      Icon(
        imageVector = Icons.Rounded.WarningAmber,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier
          .size(20.dp)
          .padding(top = 2.dp)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = if (isUnavailable) "FX Rate Unavailable" else "Stale Exchange Rate",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = contentColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = message,
          style = MaterialTheme.typography.bodySmall,
          color = contentColor
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryBudgetRow(
  item: CategorySpendingSummary,
  homeCurrency: Currency,
  modifier: Modifier = Modifier
) {
  val progress = item.budgetProgress?.coerceIn(0f, 1f) ?: 0f
  val isOver = item.isOverBudget
  val progressColor = when {
    isOver -> MaterialTheme.colorScheme.error
    progress >= 0.8f -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
  }
  val spent = dualAmount(item.totalDestAmount, item.totalHomeAmount)
  val budget = item.budgetHome?.let { budgetHome -> dualAmount(item.budgetDest, budgetHome) }
  val remaining = item.budgetHome?.let { budgetHome ->
    val remainingHomeDelta = budgetHome.amount.subtract(item.totalHomeAmount.amount)
    val remainingHome = Money.of(remainingHomeDelta.abs(), homeCurrency)
    val remainingDest = item.budgetDest?.let { budgetDest ->
      item.totalDestAmount?.let { spentDest ->
        Money.of(budgetDest.amount.subtract(spentDest.amount).abs(), budgetDest.currency)
      }
    }
    dualAmount(remainingDest, remainingHome)
  }
  val isRemainingOver = remaining != null && isOver

  PlutoCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("category_budget_row_${item.category.id}"),
    shape = PlutoShapes.large
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        val catColor = parseCategoryColor(item.category.colorHex)
        Surface(
          shape = CircleShape,
          color = catColor.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.size(36.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = item.category.name.take(1).uppercase(Locale.US),
              fontWeight = FontWeight.Bold,
              color = catColor
            )
          }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.category.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${item.transactionCount} transactions",
            style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Distinct Spent / Budget / Remaining metric columns
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        val stackColumns = maxWidth < 340.dp || fontScale >= 1.3f

        val spentCol: @Composable (Modifier) -> Unit = { m ->
          Column(modifier = m) {
            Text(
              text = "Spent",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            DualCurrencyInlineText(
              amount = spent,
              primaryStyle = MaterialTheme.typography.titleSmall,
              primaryFontWeight = FontWeight.Bold,
              primaryColor = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
              secondaryStyle = MaterialTheme.typography.bodySmall
            )
          }
        }

        val budgetCol: @Composable (Modifier, Alignment.Horizontal) -> Unit = { m, align ->
          Column(modifier = m, horizontalAlignment = align) {
            Text(
              text = "Budget",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (budget != null) {
              DualCurrencyInlineText(
                amount = budget,
                primaryStyle = MaterialTheme.typography.titleSmall,
                primaryFontWeight = FontWeight.SemiBold,
                secondaryStyle = MaterialTheme.typography.bodySmall
              )
            } else {
              Text(
                text = "--",
                style = MaterialTheme.typography.titleSmall.merge(PlutoNumericStyle),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }

        val remainingCol: @Composable (Modifier, Alignment.Horizontal) -> Unit = { m, align ->
          Column(modifier = m, horizontalAlignment = align) {
            Text(
              text = if (isRemainingOver) "Over by" else "Remaining",
              style = MaterialTheme.typography.labelSmall,
              color = if (isRemainingOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (remaining != null) {
              DualCurrencyInlineText(
                amount = remaining,
                primaryStyle = MaterialTheme.typography.titleSmall,
                primaryFontWeight = FontWeight.Bold,
                primaryColor = if (isRemainingOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                secondaryStyle = MaterialTheme.typography.bodySmall
              )
            } else {
              Text(
                text = "--",
                style = MaterialTheme.typography.titleSmall.merge(PlutoNumericStyle),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }

        if (stackColumns) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            spentCol(Modifier.fillMaxWidth())
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            budgetCol(Modifier.fillMaxWidth(), Alignment.Start)
            remainingCol(Modifier.fillMaxWidth(), Alignment.Start)
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            spentCol(Modifier.weight(1f))
            budgetCol(Modifier.weight(1f), Alignment.CenterHorizontally)
            remainingCol(Modifier.weight(1f), Alignment.End)
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(PlutoShapes.extraSmall),
        color = progressColor,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round
      )

      Spacer(modifier = Modifier.height(6.dp))

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        val rawPct = ((item.budgetProgress ?: 0f) * 100).toInt()
        Text(
          text = if (isOver) "Exceeded by ${(rawPct - 100).coerceAtLeast(0)}%" else "$rawPct% of limit spent",
          style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
          color = progressColor,
          fontWeight = FontWeight.SemiBold
        )

        remaining?.let { left ->
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = if (isOver) "0 remaining" else "${left.primary} left",
              style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isOver) {
              left.secondary?.let { secondary ->
                Text(
                  text = "$secondary left",
                  style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
      }
    }
  }
}
