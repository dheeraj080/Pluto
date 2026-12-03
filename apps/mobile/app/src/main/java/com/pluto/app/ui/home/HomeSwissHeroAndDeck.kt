package com.pluto.app.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pluto.app.R
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.CurrencyWallet
import com.pluto.app.domain.model.CycleRunwaySummary
import com.pluto.app.domain.model.DashboardSummary
import com.pluto.app.domain.model.Money
import com.pluto.app.domain.model.PortfolioValuationSummary
import com.pluto.app.domain.model.RunwayPaceStatus
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.domain.model.WalletValuation
import com.pluto.app.ui.components.dualAmount
import com.pluto.app.ui.components.pairedAmount
import com.pluto.app.ui.theme.PlutoMotion
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.ui.theme.PlutoThemeDefaults
import com.pluto.app.ui.theme.plutoHeading
import com.pluto.app.ui.theme.plutoPressableScale
import com.pluto.app.ui.theme.rememberPrefersReducedMotion
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class RunwayRingModel(
  val kickerTitle: String,
  val cycleName: String,
  val daysRemaining: Int,
  val totalDays: Int,
  val elapsedFraction: Float,
  val burnFraction: Float,
  val paceStatus: RunwayPaceStatus,
  val safeDailyPrimary: String,
  val safeDailySecondary: String?,
  val burnRatePrimary: String,
  val burnRateSecondary: String? = null,
  val remainingPrimary: String,
  val remainingSecondary: String? = null,
  val hasBudgetConfigured: Boolean,
  val isCustomCycle: Boolean
)

