package com.pluto.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pluto.app.domain.model.CategorySpendingSummary
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.Money
import com.pluto.app.ui.theme.PlutoMotion
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.parseCategoryColor
import com.pluto.app.ui.theme.plutoHeading
import com.pluto.app.ui.theme.rememberPrefersReducedMotion
import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

internal data class DonutSliceGeometry(
  val summary: CategorySpendingSummary,
  val startAngleDeg: Float,
  val sweepAngleDeg: Float
) {
  val endAngleDeg: Float
    get() = startAngleDeg + sweepAngleDeg
}

internal fun computeDonutSliceGeometries(
  summaries: List<CategorySpendingSummary>
): List<DonutSliceGeometry> {
  if (summaries.isEmpty()) return emptyList()
  val totalPct = summaries.sumOf { it.percentageOfTotal.toDouble().coerceAtLeast(0.0) }
  if (totalPct <= 0.0) return emptyList()

  val rawSweeps = summaries.map { item ->
    ((item.percentageOfTotal.toDouble().coerceAtLeast(0.0) / totalPct) * 360.0).toFloat()
  }
  val minSliceSweep = if (summaries.size == 1) 360f else 4f
  val coercedSweeps = rawSweeps.map { it.coerceAtLeast(minSliceSweep) }
  val coercedTotal = coercedSweeps.sum().coerceAtLeast(1f)
  val scale = 360f / coercedTotal

  var cursor = 0f
  return summaries.mapIndexed { idx, summary ->
    val sweep = if (idx == summaries.lastIndex) {
      (360f - cursor).coerceAtLeast(0f)
    } else {
      coercedSweeps[idx] * scale
    }
    val slice = DonutSliceGeometry(
      summary = summary,
      startAngleDeg = cursor,
      sweepAngleDeg = sweep
    )
    cursor += sweep
    slice
  }
}

