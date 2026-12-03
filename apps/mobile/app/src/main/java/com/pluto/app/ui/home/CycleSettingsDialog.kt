package com.pluto.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pluto.app.domain.model.CustomCycleSettings
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.Money
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.components.dualAmount
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import java.math.BigDecimal
import java.math.RoundingMode

private fun sanitizeCycleDecimalInput(input: String): String {
  val filtered = input.filter { it.isDigit() || it == '.' }
  val dotIndex = filtered.indexOf('.')
  return if (dotIndex == -1) {
    filtered
  } else {
    filtered.substring(0, dotIndex + 1) + filtered.substring(dotIndex + 1).replace(".", "")
  }
}

private fun formatCycleInitialDecimalInput(amount: BigDecimal): String {
  if (amount <= BigDecimal.ZERO) return ""
  val stripped = amount.stripTrailingZeros()
  return if (stripped.scale() <= 0) stripped.toPlainString() else amount.toPlainString()
}

/**
 * Modal dialog to configure a custom budget cycle horizon, total allocation,
 * and fixed committed deductions.
 */
@Composable
fun CycleSettingsDialog(
  userSettings: UserSettings,
  dashboardViewModel: DashboardViewModel? = null,
  onGetConversionRate: (suspend (Currency, Currency) -> BigDecimal?)? = dashboardViewModel?.let { vm ->
    { from, to -> vm.getConversionRate(from, to) }
  },
  onDismiss: () -> Unit,
  onSave: (CustomCycleSettings) -> Unit
) {
  val currentCycle = userSettings.customCycleSettings
  val homeCurrency = userSettings.homeCurrency
  val destCurrency = userSettings.destinationCurrency

  var homeToDestRate by remember {
    mutableStateOf<BigDecimal?>(if (homeCurrency == destCurrency) BigDecimal.ONE else null)
  }
  LaunchedEffect(homeCurrency, destCurrency, onGetConversionRate) {
    homeToDestRate = when {
      homeCurrency == destCurrency -> BigDecimal.ONE
      else -> onGetConversionRate?.invoke(homeCurrency, destCurrency)?.takeIf { it > BigDecimal.ZERO }
    }
  }

  fun destPreview(homeAmount: BigDecimal): String? {
    val rate = homeToDestRate ?: return null
    if (destCurrency == homeCurrency || homeAmount <= BigDecimal.ZERO) return null
    val destMoney = Money.of(homeAmount.multiply(rate), destCurrency)
    return "≈ ${destMoney.format()}"
  }

  var cycleName by remember { mutableStateOf(currentCycle.cycleName) }
  var totalBudgetInput by remember {
    mutableStateOf(formatCycleInitialDecimalInput(currentCycle.totalBudgetHome))
  }
  var fixedCommittedInput by remember {
    mutableStateOf(formatCycleInitialDecimalInput(currentCycle.fixedCommittedHome))
  }

  val daysRemaining = ((currentCycle.endDate - System.currentTimeMillis()) / 86400000L).coerceAtLeast(1L).toInt()
  var daysInput by remember { mutableIntStateOf(daysRemaining) }

  val totalBudget = totalBudgetInput.toBigDecimalOrNull()?.coerceAtLeast(BigDecimal.ZERO) ?: BigDecimal.ZERO
  val fixedCommitted = fixedCommittedInput.toBigDecimalOrNull()?.coerceAtLeast(BigDecimal.ZERO) ?: BigDecimal.ZERO

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "Custom Budget Cycle",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .imePadding()
          .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "Configure your budget cycle horizon and committed costs so your daily safe-to-spend pace dynamically adapts.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
          value = cycleName,
          onValueChange = { cycleName = it },
          label = { Text("Cycle Name") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_cycle_name_input"),
          singleLine = true
        )

        OutlinedTextField(
          value = totalBudgetInput,
          onValueChange = { str -> totalBudgetInput = sanitizeCycleDecimalInput(str) },
          label = { Text("Total Cycle Budget (${homeCurrency.code})") },
          textStyle = MaterialTheme.typography.bodyLarge.merge(PlutoNumericStyle),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_cycle_budget_input"),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true
        )

        destPreview(totalBudget)?.let { preview ->
          Text(
            text = preview,
            style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("dialog_cycle_budget_home_preview")
          )
        }

        OutlinedTextField(
          value = fixedCommittedInput,
          onValueChange = { str -> fixedCommittedInput = sanitizeCycleDecimalInput(str) },
          label = { Text("Fixed / Committed Costs (${homeCurrency.code})") },
          textStyle = MaterialTheme.typography.bodyLarge.merge(PlutoNumericStyle),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_cycle_committed_input"),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true
        )

        destPreview(fixedCommitted)?.let { preview ->
          Text(
            text = preview,
            style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("dialog_cycle_committed_home_preview")
          )
        }

        OutlinedTextField(
          value = daysInput.toString(),
          onValueChange = { str -> daysInput = str.toIntOrNull()?.coerceAtLeast(1) ?: 1 },
          label = { Text("Days Remaining in Cycle") },
          textStyle = MaterialTheme.typography.bodyLarge.merge(PlutoNumericStyle),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_cycle_days_input"),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true
        )

        val discretionary = (totalBudget - fixedCommitted).coerceAtLeast(BigDecimal.ZERO)
        val safeDaily = if (daysInput > 0) {
          discretionary.divide(BigDecimal(daysInput), homeCurrency.decimalPlaces, RoundingMode.HALF_EVEN)
        } else {
          BigDecimal.ZERO
        }

        val safeDailyHome = Money.of(safeDaily, homeCurrency)
        val safeDailyPair = dualAmount(
          homeToDestRate?.let { rate -> Money.of(safeDaily.multiply(rate), destCurrency) },
          safeDailyHome
        )

        Surface(
          shape = PlutoShapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "Projected Daily Safe-to-Spend",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "${safeDailyPair.primary} / day",
              style = MaterialTheme.typography.titleMedium.merge(PlutoNumericStyle),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            safeDailyPair.secondary?.let { secondary ->
              Text(
                text = "$secondary / day",
                style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    },
    confirmButton = {
      PlutoButton(
        text = "Save Cycle",
        onClick = {
          val newEnd = System.currentTimeMillis() + (daysInput.toLong() * 86400000L)
          val updated = currentCycle.copy(
            cycleName = cycleName.trim().ifEmpty { "Current Budget Cycle" },
            totalBudgetHome = totalBudget.setScale(homeCurrency.decimalPlaces, RoundingMode.HALF_EVEN),
            fixedCommittedHome = fixedCommitted.setScale(homeCurrency.decimalPlaces, RoundingMode.HALF_EVEN),
            endDate = newEnd
          )
          onSave(updated)
        },
        variant = PlutoButtonVariant.PRIMARY,
        testTag = "dialog_cycle_save_button"
      )
    },
    dismissButton = {
      PlutoButton(
        text = "Cancel",
        onClick = onDismiss,
        variant = PlutoButtonVariant.OUTLINED,
        testTag = "dialog_cycle_cancel_button"
      )
    }
  )
}