/**
 * Primary Swiss Finance Hero:
 * Budget Cycle Runway & Dual-Arc Burn Rate Ring.
 *
 * Uses [CycleRunwaySummary] when present, or synthesizes live monthly cycle telemetry
 * from monthly/daily caps and calendar days remaining so the Burn Rate Ring is always informative.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CycleRunwayRingHero(
  summary: DashboardSummary,
  userSettings: UserSettings,
  fxStatus: DashboardFxStatus? = null,
  onEditCycleClick: () -> Unit,
  onOpenCapsDialog: () -> Unit,
  modifier: Modifier = Modifier
) {
  val swiss = PlutoThemeDefaults.swissHomeColors
  val prefersReducedMotion = rememberPrefersReducedMotion()

  val ringModel = remember(summary, userSettings, fxStatus) {
    buildRunwayRingModel(summary = summary, userSettings = userSettings, fxRate = fxStatus?.rate)
  }

  val statusColor = when (ringModel.paceStatus) {
    RunwayPaceStatus.ON_TRACK -> swiss.signalSafe
    RunwayPaceStatus.CAUTION -> swiss.signalCaution
    RunwayPaceStatus.DEFICIT -> swiss.signalDeficit
  }

  val animatedElapsed by animateFloatAsState(
    targetValue = ringModel.elapsedFraction.coerceIn(0f, 1f),
    animationSpec = tween(
      durationMillis = if (prefersReducedMotion) 0 else PlutoMotion.EntranceDurationMs,
      easing = FastOutSlowInEasing
    ),
    label = "runway_elapsed_arc"
  )
  val animatedBurn by animateFloatAsState(
    targetValue = ringModel.burnFraction.coerceIn(0f, 1f),
    animationSpec = tween(
      durationMillis = if (prefersReducedMotion) 0 else PlutoMotion.EntranceDurationMs,
      easing = FastOutSlowInEasing
    ),
    label = "runway_burn_arc"
  )

  val ringSemanticsDescription =
    "${ringModel.kickerTitle}, ${ringModel.cycleName}. ${ringModel.daysRemaining} days left of ${ringModel.totalDays}, ${(ringModel.elapsedFraction * 100).toInt()} percent elapsed."

  Surface(
    shape = PlutoShapes.extraLarge,
    color = swiss.surface,
    border = BorderStroke(1.dp, swiss.hairline),
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    modifier = modifier
      .fillMaxWidth()
      .testTag("home_runway_ring_hero")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(PlutoSpacing.xl),
      verticalArrangement = Arrangement.spacedBy(PlutoSpacing.md)
    ) {
      // Top Kicker + Status Badge + Edit Action
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
          ) {
            Text(
              text = ringModel.kickerTitle,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.sp,
              color = swiss.inkMuted,
              modifier = Modifier
                .plutoHeading()
                .testTag("runway_ring_hero_heading")
            )
            Surface(
              shape = PlutoShapes.extraSmall,
              color = swiss.surfaceElevated,
              border = BorderStroke(1.dp, swiss.hairline)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(statusColor)
                )
                Text(
                  text = ringModel.paceStatus.label.uppercase(Locale.US),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.4.sp,
                  color = swiss.ink,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(PlutoSpacing.xxs))
          Text(
            text = ringModel.cycleName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = swiss.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        IconButton(
          onClick = if (ringModel.isCustomCycle) onEditCycleClick else onOpenCapsDialog,
          modifier = Modifier
            .size(48.dp)
            .minimumInteractiveComponentSize()
            .testTag("runway_ring_edit_button")
        ) {
          Icon(
            imageVector = if (ringModel.isCustomCycle) Icons.Rounded.Edit else Icons.Rounded.Tune,
            contentDescription = if (ringModel.isCustomCycle) "Edit cycle settings" else "Adjust spending caps",
            tint = swiss.ink,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      // Main Split: Dual-Arc Burn Rate Ring + Safe Daily Pace & Metrics
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.xl)
      ) {
        // Dual-Arc Burn Rate Ring
        val largeFontScale = LocalDensity.current.fontScale > 1.5f
        val ringSize = if (largeFontScale) 124.dp else 116.dp
        val ringCenterMaxWidth = if (largeFontScale) 82.dp else 72.dp
        val elapsedPercent = (ringModel.elapsedFraction * 100).toInt()
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(ringSize)
            .semantics(mergeDescendants = true) {
              contentDescription = ringSemanticsDescription
            }
            .testTag("runway_burn_rate_ring")
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            val outerStrokePx = 9.dp.toPx()
            val innerStrokePx = 5.dp.toPx()
            val outerInset = outerStrokePx / 2f
            val innerInset = outerStrokePx + 8.dp.toPx() + innerStrokePx / 2f

            // Outer Track (Cycle Time Elapsed)
            drawArc(
              color = swiss.ringTrack,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = Offset(outerInset, outerInset),
              size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
              style = Stroke(width = outerStrokePx, cap = StrokeCap.Round)
            )
            // Outer Progress (Elapsed Time)
            drawArc(
              color = swiss.ink,
              startAngle = -90f,
              sweepAngle = 360f * animatedElapsed,
              useCenter = false,
              topLeft = Offset(outerInset, outerInset),
              size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
              style = Stroke(width = outerStrokePx, cap = StrokeCap.Round)
            )

            // Inner Track (Burn Rate vs Budget)
            drawArc(
              color = swiss.ringTrack.copy(alpha = 0.7f),
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = Offset(innerInset, innerInset),
              size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
              style = Stroke(width = innerStrokePx, cap = StrokeCap.Round)
            )
            val burnArcColor = if (ringModel.paceStatus == RunwayPaceStatus.ON_TRACK) {
              swiss.inkMuted
            } else {
              statusColor
            }
            drawArc(
              color = burnArcColor,
              startAngle = -90f,
              sweepAngle = 360f * animatedBurn,
              useCenter = false,
              topLeft = Offset(innerInset, innerInset),
              size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
              style = Stroke(width = innerStrokePx, cap = StrokeCap.Round)
            )
          }

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .widthIn(max = ringCenterMaxWidth)
              .padding(horizontal = 2.dp)
          ) {
            Text(
              text = "${ringModel.daysRemaining}d",
              style = MaterialTheme.typography.headlineSmall.merge(PlutoNumericStyle),
              fontWeight = FontWeight.ExtraBold,
              color = swiss.ink,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Clip,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("runway_ring_days_remaining")
            )
            Text(
              text = if (largeFontScale) "$elapsedPercent%\nELAPSED" else "$elapsedPercent% ELAPSED",
              style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
              fontSize = 9.sp,
              lineHeight = 11.sp,
              letterSpacing = 0.2.sp,
              color = swiss.inkMuted,
              maxLines = if (largeFontScale) 2 else 1,
              softWrap = false,
              overflow = TextOverflow.Clip,
              textAlign = TextAlign.Center
            )
          }
        }

        // Right Column: Primary Daily Pace + Hairline Divider + Burn/Remaining
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
        ) {
          Column {
            Text(
              text = stringResource(R.string.home_safe_daily_pace_label),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
              color = swiss.inkMuted
            )
            Spacer(modifier = Modifier.height(PlutoSpacing.xxs))
            Text(
              text = ringModel.safeDailyPrimary,
              style = MaterialTheme.typography.headlineSmall.merge(PlutoNumericStyle),
              fontWeight = FontWeight.Bold,
              color = if (ringModel.paceStatus == RunwayPaceStatus.DEFICIT) swiss.signalDeficit else swiss.ink,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("runway_ring_safe_to_spend_value")
            )
            if (ringModel.safeDailySecondary != null) {
              Text(
                text = ringModel.safeDailySecondary,
                style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
                color = swiss.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          HorizontalDivider(color = swiss.hairline)

          if (ringModel.hasBudgetConfigured) {
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.lg),
              verticalArrangement = Arrangement.spacedBy(PlutoSpacing.xs)
            ) {
              Column {
                Text(
                  text = stringResource(R.string.home_burn_rate_label),
                  style = MaterialTheme.typography.labelSmall,
                  letterSpacing = 0.6.sp,
                  color = swiss.inkMuted
                )
                Text(
                  text = ringModel.burnRatePrimary,
                  style = MaterialTheme.typography.labelLarge.merge(PlutoNumericStyle),
                  fontWeight = FontWeight.Bold,
                  color = swiss.ink,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.testTag("runway_burn_rate_value")
                )
                ringModel.burnRateSecondary?.let { secondary ->
                  Text(
                    text = secondary,
                    style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                    color = swiss.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
              Column {
                Text(
                  text = stringResource(R.string.home_remaining_label),
                  style = MaterialTheme.typography.labelSmall,
                  letterSpacing = 0.6.sp,
                  color = swiss.inkMuted
                )
                Text(
                  text = ringModel.remainingPrimary,
                  style = MaterialTheme.typography.labelLarge.merge(PlutoNumericStyle),
                  fontWeight = FontWeight.Bold,
                  color = swiss.ink,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.testTag("runway_remaining_value")
                )
                ringModel.remainingSecondary?.let { secondary ->
                  Text(
                    text = secondary,
                    style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                    color = swiss.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          } else {
            val ctaInteraction = remember { MutableInteractionSource() }
            Surface(
              shape = PlutoShapes.medium,
              color = swiss.surfaceElevated,
              border = BorderStroke(1.dp, swiss.hairlineStrong.copy(alpha = 0.3f)),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .minimumInteractiveComponentSize()
                .plutoPressableScale(
                  enabled = true,
                  pressedScale = PlutoMotion.PressScale,
                  interactionSource = ctaInteraction
                )
                .clip(PlutoShapes.medium)
                .clickable(
                  interactionSource = ctaInteraction,
                  indication = androidx.compose.material3.ripple(),
                  role = Role.Button,
                  onClick = if (ringModel.isCustomCycle) onEditCycleClick else onOpenCapsDialog
                )
                .testTag("runway_configure_cta")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = PlutoSpacing.md, vertical = PlutoSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.xs)
              ) {
                Text(
                  text = stringResource(R.string.home_set_cycle_cta),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = swiss.ink
                )
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = swiss.ink,
                  modifier = Modifier.size(14.dp)
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun buildRunwayRingModel(
  summary: DashboardSummary,
  userSettings: UserSettings,
  fxRate: BigDecimal?
): RunwayRingModel {
  val custom = summary.cycleRunwaySummary
  val homeCurrency = userSettings.homeCurrency
  val destCurrency = userSettings.destinationCurrency

  if (custom != null) {
    val discretionaryTotal = (custom.totalBudgetHome.amount - custom.committedFixedHome.amount)
      .coerceAtLeast(BigDecimal("0.01"))
    val burnFraction = custom.cycleSpentHome.amount
      .divide(discretionaryTotal, 4, RoundingMode.HALF_EVEN)
      .toFloat()
      .coerceIn(0f, 1f)
    val primaryDaily = dualAmount(custom.dailyRunwaySafeToSpendDest, custom.dailyRunwaySafeToSpendHome)
    val secondaryDaily = primaryDaily.secondary?.let { "$it / day" }
    val burnDaily = dualAmount(custom.actualDailyAverageDest, custom.actualDailyAverageHome)
    val remainingDaily = dualAmount(custom.remainingDiscretionaryDest, custom.remainingDiscretionaryHome)

    return RunwayRingModel(
      kickerTitle = "CYCLE RUNWAY",
      cycleName = custom.cycleName,
      daysRemaining = custom.daysRemaining.coerceAtLeast(0),
      totalDays = custom.totalDays.coerceAtLeast(1),
      elapsedFraction = (custom.percentPassed / 100f).coerceIn(0f, 1f),
      burnFraction = burnFraction,
      paceStatus = custom.paceStatus,
      safeDailyPrimary = "${primaryDaily.primary} / day",
      safeDailySecondary = secondaryDaily,
      burnRatePrimary = "${burnDaily.primary}/d",
      burnRateSecondary = burnDaily.secondary?.let { "$it/d" },
      remainingPrimary = remainingDaily.primary,
      remainingSecondary = remainingDaily.secondary,
      hasBudgetConfigured = true,
      isCustomCycle = true
    )
  }

  // Monthly Calendar Fallback so the Burn Rate Ring always displays live telemetry
  val cal = Calendar.getInstance()
  val totalDaysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
  val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceIn(1, totalDaysInMonth)
  val daysRemaining = (totalDaysInMonth - dayOfMonth + 1).coerceAtLeast(1)
  val elapsedFraction = dayOfMonth.toFloat() / totalDaysInMonth.toFloat()

  val monthlyCapHome = userSettings.monthlySpendingCap
    ?: userSettings.dailySpendingCap?.multiply(BigDecimal(totalDaysInMonth))

  val spentMonthHome = summary.monthHomeSpending.amount
  val actualDailyHome = spentMonthHome.divide(BigDecimal(dayOfMonth), homeCurrency.decimalPlaces, RoundingMode.HALF_EVEN)

  if (monthlyCapHome != null && monthlyCapHome > BigDecimal.ZERO) {
    val remainingHome = monthlyCapHome - spentMonthHome
    val safeDailyHome = remainingHome.divide(BigDecimal(daysRemaining), homeCurrency.decimalPlaces, RoundingMode.HALF_EVEN)
    val burnFraction = spentMonthHome.divide(monthlyCapHome, 4, RoundingMode.HALF_EVEN).toFloat().coerceIn(0f, 1f)

    val paceStatus = when {
      remainingHome < BigDecimal.ZERO -> RunwayPaceStatus.DEFICIT
      burnFraction > (elapsedFraction + 0.12f) -> RunwayPaceStatus.CAUTION
      else -> RunwayPaceStatus.ON_TRACK
    }

    val safeDailyMoneyHome = Money.of(safeDailyHome, homeCurrency)
    val burnMoneyHome = Money.of(actualDailyHome, homeCurrency)
    val remainingMoneyHome = Money.of(remainingHome, homeCurrency)

    val effectiveRate = fxRate?.takeIf { it > BigDecimal.ZERO }
    val safeDailyDisplay = if (homeCurrency != destCurrency && effectiveRate != null) {
      Money.of(safeDailyHome.multiply(effectiveRate), destCurrency)
    } else {
      safeDailyMoneyHome
    }
    val burnDisplay = if (homeCurrency != destCurrency && effectiveRate != null) {
      Money.of(actualDailyHome.multiply(effectiveRate), destCurrency)
    } else {
      burnMoneyHome
    }
    val remainingDisplay = summary.monthlySpendingCapDest?.let { capDest ->
      val spentDest = summary.monthDestSpending?.amount ?: BigDecimal.ZERO
      Money.of(capDest.amount - spentDest, destCurrency)
    } ?: if (homeCurrency != destCurrency && effectiveRate != null) {
      Money.of(remainingHome.multiply(effectiveRate), destCurrency)
    } else {
      remainingMoneyHome
    }

    val safeDailyPair = pairedAmount(safeDailyDisplay, safeDailyMoneyHome)
    val burnPair = pairedAmount(burnDisplay, burnMoneyHome)
    val remainingPair = pairedAmount(remainingDisplay, remainingMoneyHome)

    val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    return RunwayRingModel(
      kickerTitle = "MONTHLY CYCLE",
      cycleName = monthFormat.format(cal.time),
      daysRemaining = daysRemaining,
      totalDays = totalDaysInMonth,
      elapsedFraction = elapsedFraction,
      burnFraction = burnFraction,
      paceStatus = paceStatus,
      safeDailyPrimary = "${safeDailyPair.primary} / day",
      safeDailySecondary = safeDailyPair.secondary?.let { "$it / day" },
      burnRatePrimary = "${burnPair.primary}/d",
      burnRateSecondary = burnPair.secondary?.let { "$it/d" },
      remainingPrimary = remainingPair.primary,
      remainingSecondary = remainingPair.secondary,
      hasBudgetConfigured = true,
      isCustomCycle = false
    )
  }

  val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
  val dailyAvgFallback = dualAmount(summary.thirtyDayDailyAvgDest, summary.thirtyDayDailyAvgHome)
  val fallbackPace = if (summary.isDailyBudgetExceeded) {
    RunwayPaceStatus.DEFICIT
  } else if (summary.isDailyBudgetCautious) {
    RunwayPaceStatus.CAUTION
  } else {
    RunwayPaceStatus.ON_TRACK
  }

  return RunwayRingModel(
    kickerTitle = "MONTHLY CYCLE",
    cycleName = monthFormat.format(cal.time),
    daysRemaining = daysRemaining,
    totalDays = totalDaysInMonth,
    elapsedFraction = elapsedFraction,
    burnFraction = if (summary.monthHomeSpending.amount > BigDecimal.ZERO) elapsedFraction.coerceAtMost(0.5f) else 0f,
    paceStatus = fallbackPace,
    safeDailyPrimary = "${dailyAvgFallback.primary} avg/d",
    safeDailySecondary = dailyAvgFallback.secondary?.let { "$it avg/d" } ?: "Set a monthly or cycle cap",
    burnRatePrimary = "${dailyAvgFallback.primary}/d",
    burnRateSecondary = dailyAvgFallback.secondary?.let { "$it/d" },
    remainingPrimary = "—",
    hasBudgetConfigured = false,
    isCustomCycle = false
  )
}

private sealed interface WalletDeckItem {
  data class Account(
    val id: String,
    val badge: String,
    val currency: Currency,
    val formattedBalance: String,
    val secondaryLine: String,
    val portfolioSharePct: String?,
    val isPrimaryInverse: Boolean
  ) : WalletDeckItem

  data object AddAccountPrompt : WalletDeckItem
}

/**
 * Swipeable Swiss Monochrome Wallet Deck powered by [HorizontalPager].
 * Page 0 showcases the active destination/local wallet in stark inverse monochrome;
 * subsequent pages display Home Reserve and additional currency wallets in hairline-outlined cards.
 */
