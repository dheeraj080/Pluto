package com.pluto.app.ui.convert

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.Money
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.components.PlutoCard
import com.pluto.app.ui.components.PlutoTopBar
import com.pluto.app.ui.theme.PlutoMotion
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.ui.theme.plutoHeading
import com.pluto.app.ui.theme.plutoPressableScale
import com.pluto.app.ui.theme.rememberPrefersReducedMotion

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConverterScreen(
  viewModel: ConverterViewModel,
  onOpenCurrencyPicker: (isSource: Boolean, current: Currency) -> Unit,
  onNavigateBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val sourceCurrency by viewModel.sourceCurrency.collectAsStateWithLifecycle()
  val targetCurrency by viewModel.targetCurrency.collectAsStateWithLifecycle()
  val amountInput by viewModel.amountInput.collectAsStateWithLifecycle()
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val prefersReducedMotion = rememberPrefersReducedMotion()
  val focusManager = LocalFocusManager.current
  val fontScale = LocalDensity.current.fontScale
  var swapTriggerCount by remember { mutableIntStateOf(0) }
  val swapRotation by animateFloatAsState(
    targetValue = swapTriggerCount * 180f,
    animationSpec = tween(
      durationMillis = if (prefersReducedMotion) 0 else PlutoMotion.PressDurationMs,
      easing = FastOutSlowInEasing
    ),
    label = "converter_swap_rotation"
  )

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      PlutoTopBar(
        title = "Currency Converter",
        onNavigateBack = onNavigateBack,
        titleStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        backButtonTestTag = "converter_back_button",
        actions = {
          IconButton(
            onClick = { viewModel.retry() },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("converter_refresh_button")
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh exchange rate"
            )
          }
        }
      )
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 12.dp)
      ) {
        Text(
          text = "FOREIGN EXCHANGE RATE",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.9.sp,
          modifier = Modifier.plutoHeading()
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Real-time rates with offline caching and manual overrides.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Source Currency Card & Input
        PlutoCard(
          modifier = Modifier.fillMaxWidth(),
          shape = PlutoShapes.extraLarge,
          testTag = "converter_source_card"
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = "YOU CONVERT FROM",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
              val useStacked = maxWidth < 330.dp || fontScale >= 1.3f
              if (useStacked) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
                ) {
                  CurrencyDropdownSelector(
                    currency = sourceCurrency,
                    roleLabel = "source",
                    testTag = "converter_source_currency_selector",
                    onClick = { onOpenCurrencyPicker(true, sourceCurrency) }
                  )
                  ConverterAmountField(
                    amountInput = amountInput,
                    sourceCurrency = sourceCurrency,
                    onAmountChanged = viewModel::onAmountChanged,
                    onDone = { focusManager.clearFocus() },
                    modifier = Modifier.fillMaxWidth()
                  )
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  CurrencyDropdownSelector(
                    currency = sourceCurrency,
                    roleLabel = "source",
                    testTag = "converter_source_currency_selector",
                    onClick = { onOpenCurrencyPicker(true, sourceCurrency) }
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  ConverterAmountField(
                    amountInput = amountInput,
                    sourceCurrency = sourceCurrency,
                    onAmountChanged = viewModel::onAmountChanged,
                    onDone = { focusManager.clearFocus() },
                    modifier = Modifier.weight(1f)
                  )
                }
              }
            }
          }
        }

        // Swap Control Button
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          val swapInteraction = remember { MutableInteractionSource() }
          IconButton(
            onClick = {
              swapTriggerCount += 1
              viewModel.swapCurrencies()
            },
            interactionSource = swapInteraction,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(48.dp)
              .plutoPressableScale(
                enabled = true,
                pressedScale = PlutoMotion.PressScale,
                interactionSource = swapInteraction
              )
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
              .testTag("converter_swap_button")
          ) {
            Icon(
              imageVector = Icons.Rounded.SwapVert,
              contentDescription = "Swap ${sourceCurrency.code} and ${targetCurrency.code}",
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.graphicsLayer {
                rotationZ = swapRotation
              }
            )
          }
        }

        // Target Currency Card
        PlutoCard(
          modifier = Modifier.fillMaxWidth(),
          shape = PlutoShapes.extraLarge,
          containerColor = MaterialTheme.colorScheme.surface,
          borderColor = MaterialTheme.colorScheme.primary,
          testTag = "converter_target_card"
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = "YOU CONVERT TO",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
              val useStacked = maxWidth < 330.dp || fontScale >= 1.3f
              if (useStacked) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm)
                ) {
                  CurrencyDropdownSelector(
                    currency = targetCurrency,
                    roleLabel = "target",
                    testTag = "converter_target_currency_selector",
                    onClick = { onOpenCurrencyPicker(false, targetCurrency) }
                  )
                  ConverterTargetResultContent(
                    uiState = uiState,
                    targetCurrency = targetCurrency,
                    modifier = Modifier.fillMaxWidth()
                  )
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  CurrencyDropdownSelector(
                    currency = targetCurrency,
                    roleLabel = "target",
                    testTag = "converter_target_currency_selector",
                    onClick = { onOpenCurrencyPicker(false, targetCurrency) }
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  ConverterTargetResultContent(
                    uiState = uiState,
                    targetCurrency = targetCurrency,
                    modifier = Modifier.weight(1f)
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Freshness, Offline, Loading & Error State Card
        when (val state = uiState) {
          is ConverterUiState.Success -> {
            val isManual = state.result.exchangeRate.source.startsWith("manual")
            val isCached = state.result.isCached
            val isStale = state.result.exchangeRate.source.contains("stale")
            val badgeText = when {
              state.result.exchangeRate.source == "identity" -> "1:1 Pair"
              isManual -> "Manual Override"
              isStale -> "Stale Cache"
              isCached -> "Offline Cache"
              else -> "Live Market"
            }
            val icon = when {
              isManual -> Icons.Rounded.Tune
              isCached -> Icons.Rounded.CloudOff
              else -> Icons.Rounded.Info
            }
            val cardColor = when {
              isManual -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
              isStale -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
              else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
            val badgeContainer = when {
              isManual -> MaterialTheme.colorScheme.secondaryContainer
              isStale -> MaterialTheme.colorScheme.tertiaryContainer
              else -> MaterialTheme.colorScheme.primaryContainer
            }
            val badgeContent = when {
              isManual -> MaterialTheme.colorScheme.onSecondaryContainer
              isStale -> MaterialTheme.colorScheme.onTertiaryContainer
              else -> MaterialTheme.colorScheme.onPrimaryContainer
            }

            Surface(
              shape = PlutoShapes.large,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("converter_freshness_card")
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top
              ) {
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(PlutoSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(PlutoSpacing.xs)
                  ) {
                    Text(
                      text = state.freshnessLabel,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                      shape = PlutoShapes.extraSmall,
                      color = MaterialTheme.colorScheme.surfaceVariant,
                      contentColor = MaterialTheme.colorScheme.onSurface,
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                      Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                      )
                    }
                  }
                  Text(
                    text = "Original value (${state.originalMoney.format()}) is strictly preserved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }

          is ConverterUiState.RateUnavailable -> {
            ConverterRecoveryCard(
              title = "Rate Unavailable",
              message = state.reason,
              icon = Icons.Rounded.WarningAmber,
              onRetry = viewModel::retry,
              cardTag = "converter_rate_unavailable_card"
            )
          }

          is ConverterUiState.Error -> {
            ConverterRecoveryCard(
              title = "Conversion Failed",
              message = state.message,
              icon = Icons.Rounded.ErrorOutline,
              onRetry = viewModel::retry,
              cardTag = "converter_error_card"
            )
          }

          is ConverterUiState.Loading -> {
            Surface(
              shape = PlutoShapes.large,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("converter_loading_card")
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = "Fetching the latest ${sourceCurrency.code} to ${targetCurrency.code} exchange rate...",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }

          ConverterUiState.Idle -> {
            Surface(
              shape = PlutoShapes.large,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Rounded.Info,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = "Enter an amount above to convert using live rates, cached offline rates, or your manual overrides.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@Composable
private fun CurrencyDropdownSelector(
  currency: Currency,
  roleLabel: String,
  testTag: String,
  onClick: () -> Unit
) {
  val pickerInteraction = remember { MutableInteractionSource() }
  Surface(
    shape = PlutoShapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(PlutoShapes.small)
      .plutoPressableScale(
        enabled = true,
        pressedScale = PlutoMotion.PressScale,
        interactionSource = pickerInteraction
      )
      .clickable(
        interactionSource = pickerInteraction,
        indication = androidx.compose.material3.ripple(),
        role = Role.Button,
        onClickLabel = "Change $roleLabel currency",
        onClick = onClick
      )
      .semantics {
        contentDescription = "Select $roleLabel currency, currently ${currency.name} (${currency.code})"
      }
      .testTag(testTag)
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (currency.flagEmoji.isNotBlank()) {
        Text(text = currency.flagEmoji, fontSize = 20.sp)
        Spacer(modifier = Modifier.width(6.dp))
      }
      Text(
        text = currency.code,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.width(2.dp))
      Icon(
        imageVector = Icons.Rounded.ArrowDropDown,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
      )
    }
  }
}

@Composable
private fun ConverterAmountField(
  amountInput: String,
  sourceCurrency: Currency,
  onAmountChanged: (String) -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier
) {
  OutlinedTextField(
    value = amountInput,
    onValueChange = onAmountChanged,
    modifier = modifier.testTag("converter_amount_input"),
    textStyle = MaterialTheme.typography.titleLarge.merge(PlutoNumericStyle).copy(
      fontWeight = FontWeight.SemiBold
    ),
    placeholder = {
      Text(
        text = sourceCurrency.zeroPlaceholder(),
        style = MaterialTheme.typography.titleLarge.merge(PlutoNumericStyle)
      )
    },
    singleLine = true,
    keyboardOptions = KeyboardOptions(
      keyboardType = if (sourceCurrency.decimalPlaces == 0) KeyboardType.Number else KeyboardType.Decimal,
      imeAction = ImeAction.Done
    ),
    keyboardActions = KeyboardActions(onDone = { onDone() }),
    shape = PlutoShapes.small
  )
}

@Composable
private fun ConverterTargetResultContent(
  uiState: ConverterUiState,
  targetCurrency: Currency,
  modifier: Modifier = Modifier
) {
  Column(modifier = modifier) {
    when (uiState) {
      is ConverterUiState.Loading -> {
        Row(verticalAlignment = Alignment.CenterVertically) {
          CircularProgressIndicator(
            modifier = Modifier
              .size(24.dp)
              .testTag("converter_loading_indicator"),
            strokeWidth = 2.5.dp
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Calculating...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      is ConverterUiState.Success -> {
        Text(
          text = uiState.result.convertedMoney.format(),
          style = MaterialTheme.typography.headlineMedium.merge(PlutoNumericStyle),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("converter_result_text")
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = uiState.rateFormatted,
          style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("converter_rate_formatted")
        )
      }

      is ConverterUiState.RateUnavailable -> {
        Text(
          text = "${targetCurrency.symbol} --",
          style = MaterialTheme.typography.headlineMedium.merge(PlutoNumericStyle),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "Rate unavailable offline",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("converter_rate_unavailable_text")
        )
      }

      is ConverterUiState.Error -> {
        Text(
          text = "Conversion Error",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.error
        )
        Text(
          text = uiState.message,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("converter_error_text")
        )
      }

      ConverterUiState.Idle -> {
        Text(
          text = Money.zero(targetCurrency).format(),
          style = MaterialTheme.typography.headlineMedium.merge(PlutoNumericStyle),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
private fun ConverterRecoveryCard(
  title: String,
  message: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onRetry: () -> Unit,
  cardTag: String
) {
  Surface(
    shape = PlutoShapes.large,
    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(cardTag)
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(PlutoSpacing.md)
    ) {
      Row(verticalAlignment = Alignment.Top) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier
            .padding(top = 2.dp)
            .size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.error
          )
          Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer
          )
        }
      }
      PlutoButton(
        text = "Retry Conversion",
        onClick = onRetry,
        variant = PlutoButtonVariant.OUTLINED,
        leadingIcon = Icons.Rounded.Refresh,
        testTag = "converter_retry_button",
        modifier = Modifier.fillMaxWidth()
      )
    }
  }
}
