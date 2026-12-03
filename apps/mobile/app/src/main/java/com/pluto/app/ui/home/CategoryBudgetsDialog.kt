package com.pluto.app.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pluto.app.domain.model.Category
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.Money
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import java.math.BigDecimal
import java.math.RoundingMode

private fun sanitizeCategoryDecimalInput(input: String, currency: Currency): String? =
  currency.sanitizeAmountInput(input)

private fun formatConvertedCap(amount: BigDecimal, currency: Currency): String {
  val scaled = amount.setScale(currency.decimalPlaces, RoundingMode.HALF_EVEN)
  val stripped = scaled.stripTrailingZeros()
  return if (stripped.scale() <= 0) stripped.toPlainString() else scaled.toPlainString()
}

/**
 * Dialog enabling creation and configuration of multiple category-specific budgets
 * (e.g., Food, Transport, Accommodation, Entertainment, Groceries).
 *
 * Supports input in the user's chosen currency (defaulting to the Local/Destination currency)
 * and automatically converts and saves each budget cap in the base home currency.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryBudgetsDialog(
  userSettings: UserSettings,
  dashboardViewModel: DashboardViewModel? = null,
  onGetConversionRate: (suspend (Currency, Currency) -> BigDecimal?)? = dashboardViewModel?.let { vm ->
    { from, to -> vm.getConversionRate(from, to) }
  },
  onDismiss: () -> Unit,
  onSave: (Map<String, BigDecimal>) -> Unit,
  modifier: Modifier = Modifier
) {
  val homeCurrency = userSettings.homeCurrency
  val destCurrency = userSettings.destinationCurrency
  val fxStatus = dashboardViewModel?.fxStatus?.collectAsStateWithLifecycle()?.value

  var selectedBudgetCurrency by remember { mutableStateOf(destCurrency) }
  var currencyDropdownExpanded by remember { mutableStateOf(false) }
  var currentRateToBase by remember { mutableStateOf<BigDecimal?>(if (selectedBudgetCurrency == homeCurrency) BigDecimal.ONE else null) }
  var isRateUnavailable by remember { mutableStateOf(false) }

  // Local state map holding input string for each category and tracking whether user edited it
  val budgetInputs = remember {
    mutableStateMapOf<String, String>().apply {
      if (selectedBudgetCurrency == homeCurrency) {
        Category.DEFAULT_CATEGORIES.forEach { category ->
          val homeCap = userSettings.categoryMonthlyBudgets[category.id]
          if (homeCap != null && homeCap > BigDecimal.ZERO) {
            put(category.id, formatConvertedCap(homeCap, homeCurrency))
          }
        }
      }
    }
  }
  val editedCategories = remember { mutableStateMapOf<String, Boolean>() }

  // Query conversion rate from selectedBudgetCurrency -> homeCurrency
  LaunchedEffect(selectedBudgetCurrency, homeCurrency, onGetConversionRate) {
    val resolvedRate = if (selectedBudgetCurrency == homeCurrency) {
      BigDecimal.ONE
    } else {
      onGetConversionRate?.invoke(selectedBudgetCurrency, homeCurrency)?.takeIf { it > BigDecimal.ZERO }
    }
    currentRateToBase = resolvedRate
    isRateUnavailable = selectedBudgetCurrency != homeCurrency && resolvedRate == null
    if (resolvedRate != null && resolvedRate > BigDecimal.ZERO) {
      Category.DEFAULT_CATEGORIES.forEach { category ->
        if (editedCategories[category.id] != true) {
          val homeCap = userSettings.categoryMonthlyBudgets[category.id]
          if (homeCap != null && homeCap > BigDecimal.ZERO) {
            val converted = if (selectedBudgetCurrency == homeCurrency) {
              homeCap
            } else {
              homeCap.divide(resolvedRate, selectedBudgetCurrency.decimalPlaces, RoundingMode.HALF_EVEN)
            }
            budgetInputs[category.id] = formatConvertedCap(converted, selectedBudgetCurrency)
          } else {
            budgetInputs.remove(category.id)
          }
        }
      }
    }
  }

  val rate = currentRateToBase

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    dragHandle = { BottomSheetDefaults.DragHandle() },
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = modifier.testTag("category_budgets_dialog")
  ) {
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 24.dp)
          .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Rounded.Category,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Category Budgets",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
          }
        }

        Text(
          text = "Set individual monthly spending limits for each category. Values set in other currencies are converted and tracked in your home currency (${homeCurrency.code}).",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Currency Selector for Category Budgets
        ExposedDropdownMenuBox(
          expanded = currencyDropdownExpanded,
          onExpandedChange = { currencyDropdownExpanded = it }
        ) {
          OutlinedTextField(
            value = "${selectedBudgetCurrency.flagEmoji} ${selectedBudgetCurrency.code} - ${selectedBudgetCurrency.name}${if (selectedBudgetCurrency == destCurrency) " (Local Default)" else ""}",
            onValueChange = {},
            readOnly = true,
            label = { Text("Budget Input Currency") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyDropdownExpanded) },
            shape = PlutoShapes.medium,
            modifier = Modifier
              .fillMaxWidth()
              .menuAnchor(MenuAnchorType.PrimaryNotEditable)
              .testTag("category_budget_currency_selector")
          )
          ExposedDropdownMenu(
            expanded = currencyDropdownExpanded,
            onDismissRequest = { currencyDropdownExpanded = false }
          ) {
            DropdownMenuItem(
              text = {
                Text(
                  text = "${destCurrency.flagEmoji} ${destCurrency.code} - Local (Default)",
                  fontWeight = FontWeight.Bold
                )
              },
              onClick = {
                selectedBudgetCurrency = destCurrency
                currencyDropdownExpanded = false
              }
            )

            if (homeCurrency.code != destCurrency.code) {
              DropdownMenuItem(
                text = { Text(text = "${homeCurrency.flagEmoji} ${homeCurrency.code} - Home Currency") },
                onClick = {
                  selectedBudgetCurrency = homeCurrency
                  currencyDropdownExpanded = false
                }
              )
            }

            Currency.DEFAULT_CURRENCIES
              .filter { it.code != destCurrency.code && it.code != homeCurrency.code }
              .forEach { curr ->
                DropdownMenuItem(
                  text = { Text("${curr.flagEmoji} ${curr.code} - ${curr.name}") },
                  onClick = {
                    selectedBudgetCurrency = curr
                    currencyDropdownExpanded = false
                  }
                )
              }
          }
        }

        if (isRateUnavailable) {
          Surface(
            shape = PlutoShapes.medium,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "Exchange rate unavailable for ${selectedBudgetCurrency.code} → ${homeCurrency.code}. Switch to ${homeCurrency.code} to edit budgets offline.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(10.dp)
            )
          }
        } else if (selectedBudgetCurrency == destCurrency && fxStatus != null && fxStatus.isStale) {
          Surface(
            shape = PlutoShapes.medium,
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("category_budgets_stale_fx_notice")
          ) {
            Text(
              text = "Using a stale cached FX rate for ${selectedBudgetCurrency.code} → ${homeCurrency.code}.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        // Scroll-friendly category list (flows inside sheet verticalScroll so IME never clips buttons)
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Category.DEFAULT_CATEGORIES.forEach { cat ->
            val currentValue = budgetInputs[cat.id] ?: ""
            val parsed = currentValue.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
            val inHome = parsed?.let {
              when {
                selectedBudgetCurrency == homeCurrency -> it.setScale(homeCurrency.decimalPlaces, RoundingMode.HALF_EVEN)
                rate != null && rate > BigDecimal.ZERO -> it.multiply(rate).setScale(homeCurrency.decimalPlaces, RoundingMode.HALF_EVEN)
                else -> null
              }
            }

            Surface(
              shape = PlutoShapes.medium,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth()
            ) {
              BoxWithConstraints(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp)
              ) {
                val fontScale = LocalDensity.current.fontScale
                val stackInput = maxWidth < 330.dp || fontScale >= 1.3f

                val labelColumn: @Composable (Modifier) -> Unit = { m ->
                  Column(modifier = m) {
                    Text(
                      text = cat.name,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold
                    )
                    if (selectedBudgetCurrency != homeCurrency && inHome != null) {
                      Text(
                        text = "≈ ${Money.of(inHome, homeCurrency).format()} ${homeCurrency.code}",
                        style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                        color = MaterialTheme.colorScheme.primary
                      )
                    }
                  }
                }

                val inputField: @Composable (Modifier) -> Unit = { m ->
                  OutlinedTextField(
                    value = currentValue,
                    onValueChange = { newVal ->
                      val filtered = sanitizeCategoryDecimalInput(newVal, selectedBudgetCurrency) ?: return@OutlinedTextField
                      editedCategories[cat.id] = true
                      if (filtered.isEmpty()) {
                        budgetInputs.remove(cat.id)
                      } else {
                        budgetInputs[cat.id] = filtered
                      }
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.merge(PlutoNumericStyle),
                    placeholder = { Text(selectedBudgetCurrency.zeroPlaceholder()) },
                    leadingIcon = {
                      Text(
                        text = selectedBudgetCurrency.symbol,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                      )
                    },
                    trailingIcon = {
                      if (currentValue.isNotEmpty()) {
                        IconButton(
                          onClick = {
                            editedCategories[cat.id] = true
                            budgetInputs.remove(cat.id)
                          },
                          modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Clear ${cat.name} budget",
                            modifier = Modifier.size(16.dp)
                          )
                        }
                      }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                      keyboardType = if (selectedBudgetCurrency.decimalPlaces == 0) KeyboardType.Number else KeyboardType.Decimal,
                      imeAction = ImeAction.Next
                    ),
                    shape = PlutoShapes.small,
                    modifier = m.testTag("category_budget_input_${cat.id}")
                  )
                }

                if (stackInput) {
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    labelColumn(Modifier.fillMaxWidth())
                    inputField(Modifier.fillMaxWidth())
                  }
                } else {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    labelColumn(Modifier.weight(1f))
                    inputField(Modifier.widthIn(min = 132.dp, max = 160.dp))
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm),
          verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
        ) {
          TextButton(
            onClick = { onSave(emptyMap()) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("dialog_clear_all_category_budgets")
          ) {
            Text("Clear All", color = MaterialTheme.colorScheme.error)
          }

          Spacer(modifier = Modifier.weight(1f))

          PlutoButton(
            text = "Cancel",
            onClick = onDismiss,
            variant = PlutoButtonVariant.OUTLINED
          )

          val canSave = !isRateUnavailable || budgetInputs.isEmpty()
          PlutoButton(
            text = "Save Budgets",
            onClick = {
              val activeRate = rate
              if (selectedBudgetCurrency != homeCurrency && activeRate == null) {
                if (budgetInputs.isEmpty()) {
                  onSave(emptyMap())
                }
                return@PlutoButton
              }
              val resultBudgets = mutableMapOf<String, BigDecimal>()
              budgetInputs.forEach { (catId, text) ->
                val entered = text.toBigDecimalOrNull()
                if (entered != null && entered > BigDecimal.ZERO) {
                  val homeAmount = if (selectedBudgetCurrency == homeCurrency) {
                    entered.setScale(homeCurrency.decimalPlaces, RoundingMode.HALF_EVEN)
                  } else {
                    entered.multiply(activeRate!!).setScale(homeCurrency.decimalPlaces, RoundingMode.HALF_EVEN)
                  }
                  resultBudgets[catId] = homeAmount
                }
              }
              onSave(resultBudgets)
            },
            variant = PlutoButtonVariant.PRIMARY,
            enabled = canSave,
            testTag = "dialog_save_category_budgets_button"
          )
        }
      }
    }
  }
}