@Composable
fun SwipeableWalletDeck(
  portfolioValuation: PortfolioValuationSummary?,
  userSettings: UserSettings,
  wallets: List<CurrencyWallet> = emptyList(),
  fxStatus: DashboardFxStatus? = null,
  onNavigateToWallets: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val swiss = PlutoThemeDefaults.swissHomeColors
  val prefersReducedMotion = rememberPrefersReducedMotion()
  val homeCurrency = userSettings.homeCurrency
  val destCurrency = userSettings.destinationCurrency

  val deckItems = remember(wallets, portfolioValuation, homeCurrency, destCurrency) {
    buildWalletDeckItems(
      wallets = wallets,
      portfolioValuation = portfolioValuation,
      homeCurrency = homeCurrency,
      destCurrency = destCurrency
    )
  }

  val pagerState = rememberPagerState(pageCount = { deckItems.size.coerceAtLeast(1) })

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("swipeable_wallet_deck"),
    verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
  ) {
    // Deck Section Header + Manage All Pill
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
      ) {
        Text(
          text = stringResource(R.string.home_wallets_heading),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.sp,
          color = swiss.inkMuted,
          modifier = Modifier.plutoHeading()
        )
        Surface(
          shape = PlutoShapes.extraSmall,
          color = swiss.surfaceElevated
        ) {
          Text(
            text = "${wallets.size.coerceAtLeast(1)}",
            style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
            fontWeight = FontWeight.Bold,
            color = swiss.ink,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
      }

      val manageInteraction = remember { MutableInteractionSource() }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .minimumInteractiveComponentSize()
          .plutoPressableScale(
            enabled = true,
            pressedScale = PlutoMotion.PressScale,
            interactionSource = manageInteraction
          )
          .clip(PlutoShapes.medium)
          .clickable(
            interactionSource = manageInteraction,
            indication = androidx.compose.material3.ripple(),
            role = Role.Button,
            onClick = onNavigateToWallets
          )
          .padding(horizontal = PlutoSpacing.sm, vertical = PlutoSpacing.xs)
          .testTag("stacked_card_adjust_budget_button")
      ) {
        Icon(
          imageVector = Icons.Rounded.AccountBalanceWallet,
          contentDescription = null,
          tint = swiss.ink,
          modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.home_manage_wallets),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = swiss.ink
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          tint = swiss.ink,
          modifier = Modifier.size(14.dp)
        )
      }
    }

    // Horizontal Swipeable Deck
    HorizontalPager(
      state = pagerState,
      pageSpacing = PlutoSpacing.md,
      contentPadding = PaddingValues(end = if (deckItems.size > 1) PlutoSpacing.xxl else 0.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("wallet_deck_pager")
    ) { pageIndex ->
      when (val item = deckItems[pageIndex]) {
        is WalletDeckItem.Account -> {
          WalletDeckAccountCard(
            item = item,
            homeCurrency = homeCurrency,
            destinationCurrency = destCurrency,
            fxStatus = if (item.isPrimaryInverse) fxStatus else null,
            onClick = onNavigateToWallets
          )
        }
        is WalletDeckItem.AddAccountPrompt -> {
          WalletDeckAddAccountCard(onClick = onNavigateToWallets)
        }
      }
    }

    // Swiss Geometric Dash Indicators
    if (deckItems.size > 1) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("wallet_deck_indicators"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        repeat(deckItems.size) { index ->
          val isSelected = pagerState.currentPage == index
          val barWidth by animateDpAsState(
            targetValue = if (isSelected) 22.dp else 7.dp,
            animationSpec = tween(
              durationMillis = if (prefersReducedMotion) 0 else PlutoMotion.StateDurationMs,
              easing = FastOutSlowInEasing
            ),
            label = "wallet_deck_indicator_width"
          )
          Box(
            modifier = Modifier
              .padding(horizontal = 3.dp)
              .width(barWidth)
              .height(3.dp)
              .clip(PlutoShapes.extraSmall)
              .background(if (isSelected) swiss.ink else swiss.hairlineStrong.copy(alpha = 0.35f))
          )
        }
      }
    }
  }
}

