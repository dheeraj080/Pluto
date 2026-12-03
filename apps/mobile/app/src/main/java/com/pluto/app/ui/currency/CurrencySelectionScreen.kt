package com.pluto.app.ui.currency

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pluto.app.domain.model.Currency
import com.pluto.app.ui.components.CurrencyRow
import com.pluto.app.ui.components.EmptyState
import com.pluto.app.ui.components.PlutoTopBar
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.ui.theme.plutoHeading

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencySelectionScreen(
  title: String,
  selectedCurrency: Currency,
  onCurrencySelected: (Currency) -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  var searchQuery by rememberSaveable { mutableStateOf("") }
  val focusManager = LocalFocusManager.current
  val trimmedQuery = searchQuery.trim()

  val filteredCurrencies = if (trimmedQuery.isEmpty()) {
    Currency.DEFAULT_CURRENCIES
  } else {
    Currency.ALL_ISO_CURRENCIES.filter {
      it.code.contains(trimmedQuery, ignoreCase = true) ||
        it.name.contains(trimmedQuery, ignoreCase = true) ||
        it.symbol.contains(trimmedQuery, ignoreCase = true)
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      PlutoTopBar(
        title = title,
        onNavigateBack = onBackClick,
        titleStyle = MaterialTheme.typography.titleLarge,
        backButtonTestTag = "currency_selection_back"
      )
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .navigationBarsPadding()
        .imePadding(),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize()
          .padding(horizontal = PlutoSpacing.xl, vertical = PlutoSpacing.sm)
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("currency_selection_search"),
          placeholder = { Text("Search ISO code, name, or symbol...") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = "Search currencies"
            )
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { searchQuery = "" },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("currency_selection_clear_input")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Clear search query"
                )
              }
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
          singleLine = true,
          shape = PlutoShapes.medium
        )

        Spacer(modifier = Modifier.height(PlutoSpacing.md))

        Text(
          text = if (trimmedQuery.isEmpty()) {
            "Popular Currencies (${Currency.DEFAULT_CURRENCIES.size} of ${Currency.ALL_ISO_CURRENCIES.size} ISO)"
          } else {
            "Matching Currencies (${filteredCurrencies.size})"
          },
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.plutoHeading()
        )

        Spacer(modifier = Modifier.height(PlutoSpacing.sm))

        if (filteredCurrencies.isEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center
          ) {
            EmptyState(
              icon = Icons.Rounded.SearchOff,
              title = "No Matching Currencies",
              description = "No supported ISO 4217 currencies match \"$trimmedQuery\". Try searching a code like USD, EUR, JPY, or THB.",
              actionText = "Clear Search",
              onActionClick = { searchQuery = "" },
              actionTestTag = "currency_selection_clear_search",
              modifier = Modifier.testTag("currency_selection_empty_state")
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxSize()
              .testTag("currency_selection_list"),
            verticalArrangement = Arrangement.spacedBy(PlutoSpacing.sm),
            contentPadding = PaddingValues(bottom = PlutoSpacing.lg)
          ) {
            items(filteredCurrencies, key = { it.code }) { currency ->
              CurrencyRow(
                currency = currency,
                isSelected = currency == selectedCurrency,
                onClick = { onCurrencySelected(currency) },
                testTag = "currency_select_${currency.code.lowercase()}"
              )
            }
          }
        }
      }
    }
  }
}
