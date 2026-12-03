package com.pluto.app.ui.currency

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.ExchangeRate
import com.pluto.app.ui.components.CurrencyRow
import com.pluto.app.ui.components.EmptyState
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.components.PlutoCard
import com.pluto.app.ui.theme.PlutoMotion
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.ui.theme.plutoHeading
import com.pluto.app.ui.theme.plutoPressableScale
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class OverrideCurrencyPickerTarget {
  FROM,
  TO
}

/**
 * Keyboard-safe bottom sheet allowing travelers to view, create, and remove custom manual exchange
 * rate overrides (e.g., cash kiosk rates, ATM conversion fees, street rates) across the full
 * ISO 4217 [Currency.ALL_ISO_CURRENCIES] catalog while preserving historical FX records.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomRateOverridesDialog(
  activeOverrides: List<ExchangeRate>,
  defaultFromCurrency: Currency,
  defaultToCurrency: Currency,
  onDismiss: () -> Unit,
  onSaveOverride: (Currency, Currency, BigDecimal) -> Unit,
  onClearOverride: (Currency, Currency) -> Unit,
  onSaveOverrideAsync: (suspend (Currency, Currency, BigDecimal, Long) -> String?)? = null,
  onClearOverrideAt: ((Currency, Currency, Long) -> Unit)? = null
) {
  var fromCurrency by remember { mutableStateOf(defaultFromCurrency) }
  var toCurrency by remember { mutableStateOf(defaultToCurrency) }
  var rateInput by rememberSaveable { mutableStateOf("") }
  var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
  var isAddingNew by rememberSaveable { mutableStateOf(activeOverrides.isEmpty()) }
  var isSaving by remember { mutableStateOf(false) }

  var pickerTarget by remember { mutableStateOf<OverrideCurrencyPickerTarget?>(null) }
  var pickerSearchQuery by rememberSaveable { mutableStateOf("") }

  var useCustomEffectiveDate by rememberSaveable { mutableStateOf(false) }
  var selectedEffectiveDateMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
  var showDatePicker by remember { mutableStateOf(false) }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scope = rememberCoroutineScope()
  val focusManager = LocalFocusManager.current
  val fontScale = LocalDensity.current.fontScale

  val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    dragHandle = { BottomSheetDefaults.DragHandle() },
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("custom_rate_overrides_sheet")
  ) {
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.TopCenter
    ) {
      val currentPickerTarget = pickerTarget
      if (currentPickerTarget != null) {
        val currentSelection = if (currentPickerTarget == OverrideCurrencyPickerTarget.FROM) {
          fromCurrency
        } else {
          toCurrency
        }
        val trimmedQuery = pickerSearchQuery.trim()
        val matchingCurrencies = remember(trimmedQuery) {
          if (trimmedQuery.isEmpty()) {
            Currency.ALL_ISO_CURRENCIES
          } else {
            Currency.ALL_ISO_CURRENCIES.filter {
              it.code.contains(trimmedQuery, ignoreCase = true) ||
                it.name.contains(trimmedQuery, ignoreCase = true) ||
                it.symbol.contains(trimmedQuery, ignoreCase = true)
            }
          }
        }

        Column(
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(PlutoSpacing.md)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            IconButton(
              onClick = {
                pickerTarget = null
                pickerSearchQuery = ""
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("custom_rate_picker_back")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to custom rate form"
              )
            }
            Spacer(modifier = Modifier.width(PlutoSpacing.xs))
            Text(
              text = if (currentPickerTarget == OverrideCurrencyPickerTarget.FROM) {
                "Select Source Currency"
              } else {
                "Select Target Currency"
              },
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.plutoHeading()
            )
          }

          OutlinedTextField(
            value = pickerSearchQuery,
            onValueChange = { pickerSearchQuery = it },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("custom_rate_currency_search"),
            placeholder = { Text("Search ISO code, name, or symbol...") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search currencies"
              )
            },
            trailingIcon = {
              if (pickerSearchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { pickerSearchQuery = "" },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("custom_rate_currency_clear_input")
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear currency search"
                  )
                }
              }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            singleLine = true,
            shape = PlutoShapes.medium
          )

          if (matchingCurrencies.isEmpty()) {
            EmptyState(
              icon = Icons.Rounded.SearchOff,
              title = "No Matching Currencies",
              description = "No supported ISO 4217 currency matches \"$trimmedQuery\".",
              actionText = "Clear Search",
              onActionClick = { pickerSearchQuery = "" },
              actionTestTag = "custom_rate_currency_clear_search",
              modifier = Modifier.testTag("custom_rate_currency_empty")
            )
          } else {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp, max = 420.dp)
                .testTag("custom_rate_currency_list"),
              verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
            ) {
              items(matchingCurrencies, key = { it.code }) { currency ->
                CurrencyRow(
                  currency = currency,
                  isSelected = currency == currentSelection,
                  onClick = {
                    if (currentPickerTarget == OverrideCurrencyPickerTarget.FROM) {
                      fromCurrency = currency
                    } else {
                      toCurrency = currency
                    }
                    errorMessage = null
                    pickerTarget = null
                    pickerSearchQuery = ""
                  },
                  testTag = "custom_rate_pick_${currency.code.lowercase()}"
                )
              }
            }
          }
        }
      } else {
        Column(
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(PlutoSpacing.md)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Custom Rate Overrides",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.plutoHeading()
              )
              Text(
                text = "Manual rates vs. live provider FX",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (!isAddingNew) {
                IconButton(
                  onClick = {
                    isAddingNew = true
                    errorMessage = null
                  },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_custom_rate_button")
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add manual rate override"
                  )
                }
              }
              IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Close custom rate overrides"
                )
              }
            }
          }

          Surface(
            shape = PlutoShapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(PlutoSpacing.md),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                  .padding(top = 2.dp)
                  .size(18.dp)
              )
              Text(
                text = "Manual overrides take priority over live/cached market API rates from their effective date onward. Previously logged expenses keep their historical FX rates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          if (isAddingNew) {
            PlutoCard(
              shape = PlutoShapes.medium,
              containerColor = MaterialTheme.colorScheme.surface,
              borderColor = MaterialTheme.colorScheme.outline,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(PlutoSpacing.md)
              ) {
                Text(
                  text = "New Manual Rate Override",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.plutoHeading()
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                  val stackSelectors = maxWidth < 330.dp || fontScale >= 1.3f
                  if (stackSelectors) {
                    Column(
                      modifier = Modifier.fillMaxWidth(),
                      verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm),
                      horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                      OverrideCurrencySelectorCard(
                        label = "From",
                        currency = fromCurrency,
                        testTag = "custom_rate_from_currency_button",
                        onClick = {
                          pickerSearchQuery = ""
                          pickerTarget = OverrideCurrencyPickerTarget.FROM
                        },
                        modifier = Modifier.fillMaxWidth()
                      )
                      IconButton(
                        onClick = {
                          val prev = fromCurrency
                          fromCurrency = toCurrency
                          toCurrency = prev
                          errorMessage = null
                        },
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .testTag("custom_rate_swap_currencies")
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.SwapHoriz,
                          contentDescription = "Swap from and to currencies",
                          tint = MaterialTheme.colorScheme.primary
                        )
                      }
                      OverrideCurrencySelectorCard(
                        label = "To",
                        currency = toCurrency,
                        testTag = "custom_rate_to_currency_button",
                        onClick = {
                          pickerSearchQuery = ""
                          pickerTarget = OverrideCurrencyPickerTarget.TO
                        },
                        modifier = Modifier.fillMaxWidth()
                      )
                    }
                  } else {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.xs)
                    ) {
                      OverrideCurrencySelectorCard(
                        label = "From",
                        currency = fromCurrency,
                        testTag = "custom_rate_from_currency_button",
                        onClick = {
                          pickerSearchQuery = ""
                          pickerTarget = OverrideCurrencyPickerTarget.FROM
                        },
                        modifier = Modifier.weight(1f)
                      )
                      IconButton(
                        onClick = {
                          val prev = fromCurrency
                          fromCurrency = toCurrency
                          toCurrency = prev
                          errorMessage = null
                        },
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .testTag("custom_rate_swap_currencies")
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.SwapHoriz,
                          contentDescription = "Swap from and to currencies",
                          tint = MaterialTheme.colorScheme.primary
                        )
                      }
                      OverrideCurrencySelectorCard(
                        label = "To",
                        currency = toCurrency,
                        testTag = "custom_rate_to_currency_button",
                        onClick = {
                          pickerSearchQuery = ""
                          pickerTarget = OverrideCurrencyPickerTarget.TO
                        },
                        modifier = Modifier.weight(1f)
                      )
                    }
                  }
                }

                // Effective Date Selector
                val effectiveLabel = if (!useCustomEffectiveDate) {
                  "Today (Effective immediately)"
                } else {
                  dateFormatter.format(Date(selectedEffectiveDateMillis))
                }
                Surface(
                  shape = PlutoShapes.small,
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  FlowRow(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = PlutoSpacing.md, vertical = PlutoSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(PlutoSpacing.xs)
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                      )
                      Column {
                        Text(
                          text = "Effective From",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                          text = effectiveLabel,
                          style = MaterialTheme.typography.bodySmall,
                          fontWeight = FontWeight.SemiBold,
                          modifier = Modifier.testTag("custom_rate_effective_date_value")
                        )
                      }
                    }
                    OutlinedButton(
                      onClick = { showDatePicker = true },
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("custom_rate_effective_date_button")
                    ) {
                      Text("Change Date")
                    }
                  }
                }

                OutlinedTextField(
                  value = rateInput,
                  onValueChange = {
                    rateInput = it
                    errorMessage = null
                  },
                  label = { Text("1 ${fromCurrency.code} = ? ${toCurrency.code}") },
                  placeholder = { Text("e.g. 0.9250") },
                  keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                  ),
                  keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                  textStyle = MaterialTheme.typography.bodyLarge.merge(PlutoNumericStyle),
                  singleLine = true,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_rate_input_field")
                )

                if (errorMessage != null) {
                  Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("custom_rate_error_text")
                  )
                }

                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm, Alignment.End),
                  verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
                ) {
                  if (activeOverrides.isNotEmpty()) {
                    PlutoButton(
                      text = "Cancel",
                      onClick = {
                        isAddingNew = false
                        errorMessage = null
                      },
                      variant = PlutoButtonVariant.GHOST
                    )
                  }
                  PlutoButton(
                    text = "Save Rate",
                    isLoading = isSaving,
                    onClick = {
                      val parsed = rateInput.trim().toBigDecimalOrNull()
                      if (parsed == null || parsed <= BigDecimal.ZERO) {
                        errorMessage = "Please enter a valid positive rate greater than 0."
                      } else if (fromCurrency == toCurrency) {
                        errorMessage = "Source and target currencies must be different."
                      } else if (onSaveOverrideAsync != null) {
                        val effectiveMillis = if (useCustomEffectiveDate) {
                          selectedEffectiveDateMillis
                        } else {
                          System.currentTimeMillis()
                        }
                        scope.launch {
                          isSaving = true
                          val saveError = onSaveOverrideAsync(fromCurrency, toCurrency, parsed, effectiveMillis)
                          isSaving = false
                          if (saveError != null) {
                            errorMessage = saveError
                          } else {
                            rateInput = ""
                            useCustomEffectiveDate = false
                            errorMessage = null
                            isAddingNew = false
                          }
                        }
                      } else {
                        onSaveOverride(fromCurrency, toCurrency, parsed)
                        rateInput = ""
                        useCustomEffectiveDate = false
                        errorMessage = null
                        isAddingNew = false
                      }
                    },
                    variant = PlutoButtonVariant.PRIMARY,
                    testTag = "save_custom_rate_button"
                  )
                }
              }
            }
          }

          if (activeOverrides.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(PlutoSpacing.xs)) {
              Text(
                text = "Active Manual Overrides (${activeOverrides.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.plutoHeading()
              )
              Text(
                text = "All other currency pairs continue using live/cached market provider rates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_rate_overrides_list"),
              verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
            ) {
              activeOverrides.forEach { overrideRate ->
                val effectiveText = dateFormatter.format(Date(overrideRate.timestamp))
                Surface(
                  shape = PlutoShapes.medium,
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("override_item_${overrideRate.fromCurrency.code}_${overrideRate.toCurrency.code}")
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = PlutoSpacing.md, vertical = PlutoSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Column(
                      modifier = Modifier
                        .weight(1f)
                        .padding(end = PlutoSpacing.sm),
                      verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(PlutoSpacing.xs)
                      ) {
                        Text(
                          text = "${overrideRate.fromCurrency.code} ➔ ${overrideRate.toCurrency.code}",
                          fontWeight = FontWeight.Bold,
                          style = MaterialTheme.typography.titleSmall
                        )
                        Surface(
                          shape = PlutoShapes.extraSmall,
                          color = MaterialTheme.colorScheme.surfaceVariant,
                          contentColor = MaterialTheme.colorScheme.onSurface,
                          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                          Text(
                            text = "Manual Override",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                          )
                        }
                      }
                      Text(
                        text = "1 ${overrideRate.fromCurrency.code} = ${overrideRate.rate.stripTrailingZeros().toPlainString()} ${overrideRate.toCurrency.code}",
                        style = MaterialTheme.typography.bodyMedium.merge(PlutoNumericStyle),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = "Effective from $effectiveText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag(
                          "override_effective_date_${overrideRate.fromCurrency.code}_${overrideRate.toCurrency.code}"
                        )
                      )
                    }
                    IconButton(
                      onClick = {
                        if (onClearOverrideAt != null) {
                          onClearOverrideAt(overrideRate.fromCurrency, overrideRate.toCurrency, overrideRate.timestamp)
                        } else {
                          onClearOverride(overrideRate.fromCurrency, overrideRate.toCurrency)
                        }
                      },
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_override_${overrideRate.fromCurrency.code}_${overrideRate.toCurrency.code}")
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Remove manual rate override for ${overrideRate.fromCurrency.code} to ${overrideRate.toCurrency.code}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                  }
                }
              }
            }
          } else if (!isAddingNew) {
            Surface(
              shape = PlutoShapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_rates_empty_state")
            ) {
              Column(
                modifier = Modifier.padding(PlutoSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
              ) {
                Text(
                  text = "No manual overrides active",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "All conversions currently use live or cached market exchange rates.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PlutoButton(
                  text = "Add Manual Rate",
                  onClick = { isAddingNew = true },
                  leadingIcon = Icons.Rounded.Add,
                  variant = PlutoButtonVariant.PRIMARY,
                  testTag = "add_custom_rate_empty_button"
                )
              }
            }
          }

          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
          ) {
            PlutoButton(
              text = "Done",
              onClick = onDismiss,
              variant = PlutoButtonVariant.GHOST,
              testTag = "close_custom_rates_dialog"
            )
          }
        }
      }
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = toUtcMidnightMillis(selectedEffectiveDateMillis)
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { utcMillis ->
              selectedEffectiveDateMillis = resolveEffectiveTimestampFromPicker(utcMillis)
              useCustomEffectiveDate = true
              errorMessage = null
            }
            showDatePicker = false
          },
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Apply")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDatePicker = false },
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Cancel")
        }
      }
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

@Composable
private fun OverrideCurrencySelectorCard(
  label: String,
  currency: Currency,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  Surface(
    shape = PlutoShapes.small,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(PlutoShapes.small)
      .plutoPressableScale(
        enabled = true,
        pressedScale = PlutoMotion.PressScale,
        interactionSource = interactionSource
      )
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        role = Role.Button,
        onClickLabel = "Choose $label currency",
        onClick = onClick
      )
      .semantics {
        contentDescription = "$label currency, currently ${currency.name} (${currency.code}). Tap to change."
      }
      .testTag(testTag)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          if (currency.flagEmoji.isNotBlank()) {
            Text(text = currency.flagEmoji, fontSize = 15.sp)
          }
          Text(
            text = currency.code,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
        }
        Text(
          text = currency.name,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Icon(
        imageVector = Icons.Rounded.ArrowDropDown,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
      )
    }
  }
}

private fun toUtcMidnightMillis(localTimestamp: Long): Long {
  val localCal = Calendar.getInstance().apply { timeInMillis = localTimestamp }
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    clear()
    set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH))
  }
  return utcCal.timeInMillis
}

private fun resolveEffectiveTimestampFromPicker(utcMidnightMillis: Long): Long {
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    timeInMillis = utcMidnightMillis
  }
  val now = System.currentTimeMillis()
  val todayCal = Calendar.getInstance().apply { timeInMillis = now }
  val pickedYear = utcCal.get(Calendar.YEAR)
  val pickedMonth = utcCal.get(Calendar.MONTH)
  val pickedDay = utcCal.get(Calendar.DAY_OF_MONTH)

  return if (
    pickedYear == todayCal.get(Calendar.YEAR) &&
    pickedMonth == todayCal.get(Calendar.MONTH) &&
    pickedDay == todayCal.get(Calendar.DAY_OF_MONTH)
  ) {
    now
  } else {
    Calendar.getInstance().apply {
      set(pickedYear, pickedMonth, pickedDay, 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
}