@Composable
private fun WalletDeckAccountCard(
  item: WalletDeckItem.Account,
  homeCurrency: Currency,
  destinationCurrency: Currency,
  fxStatus: DashboardFxStatus?,
  onClick: () -> Unit
) {
  val swiss = PlutoThemeDefaults.swissHomeColors
  val containerColor = if (item.isPrimaryInverse) swiss.ink else swiss.surface
  val contentColor = if (item.isPrimaryInverse) swiss.onInk else swiss.ink
  val mutedColor = if (item.isPrimaryInverse) swiss.onInk.copy(alpha = 0.72f) else swiss.inkMuted
  val borderColor = if (item.isPrimaryInverse) swiss.ink else swiss.hairlineStrong.copy(alpha = 0.45f)
  val interactionSource = remember { MutableInteractionSource() }

  Surface(
    shape = PlutoShapes.extraLarge,
    color = containerColor,
    contentColor = contentColor,
    border = BorderStroke(1.dp, borderColor),
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 164.dp)
      .plutoPressableScale(
        enabled = true,
        pressedScale = PlutoMotion.CardPressScale,
        interactionSource = interactionSource
      )
      .clip(PlutoShapes.extraLarge)
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        role = Role.Button,
        onClick = onClick
      )
      .testTag("wallet_deck_card_${item.currency.code.lowercase(Locale.US)}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(PlutoSpacing.xl),
      verticalArrangement = Arrangement.spacedBy(PlutoSpacing.md)
    ) {
      // Top Row: Role Badge + Currency ISO Pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Box(
            modifier = Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(contentColor)
          )
          Text(
            text = item.badge,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = mutedColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Surface(
          shape = PlutoShapes.small,
          color = contentColor.copy(alpha = if (item.isPrimaryInverse) 0.14f else 0.08f),
          border = BorderStroke(1.dp, contentColor.copy(alpha = 0.18f))
        ) {
          Text(
            text = "${item.currency.flagEmoji} ${item.currency.code}",
            style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      // Main Tabular Balance + Portfolio Equivalent
      Column(verticalArrangement = Arrangement.spacedBy(PlutoSpacing.xxs)) {
        Text(
          text = item.formattedBalance,
          style = MaterialTheme.typography.displaySmall.merge(PlutoNumericStyle),
          fontWeight = FontWeight.Bold,
          color = contentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = if (item.isPrimaryInverse) {
            Modifier.testTag("hero_travel_balance_amount")
          } else {
            Modifier
          }
        )
        Text(
          text = item.secondaryLine,
          style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
          color = mutedColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      // Footer: FX Status Badge (on Active Local card) OR Share Pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (homeCurrency != destinationCurrency && fxStatus != null) {
          val timeFormat = remember { SimpleDateFormat("d MMM HH:mm", Locale.getDefault()) }
          val isAlert = fxStatus.isUnavailable || fxStatus.isStale
          val fxBadgeBg = when {
            fxStatus.isUnavailable -> swiss.signalDeficit.copy(alpha = 0.16f)
            fxStatus.isStale -> swiss.signalCaution.copy(alpha = 0.18f)
            else -> contentColor.copy(alpha = 0.12f)
          }
          val fxBadgeFg = when {
            fxStatus.isUnavailable -> if (item.isPrimaryInverse) swiss.onInk else swiss.signalDeficit
            fxStatus.isStale -> if (item.isPrimaryInverse) swiss.onInk else swiss.signalCaution
            else -> contentColor
          }
          val fxLabel = when {
            fxStatus.isUnavailable -> "FX rate unavailable (${homeCurrency.code} → ${destinationCurrency.code})"
            fxStatus.isStale -> {
              val formattedRate = fxStatus.rate?.setScale(4, RoundingMode.HALF_EVEN)?.stripTrailingZeros()?.toPlainString()
              val updatedAt = fxStatus.timestampMillis?.let { timeFormat.format(Date(it)) }
              buildString {
                append("Cached rate")
                if (formattedRate != null) append(" · 1 ${homeCurrency.code} = $formattedRate ${destinationCurrency.code}")
                if (updatedAt != null) append(" ($updatedAt)")
              }
            }
            else -> {
              val isManualRate = fxStatus.source?.startsWith("manual") == true
              val formattedRate = fxStatus.rate?.setScale(4, RoundingMode.HALF_EVEN)?.stripTrailingZeros()?.toPlainString()
              buildString {
                if (isManualRate) append("Custom FX") else append("FX live")
                if (formattedRate != null) append(" · 1 ${homeCurrency.code} = $formattedRate ${destinationCurrency.code}")
              }
            }
          }

          Surface(
            shape = PlutoShapes.small,
            color = fxBadgeBg,
            modifier = Modifier.testTag("home_fx_status_chip")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              if (isAlert) {
                Icon(
                  imageVector = Icons.Rounded.Warning,
                  contentDescription = null,
                  tint = fxBadgeFg,
                  modifier = Modifier.size(12.dp)
                )
              }
              Text(
                text = fxLabel,
                style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                color = fxBadgeFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        } else {
          Text(
            text = item.currency.name,
            style = MaterialTheme.typography.labelSmall,
            color = mutedColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        if (item.portfolioSharePct != null) {
          Text(
            text = "${item.portfolioSharePct}% share",
            style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
            fontWeight = FontWeight.SemiBold,
            color = mutedColor
          )
        }
      }
    }
  }
}

@Composable
private fun WalletDeckAddAccountCard(
  onClick: () -> Unit
) {
  val swiss = PlutoThemeDefaults.swissHomeColors
  val interactionSource = remember { MutableInteractionSource() }
  Surface(
    shape = PlutoShapes.extraLarge,
    color = swiss.surface,
    border = BorderStroke(1.dp, swiss.hairline),
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 164.dp)
      .plutoPressableScale(
        enabled = true,
        pressedScale = PlutoMotion.CardPressScale,
        interactionSource = interactionSource
      )
      .clip(PlutoShapes.extraLarge)
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        role = Role.Button,
        onClick = onClick
      )
      .testTag("wallet_deck_add_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(PlutoSpacing.xl),
      verticalArrangement = Arrangement.Center
    ) {
      Surface(
        shape = CircleShape,
        color = swiss.surfaceElevated,
        modifier = Modifier.size(36.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = swiss.ink,
            modifier = Modifier.size(20.dp)
          )
        }
      }
      Spacer(modifier = Modifier.height(PlutoSpacing.md))
      Text(
        text = stringResource(R.string.home_open_wallet_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = swiss.ink
      )
      Spacer(modifier = Modifier.height(PlutoSpacing.xxs))
      Text(
        text = stringResource(R.string.home_open_wallet_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = swiss.inkMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

private fun buildWalletDeckItems(
  wallets: List<CurrencyWallet>,
  portfolioValuation: PortfolioValuationSummary?,
  homeCurrency: Currency,
  destCurrency: Currency
): List<WalletDeckItem> {
  val valuationsByWalletId = portfolioValuation?.walletValuations
    ?.associateBy { it.wallet.id }
    .orEmpty()

  val activeLocalWallet = wallets.find { it.currency.code.equals(destCurrency.code, ignoreCase = true) }
    ?: wallets.firstOrNull { !it.currency.code.equals(homeCurrency.code, ignoreCase = true) }
    ?: wallets.firstOrNull()

  val homeReserveWallet = wallets.find {
    it.currency.code.equals(homeCurrency.code, ignoreCase = true) && it.id != activeLocalWallet?.id
  } ?: wallets.firstOrNull { it.id != activeLocalWallet?.id }

  val items = mutableListOf<WalletDeckItem>()

  // Card 0: Primary Active Local Wallet (Inverse Monochrome)
  val activeCurrency = activeLocalWallet?.currency ?: destCurrency
  val activeFormatted = activeLocalWallet?.balance?.format() ?: "${activeCurrency.symbol}0.00"
  val activeValuation = activeLocalWallet?.let { valuationsByWalletId[it.id] }
  val activePair = activeLocalWallet?.let { wallet ->
    pairedAmount(wallet.balance, (activeValuation as? WalletValuation.Valued)?.homeValue)
  }
  val activeSecondary = when {
    activePair?.secondary != null -> activePair.secondary
    portfolioValuation != null ->
      "Portfolio Total: ${dualAmount(portfolioValuation.totalValuedDestAmount, portfolioValuation.totalValuedHomeAmount).compactLabel()}"
    else -> "Local Currency: ${activeCurrency.name}"
  }
  val activeShare = (activeValuation as? WalletValuation.Valued)?.compositionPercentage?.toPlainString()

  items += WalletDeckItem.Account(
    id = activeLocalWallet?.id ?: "placeholder_local",
    badge = "ACTIVE LOCAL",
    currency = activeCurrency,
    formattedBalance = activeFormatted,
    secondaryLine = activeSecondary,
    portfolioSharePct = activeShare,
    isPrimaryInverse = true
  )

  // Card 1: Home Reserve Wallet (if present or distinct)
  if (homeReserveWallet != null) {
    val valInfo = valuationsByWalletId[homeReserveWallet.id]
    val secondary = when (valInfo) {
      is WalletValuation.Valued ->
        pairedAmount(homeReserveWallet.balance, valInfo.homeValue).secondary ?: homeReserveWallet.currency.name
      is WalletValuation.Unavailable -> "FX rate unavailable"
      null -> homeReserveWallet.currency.name
    }
    items += WalletDeckItem.Account(
      id = homeReserveWallet.id,
      badge = if (homeReserveWallet.currency == homeCurrency) "HOME RESERVE" else "CURRENCY ACCOUNT",
      currency = homeReserveWallet.currency,
      formattedBalance = homeReserveWallet.balance.format(),
      secondaryLine = secondary,
      portfolioSharePct = (valInfo as? WalletValuation.Valued)?.compositionPercentage?.toPlainString(),
      isPrimaryInverse = false
    )
  } else if (homeCurrency != destCurrency) {
    items += WalletDeckItem.Account(
      id = "placeholder_home",
      badge = "HOME RESERVE",
      currency = homeCurrency,
      formattedBalance = "${homeCurrency.symbol}0.00",
      secondaryLine = "Home Reference · ${homeCurrency.name}",
      portfolioSharePct = null,
      isPrimaryInverse = false
    )
  }

  // Remaining currency wallets
  val includedIds = setOfNotNull(activeLocalWallet?.id, homeReserveWallet?.id)
  wallets.filter { it.id !in includedIds }.forEach { wallet ->
    val valInfo = valuationsByWalletId[wallet.id]
    val secondary = when (valInfo) {
      is WalletValuation.Valued ->
        pairedAmount(wallet.balance, valInfo.homeValue).secondary ?: wallet.currency.name
      is WalletValuation.Unavailable -> "FX rate unavailable"
      null -> wallet.currency.name
    }
    items += WalletDeckItem.Account(
      id = wallet.id,
      badge = "CURRENCY ACCOUNT",
      currency = wallet.currency,
      formattedBalance = wallet.balance.format(),
      secondaryLine = secondary,
      portfolioSharePct = (valInfo as? WalletValuation.Valued)?.compositionPercentage?.toPlainString(),
      isPrimaryInverse = false
    )
  }

  if (wallets.size < 2) {
    items += WalletDeckItem.AddAccountPrompt
  }

  return items
}
