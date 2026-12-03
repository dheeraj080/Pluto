package com.pluto.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.Money
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoSpacing

/**
 * A pair of formatted amount strings following Pluto's dual-currency contract:
 * 1. [primary] - destination / trip currency (or the original transaction currency).
 * 2. [secondary] - `≈` home reference equivalent, or null when it would be redundant.
 */
data class DualAmountText(
  val primary: String,
  val secondary: String? = null
) {
  val isPaired: Boolean
    get() = !secondary.isNullOrBlank()

  /** Single-line accessibility / export representation. */
  fun spokenText(): String =
    if (isPaired) "$primary, approximately ${secondary!!.removePrefix(APPROX_PREFIX)}" else primary

  /** Compact inline representation, e.g. `€12.50 · ≈ $13.75`. */
  fun compactLabel(separator: String = " · "): String = listOfNotNull(primary, secondary).joinToString(separator)

  /** Prefixes a positive delta with `+` on both lines. */
  fun withLeadingPlus(isPositive: Boolean = true): DualAmountText {
    if (!isPositive) return this
    return DualAmountText(
      primary = "+$primary",
      secondary = secondary?.replaceFirst(APPROX_PREFIX, "$APPROX_PREFIX+")
    )
  }
}

private const val APPROX_PREFIX = "≈ "

/**
 * Formats with a leading minus sign for negative values so the symbol stays adjacent to the
 * digits (`-$12.00`, not `$-12.00`).
 */
fun Money.formatSigned(): String =
  if (amount.signum() < 0) "-" + Money(amount.abs(), currency).format() else format()

/**
 * Formats [primary] and an optional [secondary] counterpart. The secondary value is
 * suppressed when the currencies match so identical amounts are never shown twice.
 */
fun pairedAmount(primary: Money, secondary: Money?): DualAmountText {
  val showSecondary = secondary != null && secondary.currency.code != primary.currency.code
  return DualAmountText(
    primary = primary.formatSigned(),
    secondary = if (showSecondary) approxFormat(secondary!!, primary.currency) else null
  )
}

/**
 * Standard destination-first pairing. When [dest] is unavailable the home amount is shown
 * alone rather than fabricating a conversion.
 */
fun dualAmount(dest: Money?, home: Money): DualAmountText =
  pairedAmount(primary = dest ?: home, secondary = home.takeIf { dest != null })

/**
 * Adds a sign to both lines of a paired amount, used by cash-flow and ledger rows where
 * the numeric amount itself is always positive and direction is conveyed separately.
 */
fun signedDualAmount(dest: Money?, home: Money, isPositive: Boolean): DualAmountText {
  val base = dualAmount(dest, home)
  val sign = if (isPositive) "+" else "-"
  return DualAmountText(
    primary = sign + base.primary,
    secondary = base.secondary?.replaceFirst(APPROX_PREFIX, "$APPROX_PREFIX$sign")
  )
}

private fun approxFormat(money: Money, primaryCurrency: Currency): String {
  val formatted = money.formatSigned()
  // Symbols such as "$" (USD/CAD) and "¥" (JPY/CNY) collide, so disambiguate with the ISO code.
  val needsCode = money.currency.symbol == primaryCurrency.symbol
  return if (needsCode) {
    "$APPROX_PREFIX$formatted ${money.currency.code}"
  } else {
    "$APPROX_PREFIX$formatted"
  }
}

/**
 * Inline variant of [DualCurrencyAmountView] for rows where the pair should flow on one line
 * and wrap gracefully on narrow screens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DualCurrencyInlineText(
  amount: DualAmountText,
  modifier: Modifier = Modifier,
  primaryStyle: TextStyle = MaterialTheme.typography.titleMedium,
  primaryFontWeight: FontWeight = FontWeight.Bold,
  primaryColor: Color = MaterialTheme.colorScheme.onSurface,
  secondaryStyle: TextStyle = MaterialTheme.typography.bodySmall,
  secondaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
  FlowRow(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.xs),
    verticalArrangement = Arrangement.spacedBy(PlutoSpacing.xxs)
  ) {
    Text(
      text = amount.primary,
      style = primaryStyle.merge(PlutoNumericStyle),
      fontWeight = primaryFontWeight,
      color = primaryColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    amount.secondary?.let { secondary ->
      Text(
        text = secondary,
        style = secondaryStyle.merge(PlutoNumericStyle),
        color = secondaryColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

/**
 * Full-width pair used by metric tiles and summary cards, stacking primary above secondary
 * on narrow screens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DualCurrencyStack(
  amount: DualAmountText,
  modifier: Modifier = Modifier,
  primaryStyle: TextStyle = MaterialTheme.typography.titleLarge,
  secondaryStyle: TextStyle = MaterialTheme.typography.bodySmall
) {
  FlowRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.xs),
    verticalArrangement = Arrangement.spacedBy(PlutoSpacing.xxs)
  ) {
    Text(
      text = amount.primary,
      style = primaryStyle.merge(PlutoNumericStyle),
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface
    )
    amount.secondary?.let { secondary ->
      Text(
        text = secondary,
        style = secondaryStyle.merge(PlutoNumericStyle),
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}