/**
 * Modern Compose-based Data Visualization for Category Spending Breakdown & High-Cost Area Identification.
 * Features:
 * 1. Interactive multi-segment Canvas Donut Chart with accurate polar-angle slice hit-testing.
 * 2. High-Cost Area Detection Banner flagging disproportionate category expenses (>=20%).
 * 3. Comparative ranked horizontal bars for easy visual scanning and TalkBack inspection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryBreakdownChart(
  categorySummaries: List<CategorySpendingSummary>,
  homeCurrency: Currency,
  totalHomeSpending: Money,
  totalDestSpending: Money? = null,
  modifier: Modifier = Modifier
) {
  var selectedCategory by remember(categorySummaries) {
    mutableStateOf<CategorySpendingSummary?>(null)
  }

  val sortedSummaries = remember(categorySummaries) {
    categorySummaries.sortedByDescending { it.totalHomeAmount.amount }
  }
  val slices = remember(sortedSummaries) {
    computeDonutSliceGeometries(sortedSummaries)
  }
  val total = dualAmount(totalDestSpending, totalHomeSpending)

  val highestCostCategory = sortedSummaries.firstOrNull()
  val isHighConcentration = highestCostCategory != null &&
    highestCostCategory.percentageOfTotal >= BigDecimal("20.0") &&
    totalHomeSpending.amount > BigDecimal.ZERO

  val chartAccessibilityDescription = remember(sortedSummaries, total, selectedCategory) {
    if (sortedSummaries.isEmpty() || totalHomeSpending.amount <= BigDecimal.ZERO) {
      "Category spending breakdown chart, no expenses recorded in this period."
    } else {
      val breakdownText = sortedSummaries.joinToString(separator = ", ") {
        val amount = dualAmount(it.totalDestAmount, it.totalHomeAmount)
        "${it.category.name} ${it.percentageOfTotal}% (${amount.spokenText()})"
      }
      val activeText = selectedCategory?.let {
        val amount = dualAmount(it.totalDestAmount, it.totalHomeAmount)
        " Currently inspecting ${it.category.name}: ${amount.spokenText()}."
      }.orEmpty()
      "Category spending breakdown donut chart. Total spent ${total.spokenText()}. $breakdownText.$activeText"
    }
  }

  PlutoCard(
    modifier = modifier.fillMaxWidth(),
    shape = PlutoShapes.extraLarge,
    testTag = "category_breakdown_chart_card"
  ) {
    Column(
      modifier = Modifier
        .padding(18.dp)
        .animateContentSize()
    ) {
      // Header
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(end = 8.dp)
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.size(34.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.PieChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
              )
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "CATEGORY BREAKDOWN",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "Category Breakdown",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.plutoHeading()
            )
          }
        }

        if (sortedSummaries.isNotEmpty()) {
          Surface(
            shape = PlutoShapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
          ) {
            Text(
              text = "${sortedSummaries.size} Categories",
              style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      if (sortedSummaries.isEmpty() || totalHomeSpending.amount <= BigDecimal.ZERO) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), PlutoShapes.large),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "No expenses recorded in this period",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
          )
        }
      } else {
        // 1. Interactive Donut Chart with Center Data Callout
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .semantics {
              contentDescription = chartAccessibilityDescription
              if (selectedCategory != null) {
                stateDescription = "Selected ${selectedCategory!!.category.name}"
              }
            },
          contentAlignment = Alignment.Center
        ) {
          DonutChartCanvas(
            slices = slices,
            selectedCategory = selectedCategory,
            onCategoryTapped = { tapped ->
              selectedCategory = if (selectedCategory?.category?.id == tapped.category.id) null else tapped
            },
            onClearSelection = { selectedCategory = null },
            modifier = Modifier
              .size(204.dp)
              .testTag("donut_chart_canvas")
          )

          // Center Hole Info Display (center tap handled cleanly by DonutChartCanvas polar hit-test)
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .width(120.dp)
              .padding(horizontal = 6.dp)
              .testTag("donut_center_callout")
          ) {
            if (selectedCategory != null) {
              Text(
                text = selectedCategory!!.category.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = parseCategoryColor(selectedCategory!!.category.colorHex),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = dualAmount(selectedCategory!!.totalDestAmount, selectedCategory!!.totalHomeAmount).primary,
                style = MaterialTheme.typography.titleMedium.merge(PlutoNumericStyle),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              dualAmount(selectedCategory!!.totalDestAmount, selectedCategory!!.totalHomeAmount).secondary?.let { secondary ->
                Text(
                  text = secondary,
                  style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Text(
                text = "${selectedCategory!!.percentageOfTotal}% of total",
                style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
              )
            } else {
              Text(
                text = "TOTAL SPENT",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = total.primary,
                style = MaterialTheme.typography.titleLarge.merge(PlutoNumericStyle),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              total.secondary?.let { secondary ->
                Text(
                  text = secondary,
                  style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Text(
                text = "Tap slice or bar",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. High-Cost Area Alert Callout
        highestCostCategory?.takeIf { isHighConcentration }?.let { highCat ->
          Surface(
            shape = PlutoShapes.large,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("high_cost_area_alert")
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.Top
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier
                  .size(20.dp)
                  .padding(top = 1.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                FlowRow(
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Text(
                    text = "High-Cost Area: ${highCat.category.name}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.CenterVertically)
                  )
                  Surface(
                    shape = PlutoShapes.small,
                    color = MaterialTheme.colorScheme.error
                  ) {
                    Text(
                      text = "${highCat.percentageOfTotal}%",
                      style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onError,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${highCat.category.name} represents ${highCat.percentageOfTotal}% (${dualAmount(highCat.totalDestAmount, highCat.totalHomeAmount).compactLabel()}) of all expenses. Review recent transactions to keep spending balanced.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  lineHeight = 17.sp
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
        }

        // 3. Ranked Expenditure Progress Bars
        Text(
          text = "RANKED BY EXPENDITURE",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        val maxAmount = sortedSummaries.maxOfOrNull { it.totalHomeAmount.amount } ?: BigDecimal.ONE

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          sortedSummaries.forEachIndexed { index, summaryItem ->
            val isSelected = selectedCategory?.category?.id == summaryItem.category.id
            val isHighCost = summaryItem.percentageOfTotal >= BigDecimal("20.0")

            RankedCategoryBarRow(
              rank = index + 1,
              item = summaryItem,
              maxAmount = maxAmount,
              isSelected = isSelected,
              isHighCost = isHighCost,
              onClick = {
                selectedCategory = if (isSelected) null else summaryItem
              }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DonutChartCanvas(
  slices: List<DonutSliceGeometry>,
  selectedCategory: CategorySpendingSummary?,
  onCategoryTapped: (CategorySpendingSummary) -> Unit,
  onClearSelection: () -> Unit,
  modifier: Modifier = Modifier
) {
  val strokeWidthPx = 32f

  Canvas(
    modifier = modifier.pointerInput(slices) {
      detectTapGestures { offset ->
        val canvasSize = size.width.coerceAtMost(size.height).toFloat()
        val radius = (canvasSize - strokeWidthPx) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val dx = offset.x - center.x
        val dy = offset.y - center.y
        val dist = hypot(dx, dy)

        val innerHoleRadius = (radius - strokeWidthPx / 2f - 16f).coerceAtLeast(0f)
        val outerRingRadius = radius + strokeWidthPx / 2f + 24f

        if (dist < innerHoleRadius) {
          onClearSelection()
        } else if (dist <= outerRingRadius && slices.isNotEmpty()) {
          // Convert atan2 angle (0 = 3 o'clock) to clockwise offset from 12 o'clock (-90 deg)
          val angleDeg = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + 90f + 360f) % 360f
          val matched = slices.firstOrNull { angleDeg >= it.startAngleDeg && angleDeg < it.endAngleDeg }
            ?: slices.last()
          onCategoryTapped(matched.summary)
        }
      }
    }
  ) {
    val canvasSize = size.minDimension
    val radius = (canvasSize - strokeWidthPx) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    val gap = if (slices.size > 1) 2.5f else 0f

    slices.forEach { slice ->
      val cat = slice.summary
      val effectiveSweep = (slice.sweepAngleDeg - gap).coerceAtLeast(1f)
      val isSelected = selectedCategory?.category?.id == cat.category.id
      val catColor = parseCategoryColor(cat.category.colorHex)

      drawArc(
        color = if (selectedCategory == null || isSelected) catColor else catColor.copy(alpha = 0.3f),
        startAngle = -90f + slice.startAngleDeg + (gap / 2f),
        sweepAngle = effectiveSweep,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(
          width = if (isSelected) strokeWidthPx + 8f else strokeWidthPx,
          cap = StrokeCap.Round
        )
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RankedCategoryBarRow(
  rank: Int,
  item: CategorySpendingSummary,
  maxAmount: BigDecimal,
  isSelected: Boolean,
  isHighCost: Boolean,
  onClick: () -> Unit
) {
  val amount = dualAmount(item.totalDestAmount, item.totalHomeAmount)
  val progress = if (maxAmount > BigDecimal.ZERO) {
    (item.totalHomeAmount.amount.toDouble() / maxAmount.toDouble()).toFloat().coerceIn(0.05f, 1f)
  } else 0f

  val prefersReducedMotion = rememberPrefersReducedMotion()
  val animatedProgress by animateFloatAsState(
    targetValue = progress,
    animationSpec = if (prefersReducedMotion) snap() else PlutoMotion.NoBounceSpring,
    label = "category_bar_progress"
  )

  val categoryColor = parseCategoryColor(item.category.colorHex)

  Surface(
    shape = PlutoShapes.large,
    color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = 1.dp,
      color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    ),
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(PlutoShapes.large)
      .semantics {
        selected = isSelected
        contentDescription = "${item.category.name}, rank $rank, ${amount.spokenText()}, ${item.percentageOfTotal} percent, ${item.transactionCount} transactions"
      }
      .clickable(role = Role.Button, onClick = onClick)
      .testTag("category_bar_${item.category.id}")
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        val stackAmount = maxWidth < 310.dp || fontScale >= 1.3f

        val labelSection: @Composable (Modifier) -> Unit = { m ->
          FlowRow(
            modifier = m,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Surface(
              shape = PlutoShapes.small,
              color = if (rank == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            ) {
              Text(
                text = "#$rank",
                style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                fontWeight = FontWeight.Bold,
                color = if (rank == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }

            Box(
              modifier = Modifier
                .size(10.dp)
                .align(Alignment.CenterVertically)
                .clip(CircleShape)
                .background(categoryColor.copy(alpha = 0.85f))
            )

            Text(
              text = item.category.name,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.align(Alignment.CenterVertically)
            )

            if (isHighCost) {
              Surface(
                shape = PlutoShapes.small,
                color = MaterialTheme.colorScheme.errorContainer
              ) {
                Text(
                  text = "HIGH COST",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
          }
        }

        val amountSection: @Composable (Alignment.Horizontal) -> Unit = { align ->
          Column(horizontalAlignment = align) {
            Text(
              text = amount.primary,
              style = MaterialTheme.typography.titleSmall.merge(PlutoNumericStyle),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            amount.secondary?.let { secondary ->
              Text(
                text = secondary,
                style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Text(
              text = "${item.percentageOfTotal}% · ${item.transactionCount} txn",
              style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        if (stackAmount) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            labelSection(Modifier.fillMaxWidth())
            amountSection(Alignment.Start)
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            labelSection(Modifier.weight(1f))
            amountSection(Alignment.End)
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Horizontal Bar
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(PlutoShapes.extraSmall)
          .background(MaterialTheme.colorScheme.surfaceVariant)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(animatedProgress)
            .height(6.dp)
            .clip(PlutoShapes.extraSmall)
            .background(categoryColor)
        )
      }
    }
  }
}
